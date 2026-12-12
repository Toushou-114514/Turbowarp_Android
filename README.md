<p align="center"><img src="twa.png" alt="icon" width="420"></p>

<h1 align="center"> Turbowarp Android</h1>

<p align="center">
  <b>繁體中文</b> ·
  <a href="README.zh.md">简体中文</a> ·
  <a href="README.en.md">English</a>
</p>

> 把完整的 TurboWarp 編輯器裝進手機，斷網也能開啟作品。

---

## 這是什麼

Turbowarp Android 把 [TurboWarp](https://turbowarp.org) 編輯器**完整打包在應用程式內**，開啟即用，不需要連網載入。

作品保存在手機本機，可隨時匯出成 `.sb3` 分享。介面基於 Material Design 3，支援深色模式、8 種主題色、4 種字型與中英雙語。

## 功能一覽

| 功能 | 說明 |
| --- | --- |
| 離線編輯器 | 編輯器、積木圖示、外掛頁面全部內建 |
| 作品列表 | 卡片網格，顯示縮圖與修改時間 |
| 儲存 / 匯出 | 一鍵儲存到本機，或匯出 `.sb3` 到「下載」 |
| 分享 | 透過微信、QQ 等直接傳送 `.sb3` |
| 匯入 | 本機 `.sb3`，或 Scratch 作品連結 / ID |
| 主題 | 8 種預設色 + 自訂取色，深淺模式同步到編輯器 |
| 字型 | 系統預設 / 思源黑體 / 思源宋體 / 可愛圓體 |
| 雙語 | 简体中文 / English，應用程式與編輯器一起切換 |

## 主畫面

頂端標題列右側是**匯入**和**設定**；中間是作品網格，卡片 `⋮` 選單可匯出、重新命名、分享、刪除；右下角 `+` 新增作品。

## 編輯器

- 沒有額外的紅色標題列，全部空間留給編輯器
- 右上角是應用程式的**返回 / 設定 / 儲存**按鈕，設定裡可調整網頁縮放（60%–160%）；已移除「儲存到檔案 / 另存新檔 / 打包作品」等選單項目
- 選單列中間顯示作品名稱，改名會同步回主畫面
- 外掛頁面完整內建，返回鍵回到編輯器
- 主題色、字型、深色模式在編輯器內同樣生效

## 設定

| 設定項目 | 可選值 |
| --- | --- |
| 主題色 | 8 種預設色，或自訂任意顏色 |
| 深色模式 | 跟隨系統 / 淺色 / 深色 |
| 字型 | 系統預設 / 思源黑體 / 思源宋體 / 可愛圓體 |
| 高對比度 | 開 / 關 |
| 語言 | 跟隨系統 / 中文 / English |

## 匯入與匯出

- **從此裝置匯入**：選一個 `.sb3` 檔案，匯入後自動開啟，作品名稱取檔案名
- **從 Scratch 匯入**：填連結或 ID（如 `104`），透過 TurboWarp 中轉取得；造型與音效仍從 Scratch CDN 載入，首次需要連網
- **儲存**：編輯器右上角儲存，寫入應用程式私有目錄
- **匯出 / 分享**：卡片選單匯出到「下載」，或直接分享給微信 / QQ

## 安裝

到 [發布頁面](https://github.com/Toushou-114514/Turbowarp_Android/releases/latest) 下載 `turbowarp_android.apk` 安裝即可。安裝檔約 14 MB；覆蓋升級不會遺失作品。

## 常見問題

**白畫面？** 首次啟動要解壓縮內建資源；一直白畫面請更新 Android System WebView。

**Scratch 匯入的角色空白？** 造型與音效從 CDN 線上載入，連網後恢復。

**匯出失敗？** Android 9 及以下需要儲存權限。

## 已知限制

- 素材庫、擴充功能、Scratch 匯入作品的素材需要連網
- 不支援雲端同步、登入、線上發布
- 作品在應用程式私有目錄，解除安裝會一併刪除，請及時匯出備份

## 開發者

不使用 Gradle，直接用 aapt2 → javac → d8 → zipalign → apksigner 打包，介面依賴 AndroidX AppCompat + Material Components 1.12（依賴已放在 `.deps/`）。

```sh
ANDROID_JAR=/path/to/android.jar D8JAR=/path/to/r8.jar bash build-native.sh
```

產物是 `build/turbowarp_android.apk`。原始碼在 `src/app/turbowarp/android/`，編輯器在 `assets/www/`，字型在 `assets/fonts/`。

## 致謝與授權

- 編輯器：[TurboWarp](https://turbowarp.org)，GPL-3.0
- 執行環境：[Scratch](https://scratch.mit.edu)、scratch-gui、scratch-vm
- 非官方專案，與 Scratch 基金會、TurboWarp 團隊無隸屬關係

## 其它

- Toushou — https://github.com/Toushou-114514
- 儲存庫：https://github.com/Toushou-114514/Turbowarp_Android
