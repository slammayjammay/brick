package io.scottmckenzie.brick.textfield

import kotlin.test.Test
import kotlin.test.assertEquals

// Every non-ASCII character is written as an escape, and each one outside the
// basic plane as its surrogate pair.
class GraphemesTest {

    private val grin = "\uD83D\uDE00"
    private val flagUs = "\uD83C\uDDFA\uD83C\uDDF8"
    private val regionalA = "\uD83C\uDDE6"
    private val thumbsUp = "\uD83D\uDC4D"
    private val skinTone = "\uD83C\uDFFD"
    private val man = "\uD83D\uDC68"
    private val woman = "\uD83D\uDC69"
    private val girl = "\uD83D\uDC67"

    private fun forward(text: String): List<String> {
        val clusters = mutableListOf<String>()
        var i = 0
        while (i < text.length) {
            val next = Graphemes.nextBoundary(text, i)
            clusters += text.substring(i, next)
            i = next
        }
        return clusters
    }

    private fun backward(text: String): List<String> {
        val clusters = mutableListOf<String>()
        var end = text.length
        while (end > 0) {
            val start = Graphemes.previousBoundary(text, end)
            clusters.add(0, text.substring(start, end))
            end = start
        }
        return clusters
    }

    // Both directions have to agree, so each case is checked both ways.
    private fun assertClusters(text: String, vararg expected: String) {
        assertEquals(expected.toList(), forward(text), "forward")
        assertEquals(expected.toList(), backward(text), "backward")
    }

    @Test fun `empty text has no clusters`() = assertClusters("")

    @Test fun `plain characters are one cluster each`() = assertClusters("abc", "a", "b", "c")

    @Test fun `CR LF is one cluster`() = assertClusters("a\r\nb", "a", "\r\n", "b")

    @Test fun `LF CR is two clusters`() = assertClusters("\n\r", "\n", "\r")

    @Test fun `surrogate pair is one cluster`() = assertClusters("a${grin}b", "a", grin, "b")

    @Test fun `combining mark joins its base`() = assertClusters("e\u0301x", "e\u0301", "x")

    @Test fun `several combining marks join one base`() = assertClusters("e\u0301\u0302", "e\u0301\u0302")

    @Test fun `variation selector joins its base`() = assertClusters("\u2764\uFE0F", "\u2764\uFE0F")

    @Test fun `keycap sequence is one cluster`() = assertClusters("1\uFE0F\u20E3", "1\uFE0F\u20E3")

    @Test fun `skin tone joins its emoji`() = assertClusters("$thumbsUp$skinTone", "$thumbsUp$skinTone")

    @Test fun `zero width joiner sequence is one cluster`() =
        assertClusters("$man\u200D$woman\u200D$girl", "$man\u200D$woman\u200D$girl")

    @Test fun `a heart with a variation selector joins a flame`() =
        assertClusters("\u2764\uFE0F\u200D\uD83D\uDD25", "\u2764\uFE0F\u200D\uD83D\uDD25")

    @Test fun `a regional indicator pair is one flag`() = assertClusters(flagUs, flagUs)

    @Test fun `a third regional indicator starts a new cluster`() =
        assertClusters("$flagUs$regionalA", flagUs, regionalA)

    @Test fun `four regional indicators are two flags`() = assertClusters("$flagUs$flagUs", flagUs, flagUs)

    @Test fun `a lone surrogate is its own cluster`() {
        assertClusters("\uD83D", "\uD83D")
        assertClusters("a\uDE00\uD83D", "a", "\uDE00", "\uD83D")
    }

    @Test fun `previous from inside a cluster goes to its start`() {
        assertEquals(0, Graphemes.previousBoundary("e\u0301", 1))
        assertEquals(0, Graphemes.previousBoundary(grin, 1))
    }

    @Test fun `next from inside a cluster goes to its end`() {
        assertEquals(2, Graphemes.nextBoundary("e\u0301", 1))
        assertEquals(2, Graphemes.nextBoundary(grin, 1))
    }

    @Test fun `previous and next from inside CR LF cross the whole pair`() {
        assertEquals(0, Graphemes.previousBoundary("\r\n", 1))
        assertEquals(2, Graphemes.nextBoundary("\r\n", 1))
    }

    @Test fun `empty text stays at zero`() {
        assertEquals(0, Graphemes.previousBoundary("", 5))
        assertEquals(0, Graphemes.nextBoundary("", 0))
    }

    @Test fun `previous at the start stays at the start`() {
        assertEquals(0, Graphemes.previousBoundary("abc", 0))
        assertEquals(0, Graphemes.previousBoundary("abc", -4))
    }

    @Test fun `next at the end stays at the end`() {
        assertEquals(3, Graphemes.nextBoundary("abc", 3))
        assertEquals(3, Graphemes.nextBoundary("abc", 99))
    }

    @Test fun `out of range indexes are clamped`() {
        assertEquals(2, Graphemes.previousBoundary("abc", 99))
        assertEquals(1, Graphemes.nextBoundary("abc", -4))
    }
}
