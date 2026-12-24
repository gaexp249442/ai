package com.purecopy.reader

import com.purecopy.reader.core.text.ConversionMode
import org.junit.Assert.assertEquals
import org.junit.Test

class ConversionModeTest {
    private fun tw(text: String) = ConversionMode.TAIWAN.convert(text)

    @Test fun modes() {
        val raw = "软件、视频、网络、鼠标"
        assertEquals(raw, ConversionMode.ORIGINAL.convert(raw))
        assertEquals("軟件、視頻、網絡、鼠標", ConversionMode.TRADITIONAL.convert(raw))
        assertEquals("軟體、影片、網路、滑鼠", tw(raw))
        assertEquals("皇后後來發現頭髮", tw("皇后后来发现头发"))
        assertEquals("abc 123 😀\nこんにちは", tw("abc 123 😀\nこんにちは"))
    }

    @Test fun removedSimplifiedModeFallsBackToTaiwan() {
        assertEquals(ConversionMode.TAIWAN, ConversionMode.read(null))
        assertEquals(ConversionMode.TAIWAN, ConversionMode.read("SIMPLIFIED"))
        assertEquals(ConversionMode.TRADITIONAL, ConversionMode.read("TRADITIONAL"))
    }

    /** 電腦用語字典會把這些日常用字改壞，小說裡必須保持原意。 */
    @Test fun everydayWordsAreNotTurnedIntoComputerTerms() {
        assertEquals("他通過了考試，站在窗口前，默認了戀愛對象的說法", tw("他通过了考试，站在窗口前，默认了恋爱对象的说法"))
        assertEquals("他的士兵在草原上奔馳，體內存在著魔力", tw("他的士兵在草原上奔驰，体内存在着魔力"))
        assertEquals("全世界面臨危機，月光驅散了黑暗", tw("全世界面临危机，月光驱散了黑暗"))
    }

    @Test fun textThatIsAlreadyTraditionalStaysIntact() {
        val taiwanese = "萬里迢迢來到這裡，歷史進程與鄰里關係"
        assertEquals(taiwanese, tw(taiwanese))
        assertEquals("千里之外", ConversionMode.TAIWAN.convert("千里之外", fromTraditional = true))
        val once = tw("他站在里奥尔的后座，和杰洛特一起游玩")
        assertEquals(once, tw(once))
    }

    @Test fun quotesFollowTaiwaneseStyle() {
        assertEquals("「裡面有什麼？」她說『別看』", tw("“里面有什么？”她说‘别看’"))
        assertEquals("Don’t worry", tw("Don’t worry"))
    }
}
