package com.purecopy.reader

import com.purecopy.reader.feature.reader.novel.NovelTypesetter
import com.purecopy.reader.feature.reader.novel.TypesetLine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NovelTypesetterTest {
    private val em = 10f
    private fun widths(s: String) = FloatArray(s.length) { if (s[it].code < 128) em / 2 else em }
    private fun lines(s: String, chars: Int): List<TypesetLine> = NovelTypesetter.typeset(s, chars * em, em, widths(s))

    private val samples = listOf(
        "　　看著抱頭苦惱、受盡挫折仍執意向前邁進的他，我真的別無所圖地想著──想助他一臂之力。",
        "　　「她說：『這是Android手機的wonderful world嗎……』」他愣住了⋯⋯然後，笑了出來。",
        "　　當他被其他異性捉弄而滿臉通紅，我會感到有些不是滋味。",
    )

    @Test fun nothingIsLostAndPunctuationNeverStartsALine() {
        for (s in samples) for (n in 12..24) {
            val l = lines(s, n)
            assertEquals(0, l.first().start)
            assertEquals(s.length, l.last().end)
            assertTrue(l.zipWithNext().all { (a, b) -> a.end == b.start })
            l.drop(1).forEach { assertFalse("$n: ${s.substring(it.start)}", s[it.start] in "，。、：」』⋯…") }
            l.dropLast(1).forEach { assertFalse(s[it.end - 1] in "「『") }
        }
    }

    @Test fun fullLinesReachTheRightEdge() {
        for (s in samples) for (n in 16..24) {
            val w = widths(s)
            lines(s, n).dropLast(1).forEach { line ->
                val text = s.substring(line.start, line.end).trimEnd(' ')
                val total = (line.start until line.start + text.length).sumOf { w[it].toDouble() } + line.extra * (text.length - 1)
                if (line.extra != 0f) assertEquals(n * em.toDouble(), total, 0.1)
            }
        }
    }

    @Test fun wordsAndPairsStayTogether() {
        val s = samples[1]
        for (n in 14..24) lines(s, n).drop(1).forEach {
            val a = s[it.start - 1]; val b = s[it.start]
            assertFalse(a in 'a'..'z' && b in 'a'..'z')
            assertFalse(a == '⋯' && b == '⋯')
        }
    }
}
