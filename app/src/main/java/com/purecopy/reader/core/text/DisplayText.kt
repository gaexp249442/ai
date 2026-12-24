package com.purecopy.reader.core.text

import com.purecopy.reader.core.database.BookshelfEntity
import com.purecopy.reader.core.database.DownloadTaskEntity
import com.purecopy.reader.core.database.ReadingHistoryEntity

// 書架、閱讀紀錄和下載清單存的是加入當時的文字，顯示前再轉一次，舊資料也會是繁體。

fun BookshelfEntity.shownIn(mode: ConversionMode): BookshelfEntity = copy(
    title = mode.convert(title),
    authors = mode.convert(authors),
    lastReadChapterName = mode.convert(lastReadChapterName),
    remoteLatestChapterName = mode.convert(remoteLatestChapterName),
)

fun ReadingHistoryEntity.shownIn(mode: ConversionMode): ReadingHistoryEntity = copy(
    title = mode.convert(title),
    chapterName = mode.convert(chapterName),
)

fun DownloadTaskEntity.shownIn(mode: ConversionMode): DownloadTaskEntity = copy(
    workTitle = mode.convert(workTitle),
    chapterName = mode.convert(chapterName),
)
