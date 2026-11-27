package dev.mateuszszafarz.intellijcontext.diff

/** A line of the unified diff view: its 0-based line in the old and in the new version, `-1` where it has none. */
data class UnifiedLine(val oldLine: Int, val newLine: Int)

enum class DiffSide { OLD, NEW }

sealed interface UnifiedSelection {

    /** The selected lines all exist in [side]; 1-based lines of that version. */
    data class Lines(val side: DiffSide, val startLine: Int, val endLine: Int) : UnifiedSelection

    /** The selection contains both deleted and added lines, so no single version holds it. */
    data object BothVersions : UnifiedSelection
}

/**
 * Maps lines selected in the unified diff view (where deleted, added and unchanged lines are interleaved in one
 * document) to the version of the file they come from: deleted lines exist only in the old version, added lines only
 * in the new one, unchanged lines in both (and then count as the new version).
 */
object UnifiedSelectionMapper {

    /** `null` when none of [lines] maps to either version (the diff is still being computed). */
    fun map(lines: List<UnifiedLine>): UnifiedSelection? {
        val known = lines.filter { it.oldLine >= 0 || it.newLine >= 0 }
        if (known.isEmpty()) return null
        val hasDeleted = known.any { it.newLine < 0 }
        val hasAdded = known.any { it.oldLine < 0 }
        if (hasDeleted && hasAdded) return UnifiedSelection.BothVersions

        val side = if (hasDeleted) DiffSide.OLD else DiffSide.NEW
        val sideLines = known.map { if (side == DiffSide.OLD) it.oldLine else it.newLine }
        return UnifiedSelection.Lines(side, sideLines.min() + 1, sideLines.max() + 1)
    }
}
