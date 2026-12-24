package com.purecopy.reader.core.text

enum class ConversionMode(val label: String) {
    ORIGINAL("原文"), SIMPLIFIED("繁體轉簡體"), TRADITIONAL("簡體轉繁體"), TAIWAN("台灣繁體（含用詞）");

    fun convert(text: String): String = when (this) {
        ORIGINAL -> text
        SIMPLIFIED -> ChineseConverter.toSimplified(text)
        TRADITIONAL, TAIWAN -> Traditional.convert(text, this == TAIWAN)
    }

    companion object {
        fun read(name: String?, legacy: Boolean?): ConversionMode =
            entries.firstOrNull { it.name == name } ?: when (legacy) {
                true -> SIMPLIFIED
                false -> ORIGINAL
                null -> TAIWAN
            }
    }
}
