package com.purecopy.reader.core.text

/** 顯示文字的簡轉繁設定。原版的繁轉簡已移除，舊設定一律改用台灣繁體。 */
enum class ConversionMode(val label: String) {
    TAIWAN("簡轉繁，台灣用詞"),
    TRADITIONAL("簡轉繁，只換字"),
    ORIGINAL("不轉換，顯示原文");

    /** @param fromTraditional 整本書原本就是繁體時傳 true，單看一句分不出簡繁時才會用到。 */
    fun convert(text: String, fromTraditional: Boolean = false): String = when (this) {
        ORIGINAL -> text
        TRADITIONAL -> Traditional.convert(text, false, fromTraditional)
        TAIWAN -> Traditional.convert(text, true, fromTraditional)
    }

    companion object {
        fun read(name: String?): ConversionMode = entries.firstOrNull { it.name == name } ?: TAIWAN
    }
}
