package com.purecopy.reader.feature.reader.novel

import kotlin.math.floor

/** 排好的一行：[start, end) 是原文位置，extra 是為了兩端對齊每個字多加的字距（可為負）。 */
data class TypesetLine(val start: Int, val end: Int, val extra: Float)

/** 量字寬。回傳每個 char 的寬度，單位和版心寬度一致。 */
fun interface CharWidths {
    fun measure(text: String): FloatArray
}

/**
 * 中文內文斷行。系統排版不會替中文做兩端對齊，也常為了避開行首標點把前一個字一起擠下去，
 * 所以自己斷：
 * - 逗號、句號、下引號等不落在行首，上引號不落在行尾
 * - 只超出一個標點時，把整行收緊一點塞進去；塞不下才把前一個字帶到下一行
 * - 英文單字、數字、刪節號和破折號不從中間拆開
 * - 除了段落最後一行，每行都撐滿版心
 */
object NovelTypesetter {
    private const val NO_START = "，。、．：；！？）］｝〕〉》」』】〗”’…⋯—─～·・％,.!?:;)]}%ーゝゞ々ぁぃぅぇぉっゃゅょァィゥェォッャュョ"
    private const val NO_END = "（［｛〔〈《「『【〖“‘([{"
    private const val PAIRED = "…⋯—─"
    /** 一行最多收緊的比例，相對於字寬。 */
    private const val MAX_SQUEEZE = 0.065f

    /** 版心寬度取整數個字，純中文的行就不必拉字距。 */
    fun measureWidth(available: Float, em: Float): Float = (floor(available / em) * em).coerceAtLeast(em * 6)

    fun typeset(text: String, width: Float, em: Float, widths: FloatArray): List<TypesetLine> {
        if (text.isEmpty()) return emptyList()
        val lines = ArrayList<TypesetLine>()
        var start = 0
        while (start < text.length) {
            var end = start
            var used = 0f
            while (end < text.length && used + widths[end] <= width + 0.5f) {
                used += widths[end]
                end++
            }
            if (end == text.length) {
                lines.add(TypesetLine(start, end, 0f))
                break
            }
            if (end == start) end = start + 1

            // 只差一個標點：收緊字距塞進這一行
            var squeezed = end
            var squeezedUsed = used
            while (squeezed < text.length && isNoStart(text[squeezed]) && squeezed - end < 2) {
                squeezedUsed += widths[squeezed]
                squeezed++
            }
            val fits = squeezed > end &&
                (squeezed == text.length || canBreak(text, squeezed)) &&
                squeezed - start > 1 &&
                (squeezedUsed - width) / (squeezed - start - 1) <= em * MAX_SQUEEZE
            if (fits) {
                end = squeezed
            } else {
                var cut = end
                while (cut > start + 1 && !canBreak(text, cut)) cut--
                // 整行都拆不開（例如很長的網址）就硬切
                if (cut > start + 1 || canBreak(text, cut)) end = cut
            }

            // 英文單字之間的空白留在行尾，不帶到下一行開頭
            while (end < text.length && text[end] == ' ') end++

            lines.add(TypesetLine(start, end, stretch(text, start, end, width, widths, em, last = end == text.length)))
            start = end
        }
        return lines
    }

    private fun stretch(text: String, start: Int, end: Int, width: Float, widths: FloatArray, em: Float, last: Boolean): Float {
        var stop = end
        while (stop > start && text[stop - 1] == ' ') stop--
        var natural = 0f
        for (i in start until stop) natural += widths[i]
        val gaps = stop - start - 1
        if (gaps <= 0) return 0f
        val extra = (width - natural) / gaps
        // 段落最後一行只收緊、不撐開；英文為主、或缺太多的行也不硬撐
        val latin = (start until stop).count { isWord(text[it]) }
        return if (extra > 0f && (last || extra > em * 0.3f || latin * 2 > stop - start)) 0f else extra
    }

    private fun isNoStart(c: Char) = NO_START.indexOf(c) >= 0

    /** 能不能在 text[at] 前面換行。 */
    private fun canBreak(text: String, at: Int): Boolean {
        if (at <= 0 || at >= text.length) return true
        val before = text[at - 1]
        val after = text[at]
        if (after.isLowSurrogate() && before.isHighSurrogate()) return false
        if (isNoStart(after) || NO_END.indexOf(before) >= 0) return false
        if (before == after && PAIRED.indexOf(before) >= 0) return false
        if (isWord(before) && isWord(after)) return false
        return true
    }

    private fun isWord(c: Char) = c.code < 0x250 && (c.isLetterOrDigit() || c == '\'' || c == '-') || c == '\u2019'
}
