package com.purecopy.reader

import com.purecopy.reader.core.text.ConversionMode
import org.junit.Assert.assertEquals
import org.junit.Test

class ConversionModeTest {
    @Test fun modes() {
        val raw = "软件、视频、网络、鼠标"
        assertEquals(raw, ConversionMode.ORIGINAL.convert(raw))
        assertEquals("軟件、視頻、網絡、鼠標", ConversionMode.TRADITIONAL.convert(raw))
        assertEquals("軟體、影片、網路、滑鼠", ConversionMode.TAIWAN.convert(raw))
        assertEquals("漫畫與輕小說", ConversionMode.TAIWAN.convert("漫画与轻小说"))
        assertEquals("漫画", ConversionMode.SIMPLIFIED.convert("漫畫"))
        assertEquals("皇后後來發現頭髮", ConversionMode.TRADITIONAL.convert("皇后后来发现头发"))
        assertEquals("abc 123 😀\nこんにちは", ConversionMode.TAIWAN.convert("abc 123 😀\nこんにちは"))
        assertEquals(ConversionMode.TAIWAN, ConversionMode.read(null, null))
        assertEquals(ConversionMode.ORIGINAL, ConversionMode.read(null, false))
        assertEquals(ConversionMode.SIMPLIFIED, ConversionMode.read(null, true))
        assertEquals(ConversionMode.TRADITIONAL, ConversionMode.read("TRADITIONAL", false))
    }
}
