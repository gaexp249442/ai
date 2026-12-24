# CopyCopy TW

本版基於 [sui1559/Copycopy](https://github.com/sui1559/Copycopy) 的公開原始碼修改，與作者發布的 APK 分開安裝。應用程式 ID 為 com.purecopy.reader.tw，首次開啟會有獨立的書架與設定。

## 閱讀設定

在「我的」→「外觀與閱讀偏好」分別設定「書名、簡介與目錄」和「輕小說正文」。閱讀時也可以點畫面中央，開啟「排版 / 主題」→「正文轉換」。

- 原文保留來源文字。
- 繁體轉簡體沿用原版字典。
- 簡體轉繁體會處理「頭髮、發現」等詞組。
- 台灣繁體（含用詞）為預設，會將「軟件、視頻」改為「軟體、影片」。人名或專有名詞可能誤轉，遇到這類情況可以改用一般繁體或原文。

更改書名模式後請重新整理或重新開啟作品。先前儲存的書架、歷史與下載標題可能沿用舊文字。新下載的小說內文會保留原文。圖片內嵌文字不會轉換。部分選單和網站訊息仍為簡體。

## 從原始碼建置

Windows 安裝 Android Studio，透過 SDK Manager 安裝 Android SDK Platform 35 與 Android SDK Build-Tools 35.0.0。解壓至可寫入的短路徑，雙擊 Build-TW.bat。第一次需要連網。成功後可在同一資料夾找到 CopyCopy-TW.apk。若失敗可查閱 Build-TW.log。

也可用 JDK 17 搭配上述 SDK，設定 ANDROID_HOME 後在專案根目錄執行

    ./gradlew :app:assembleDebug
    ./gradlew :app:testDebugUnitTest --tests 'com.purecopy.reader.Conversion*' --tests 'com.purecopy.reader.ChineseConverterTest'

輸出在 app/build/outputs/apk/debug/app-debug.apk。此測試組態使用本機 Android 測試金鑰簽署，已關閉應用程式的可除錯旗標。各台電腦產生的金鑰不同，若要覆蓋更新必須使用相同的簽署金鑰。

## 資料來源

上游專案的 MIT 授權見 LICENSE。離線簡轉繁字典來自 OpenCC ver.1.1.9，授權及作者列於 app/src/main/resources/opencc。自訂最長詞組匹配器使用字典第一候選字，結果與完整 OpenCC 引擎可能有差異。轉換不需傳送文字至外部翻譯服務。線上瀏覽仍會連線至原專案設定的內容來源。
