package com.purecopy.reader

import com.purecopy.reader.core.text.ConversionMode
import com.purecopy.reader.source.copymanga.CopyMangaParser
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Test

class ConversionIntegrationTest {
    private fun parse(s: String) = CopyMangaParser.json.parseToJsonElement(s).jsonObject

    @Test fun workAndChapter() {
        val work = parse("""{"name":"漫画与轻小说","brief":"软件与网络","path_word":"网络","cover":"https://example.org/软件"}""")
        val item = requireNotNull(CopyMangaParser.parseComicSummary(work, ConversionMode.TAIWAN))
        assertEquals("漫畫與輕小說", item.title)
        assertEquals("軟體與網路", item.brief)
        assertEquals("网络", item.pathWord)
        assertEquals("https://example.org/软件", item.cover)
        val chapter = parse("""{"list":[{"uuid":"发","name":"头发与发现"}]}""")
        val converted = CopyMangaParser.parseMangaChapters(chapter, "group", ConversionMode.TRADITIONAL).first.single()
        assertEquals("頭髮與發現", converted.name)
        assertEquals("发", converted.id)
    }

    @Test fun sectionRemainsRawUntilDisplay() {
        val volume = parse("""{"name":"网络","contents":[{"name":"软件","content_type":1}]}""")
        val parsed = CopyMangaParser.parseNovelVolumeDetail(volume, ConversionMode.TAIWAN)
        assertEquals("網路", parsed.volumeName)
        assertEquals("软件", parsed.entries.single().name)
        assertEquals("軟體", ConversionMode.TAIWAN.convert(parsed.entries.single().name))
    }
}
