package io.scottmckenzie.brick.brickui.impl

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class OverlayLabelFitTest {

    private fun lines(label: String) = OverlayLabelFit(label).text.split("\n")

    @Test
    fun sixCharsOrFewerStayOnOneLine() {
        assertEquals(listOf("good"), lines("good"))
        assertEquals(listOf("greats"), lines("greats"))
    }

    @Test
    fun longerLabelsSplitEvenlyWithExtraOnEarlierLines() {
        assertEquals(listOf("obfus", "cated"), lines("obfuscated"))
        assertEquals(listOf("simi", "lar"), lines("similar"))
        assertEquals(listOf("abcde", "fghi", "jklm"), lines("abcdefghijklm"))
    }

    @Test
    fun hundredCharsUseSeventeenLinesOfAtMostSix() {
        val result = lines("x".repeat(100))
        assertEquals(17, result.size)
        assertTrue(result.all { it.length <= 6 })
    }

    @Test
    fun surrogatePairIsNeverSplit() {
        val emoji = "\uD83D\uDE00"
        assertEquals(listOf("abc$emoji", "efg"), lines("abc${emoji}efg"))
    }

    @Test
    fun emptyLabelIsOneEmptyLine() {
        assertEquals(listOf(""), lines(""))
    }

    @Test
    fun labelThatFitsUsesBaseFont() {
        assertEquals(20f, OverlayLabelFit("i").fontDp(20f, 100f, 100f))
        assertEquals(20f, OverlayLabelFit("th").fontDp(20f, 100f, 100f))
    }

    @Test
    fun longLineShrinksToFitCellWidth() {
        val width = 90f
        val height = 1000f
        assertEquals(width / (6 * 0.6f), OverlayLabelFit("greats").fontDp(1000f, width, height))
    }

    @Test
    fun shortLineIsSizedAsThreeCharsWide() {
        val width = 90f
        val height = 1000f
        val threeWide = width / (3 * 0.6f)
        assertEquals(threeWide, OverlayLabelFit("a").fontDp(1000f, width, height))
        assertEquals(threeWide, OverlayLabelFit("ab").fontDp(1000f, width, height))
        assertEquals(threeWide, OverlayLabelFit("abc").fontDp(1000f, width, height))
    }

    @Test
    fun manyLinesShrinkToFitCellHeight() {
        val width = 1000f
        val height = 100f
        assertEquals(height / (2 * 1.2f), OverlayLabelFit("obfuscated").fontDp(1000f, width, height))
    }
}
