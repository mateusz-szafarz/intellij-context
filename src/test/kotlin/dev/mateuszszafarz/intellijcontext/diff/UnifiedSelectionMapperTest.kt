package dev.mateuszszafarz.intellijcontext.diff

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class UnifiedSelectionMapperTest {

    private fun unchanged(old: Int, new: Int) = UnifiedLine(old, new)
    private fun deleted(old: Int) = UnifiedLine(old, -1)
    private fun added(new: Int) = UnifiedLine(-1, new)

    @Test
    fun `unchanged lines map to the new version`() {
        val result = UnifiedSelectionMapper.map(listOf(unchanged(9, 11), unchanged(10, 12)))
        assertEquals(UnifiedSelection.Lines(DiffSide.NEW, 12, 13), result)
    }

    @Test
    fun `added and unchanged lines map to the new version`() {
        val result = UnifiedSelectionMapper.map(listOf(unchanged(4, 4), added(5), added(6), unchanged(5, 7)))
        assertEquals(UnifiedSelection.Lines(DiffSide.NEW, 5, 8), result)
    }

    @Test
    fun `deleted and unchanged lines map to the old version`() {
        val result = UnifiedSelectionMapper.map(listOf(unchanged(4, 4), deleted(5), deleted(6), unchanged(7, 5)))
        assertEquals(UnifiedSelection.Lines(DiffSide.OLD, 5, 8), result)
    }

    @Test
    fun `a single deleted line maps to the old version`() {
        assertEquals(UnifiedSelection.Lines(DiffSide.OLD, 780, 780), UnifiedSelectionMapper.map(listOf(deleted(779))))
    }

    @Test
    fun `deleted and added lines span both versions`() {
        val result = UnifiedSelectionMapper.map(listOf(deleted(5), added(5), unchanged(6, 6)))
        assertEquals(UnifiedSelection.BothVersions, result)
    }

    @Test
    fun `lines that map to neither version are ignored`() {
        assertEquals(UnifiedSelection.Lines(DiffSide.NEW, 3, 3), UnifiedSelectionMapper.map(listOf(UnifiedLine(-1, -1), added(2))))
        assertNull(UnifiedSelectionMapper.map(listOf(UnifiedLine(-1, -1))))
        assertNull(UnifiedSelectionMapper.map(emptyList()))
    }
}
