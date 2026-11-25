// Answers selection requests of the IDE in the Markdown preview. Loaded into every preview page by
// ReadSelectionPreviewExtension. The IDE (MarkdownPreviewSelectionReader) sends "intellij-context/read-selection"
// through the preview's message pipe with a reply tag as data; the script posts the selection under that tag.
//
// The preview marks rendered elements with the source range they come from (attribute named by the
// "markdown-position-attribute-name" meta tag, value "from..to"). Each end of the selection is described by:
//   - the narrowest source range around it: the closest marked ancestor, narrowed by marked siblings,
//   - the text rendered inside that range, and the position of the selection end within that text.
// The IDE maps this back to a source offset (PreviewSelectionMapper). Message format: see PreviewSelectionMapper.parse.
(() => {
  const pipe = window.__IntelliJTools && window.__IntelliJTools.messagePipe;
  if (!pipe) return;

  let attribute = "md-src-pos";

  pipe.subscribe("intellij-context/read-selection", replyTag => {
    let message = "";
    try {
      message = readSelection();
    } catch (error) {
      console.error(error);
    }
    pipe.post(replyTag, message);
  });

  function readSelection() {
    const meta = document.querySelector('meta[name="markdown-position-attribute-name"]');
    if (meta) attribute = meta.content;
    const selection = window.getSelection();
    if (!selection || selection.rangeCount === 0 || selection.isCollapsed) return "";
    const range = selection.getRangeAt(0);
    const texts = textNodesIn(range);
    if (texts.length === 0) return "";
    const first = texts[0];
    const last = texts[texts.length - 1];
    const start = describe(first, first === range.startContainer ? range.startOffset : 0);
    const end = describe(last, last === range.endContainer ? range.endOffset : last.length);
    if (!start || !end) return "";
    return [start.from, start.to, start.index, start.text.length, end.from, end.to, end.index].join(",")
      + "\n" + start.text + end.text;
  }

  // Non-blank text nodes touched by the range, in document order.
  function textNodesIn(range) {
    const root = range.commonAncestorContainer;
    if (root.nodeType === Node.TEXT_NODE) return [root];
    const walker = document.createTreeWalker(root, NodeFilter.SHOW_TEXT, {
      acceptNode: node => range.intersectsNode(node) && node.data.trim() !== ""
        ? NodeFilter.FILTER_ACCEPT
        : NodeFilter.FILTER_REJECT
    });
    const nodes = [];
    while (walker.nextNode()) nodes.push(walker.currentNode);
    return nodes;
  }

  function describe(textNode, offset) {
    let anchor = textNode.parentElement;
    while (anchor && !anchor.hasAttribute(attribute)) anchor = anchor.parentElement;
    if (!anchor) return null;
    let [from, to] = positionOf(anchor);

    // The anchor's child holding the text node, extended over neighbours without source positions.
    let child = textNode;
    while (child.parentNode !== anchor) child = child.parentNode;
    let firstInGap = child;
    let lastInGap = child;
    for (let node = child.previousSibling; node; node = node.previousSibling) {
      const positions = positionsIn(node);
      if (positions.length > 0) {
        from = Math.max(from, ...positions.map(position => position[1]));
        break;
      }
      firstInGap = node;
    }
    for (let node = child.nextSibling; node; node = node.nextSibling) {
      const positions = positionsIn(node);
      if (positions.length > 0) {
        to = Math.min(to, ...positions.map(position => position[0]));
        break;
      }
      lastInGap = node;
    }

    const gap = document.createRange();
    gap.setStartBefore(firstInGap);
    gap.setEndAfter(lastInGap);
    const beforePoint = document.createRange();
    beforePoint.setStartBefore(firstInGap);
    beforePoint.setEnd(textNode, offset);
    return { from, to: Math.max(from, to), text: gap.toString(), index: beforePoint.toString().length };
  }

  function positionOf(element) {
    return element.getAttribute(attribute).split("..").map(Number);
  }

  // Source ranges of the node itself or, if it has none, of all its marked descendants.
  function positionsIn(node) {
    if (node.nodeType !== Node.ELEMENT_NODE) return [];
    const marked = node.hasAttribute(attribute) ? [node] : Array.from(node.querySelectorAll(`[${attribute}]`));
    return marked.map(positionOf).filter(([from, to]) => Number.isFinite(from) && Number.isFinite(to));
  }
})();
