package com.purecopy.reader.feature.reader.novel

import com.purecopy.reader.domain.model.NovelBlock
import kotlin.math.max

/** 頁面上的一塊。段落帶著排好的行；被切到下一頁的段落，行號接續原段落。 */
data class NovelPageItem(
    val block: NovelBlock,
    /** 段落實際顯示的文字（段首含兩格縮排）。 */
    val text: String = "",
    val lines: List<TypesetLine> = emptyList(),
)

data class NovelPageSlice(
    val pageIndex: Int,
    val startCharOffset: Int,
    val items: List<NovelPageItem>,
) {
    val blocks: List<NovelBlock> get() = items.map { it.block }
}

/**
 * 小說分頁。先把每段排成行，再依實際行高填滿一頁，所以不會切掉最後一行，也不會留一大塊空白。
 * 插圖自己占一頁。調整字級或行距後，用原文位置找回讀到的地方。
 */
object NovelPaginator {
    const val INDENT = "　　"
    const val HEADING_SCALE = 1.25f
    const val HEADING_LINE_HEIGHT = 1.45f
    const val HEADING_GAP_DP = 14f

    /** 尺寸單位都是 dp。charWidths 省略時每個字都當全形字。 */
    fun paginate(
        blocks: List<NovelBlock>,
        viewportWidthDp: Float,
        viewportHeightDp: Float,
        fontSizeSp: Float,
        lineHeightMultiplier: Float,
        paragraphSpacingDp: Float,
        horizontalPaddingDp: Float,
        chromeHeightDp: Float = 72f,
        checkCancelled: () -> Unit = {},
        charWidths: CharWidths = CharWidths { text -> FloatArray(text.length) { fontSizeSp } },
    ): List<NovelPageSlice> {
        if (blocks.isEmpty()) return emptyList()

        // 以實際量到的全形字寬為準，字型的字寬不一定剛好等於字級
        val em = charWidths.measure("國").first()
        val usableWidth = NovelTypesetter.measureWidth(max(120f, viewportWidthDp - horizontalPaddingDp * 2f), em)
        val usableHeight = max(200f, viewportHeightDp - chromeHeightDp)
        val lineHeight = fontSizeSp * lineHeightMultiplier

        val pages = mutableListOf<NovelPageSlice>()
        var items = mutableListOf<NovelPageItem>()
        var height = 0f
        var startOffset = 0
        // 標題本身沒有位置，以標題開頭的頁面沿用前一段結尾，進度才不會被記成 0
        var reachedOffset = 0

        fun flushPage() {
            if (items.isEmpty()) return
            pages.add(NovelPageSlice(pages.size, startOffset, items))
            items = mutableListOf()
            height = 0f
        }

        for (block in blocks) {
            checkCancelled()
            when (block) {
                is NovelBlock.Illustration -> {
                    flushPage()
                    pages.add(NovelPageSlice(pages.size, block.charOffset, listOf(NovelPageItem(block))))
                    reachedOffset = block.charOffset + 1
                }

                is NovelBlock.Heading -> {
                    val headingSize = fontSizeSp * HEADING_SCALE
                    val rows = max(1, kotlin.math.ceil(block.title.length * headingSize / usableWidth).toInt())
                    val headingHeight = rows * headingSize * HEADING_LINE_HEIGHT + HEADING_GAP_DP * 2
                    // 標題後面至少要跟得上兩行內文，不讓它孤零零留在頁尾
                    if (items.isNotEmpty() && height + headingHeight + lineHeight * 2 > usableHeight) flushPage()
                    if (items.isEmpty()) startOffset = reachedOffset
                    items.add(NovelPageItem(block))
                    height += headingHeight
                }

                is NovelBlock.Paragraph -> {
                    val text = INDENT + block.text
                    val lines = NovelTypesetter.typeset(text, usableWidth, em, charWidths.measure(text))
                    var next = 0
                    while (next < lines.size) {
                        val room = ((usableHeight - height + 0.5f) / lineHeight).toInt()
                        if (room <= 0) {
                            flushPage()
                            continue
                        }
                        val take = minOf(room, lines.size - next)
                        val from = lines[next].start
                        // 換算回原文位置時扣掉段首縮排
                        val offset = block.charOffset + (from - INDENT.length).coerceAtLeast(0)
                        if (items.isEmpty()) startOffset = offset
                        items.add(
                            NovelPageItem(
                                block = if (next == 0 && take == lines.size) block else block.copy(charOffset = offset),
                                text = text,
                                lines = lines.subList(next, next + take),
                            ),
                        )
                        height += take * lineHeight
                        next += take
                        if (next < lines.size) flushPage() else height += paragraphSpacingDp
                    }
                    reachedOffset = block.charOffset + block.text.length + 1
                }
            }
        }
        flushPage()
        return pages
    }

    fun findPageIndexForOffset(pages: List<NovelPageSlice>, charOffset: Int): Int {
        if (pages.isEmpty()) return 0
        var best = 0
        for (i in pages.indices) {
            if (pages[i].startCharOffset <= charOffset) {
                best = i
            } else {
                break
            }
        }
        return best
    }
}
