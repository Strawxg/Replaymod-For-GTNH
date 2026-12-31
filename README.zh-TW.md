<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/images/Ocean.png">
    <source media="(prefers-color-scheme: light)" srcset="docs/images/Frost.png">
    <img src="docs/images/Frost.png" alt="ReplayMod for GT New Horizons" width="160" height="160">
  </picture>
</p>

# ReplayMod 1.7.10 · GTNH 相容補丁

[English](README.md) | [简体中文](README.zh-CN.md) | **繁體中文** | [日本語](README.ja.md) | [한국어](README.ko.md)

> ⚠️ **免責聲明（請務必閱讀）**：本補丁層主要由 AI 編碼代理協作完成。1.0–1.5 版由 DeepSeek V4.1 Pro / Flash 實作；自 2026-12-14 起，由 GPT-6.3-Astra 主導實作，DeepSeek 協助調查與審查；後續由 Codex 接手專案維護。維護者本人不是專業程式設計師，未完全掌握相關程式碼知識。因此，本專案**可能存在未知缺陷、相容性問題或資料風險**。請自行評估風險後使用；歡迎回報問題，但無法保證即時修復。若您具備相關專業知識，歡迎提交 PR 協助修復。

## 專案用途

讓 **ReplayMod 1.7.10（2.5.2）** 在 **GT New Horizons（GTNH）2.9.0–2.9.2（Java 17–26 / lwjgl3ify）** 上正常運作，用於錄製、回放和匯出影片。本相容補丁針對 ReplayMod（MIT，原作者 **CrushedPixel**、**johni0702**）開發。

**GTNH 2.9.3**：已實測錄影、分割，以及從主世界進入私人維度的重播。使用 2.9.2 錄影檔的相容副本也成功匯出 1080p60 影片（171 幀，`libx264`）。

## 安裝

1. 下載 `Replaymod-2.5.2-GTNH-release2.1.jar`，放入 GTNH 遊戲執行個體的 `mods/` 資料夾。
2. 確保已安裝以下**執行階段相依套件**（缺一不可）：

   | 相依套件 | 最低版本 | 用途 |
   |---|---|---|
   | UniMixins | 0.1.7 | Mixin 0.8.7 執行階段 |
   | GTNHLib | 0.6.6 | GTNH 共用程式庫 |
   | LWJGL3ify | 1.5.7（+ forgePatches） | Java 17+ 下的 LWJGL3 相容層 |

3. **務必移除原版** `replaymod-1.7.10-2.5.2.jar`。兩者使用相同的模組 ID（`replaymod`），同時載入會發生重複模組衝突。
4. 啟動遊戲，主選單右側會出現 **Replay Center** 入口。使用 ReplayMod 的按鍵綁定開始或停止錄製。

## 升級 GTNH 時的移轉注意事項

請等錄影存檔及影片匯出完成後，再關閉遊戲並備份舊實例。若升級後改用新實例，請依上方說明安裝一份相容的 ReplayMod，並將下列項目從舊實例的遊戲目錄複製到新實例的對應位置。若檔名相同，請保留兩份，避免覆寫。

- **錄影檔：** 請完整複製 `replay_recordings/`，包含 `raw/`、所有 `.mcpr` 檔案及分割前的備份。儲存的攝影機路徑與標記都在錄影檔內。請保留原始檔名和目錄結構，以便還原分割的錄影時找到對應的原始檔。
- **影片與螢幕截圖：** 視需要保留 `replay_videos/` 和 `screenshots/` 中的作品。若曾在 `config/replaymod.cfg` 中修改 `recordingPath` 或 `renderPath`，請以實際目錄為準，並在新實例中確認路徑。
- **設定（選用）：** 如要沿用原設定，請複製已有的 `config/replaymod.cfg`、`config/replaycompat.cfg`（硬體匯出加速與分割提示）、`config/replaymod-rendersettings.json` 和 `config/replaymod-screenshotsettings.json`。請在「控制」中重新確認快捷鍵，不建議直接覆寫整份 `options.txt`。
- **FFmpeg：** 若安裝在實例內，請複製 `ffmpeg/` 或重新安裝。匯出前請檢查自訂的執行檔路徑和輸出路徑。`.replay_cache/` 與 `export.log` 無須移轉。

**GTNH 2.9.2 → 2.9.3**：在 **Replay Center** 中單獨開啟一份舊錄影檔，選擇建立相容副本並編輯。若要繼續編輯，請開啟檔名以 `-GT New Horizons 2.9.3-compat.mcpr` 結尾的副本。舊版的 `-GTNH293-…` 副本仍可開啟。移轉時會保留原始錄影檔，確認重播與已儲存的攝影機路徑正常後，可手動刪除原始檔。

若缺少已註冊的方塊，或無法確認機器型號是否相容，程式可能會阻止載入。此時請使用原實例。其他版本組合尚未驗證。

## 匯出影片需要 FFmpeg

ReplayMod 匯出影片依賴 **FFmpeg**。在 Windows 上，它會依下列順序尋找：

1. `<GAMEDIR>\ffmpeg\bin\ffmpeg.exe`（**建議**）。
2. 若未找到，則遞迴搜尋**整個遊戲目錄**中的任何 `ffmpeg.exe`。
3. 若兩處都未找到，匯出時會提示需要安裝 FFmpeg。

**安裝方式（擇一）：**

- **建議：** 將下載的 Windows 版 `ffmpeg.exe` 放到 `<GAMEDIR>\ffmpeg\bin\ffmpeg.exe`。`<GAMEDIR>` 即該執行個體的 `.minecraft` 或版本目錄。
- 或者，將 `ffmpeg.exe` 放到遊戲目錄下的任何位置。

**下載：** <https://ffmpeg.org/download.html> 或 <https://www.gyan.dev/ffmpeg/builds/>。請選擇包含 `libx264` 的版本，essentials 與 full 皆可。本補丁已在 **FFmpeg 9.1 full_build** 上實測匯出正常。

## 硬體匯出加速（實驗性）

> **介面語言說明：** 本補丁內建的提示目前僅提供簡體中文與英文。繁體中文遊戲語言可能仍會看到簡體中文的按鈕與提示；以下以繁體中文說明操作。

硬體匯出加速預設關閉。以下步驟適用於預設渲染方式、標準 MP4 預設集與自動填入參數功能。

1. 在**渲染設定**中選擇預設渲染方式和 **MP4 - 一般品質**。首次建議使用 1920×1080，關閉反鋸齒。
2. 開啟**命令列設定**，點擊**硬體匯出加速（實驗性）· 關**。閱讀確認提示後選擇**啟用**。
3. 等待按鈕顯示偵測結果。偵測期間再次點擊可取消。關閉加速即可還原原始參數。

FFmpeg 會短暫試編碼，採用第一個通過測試的編碼器。Windows 依序嘗試 **NVENC → AMF → QSV**；Linux 先嘗試 **NVENC**，再針對每個算繪裝置依序嘗試 **VA-API → QSV**；macOS 嘗試 **VideoToolbox**。在 Linux 和 macOS 上，請確認啟動器能從 `PATH` 找到 `ffmpeg`。若皆未通過，則沿用原始參數。僅在啟用 NVENC、已選擇 2× 反鋸齒且縮放測試通過時才使用 CUDA 縮放。

自動填入參數要求使用預設 FFmpeg 指令和未經修改的預設集、不匯出深度圖，且反鋸齒關閉或為 2×；輸出寬高均須為不超過 4096 的正偶數。自訂指令與參數會保留。曾於舊版僅啟用 NVIDIA 加速的使用者，如需偵測其他品牌的編碼器，請先關閉再重新啟用。

AMD、Intel 顯示卡及 macOS、Linux 平台尚未經過實機驗證。遇到問題時，請在重試前儲存 `export.log`，並在 GitHub Issues 中附上顯示卡、驅動程式、FFmpeg 版本與渲染設定。

### 手動調整匯出參數（選填）

手動設定前請先關閉自動加速。

無論使用哪種顯示卡，都可以在**渲染設定**中按住 **Ctrl** 點擊渲染或加入佇列，減少進度畫面刷新；匯出時也可以取消勾選**顯示預覽**。這兩項操作都會維持原本設定的輸出影格率。

如果顯示卡與驅動程式支援 H.264 NVENC，且所用 FFmpeg 包含 `h264_nvenc`，可以手動使用 **NVIDIA NVENC** 減輕 CPU 編碼負擔。光影渲染與從顯示卡讀回畫面仍可能限制匯出速度。

1. 選擇預設渲染器與 **MP4 - 一般品質**，寬高均使用偶數，並先以新檔名試匯出幾秒。
2. 在**命令列設定**中備份原有兩個欄位。保留**命令**欄原值，只將**命令列參數**整欄替換為下一行。保留所有 `%…%` 預留位置與引號。更換預設集後請重新檢查參數。

```text
-y -f rawvideo -pix_fmt bgra -s %WIDTH%x%HEIGHT% -r %FPS% -i - %FILTERS%-an -c:v h264_nvenc -preset p4 -rc vbr -cq 23 -b:v 0 -pix_fmt yuv420p "%FILENAME%"
```

**僅在已經使用 2× 反鋸齒時試用 CUDA 縮放。** 若 FFmpeg 同時支援 `hwupload_cuda` 和 `scale_cuda`，可以改用下面一行，在 GPU 上將寬高各縮小一半，再以 NVENC 編碼。它會取代 ReplayMod 內建的縮放。其他反鋸齒設定請使用上一行，否則輸出尺寸會出錯。不建議只為了提速而開啟 2×，因為它會讓遊戲渲染四倍的像素。

```text
-y -f rawvideo -pix_fmt bgra -s %WIDTH%x%HEIGHT% -r %FPS% -i - -vf format=nv12,hwupload_cuda,scale_cuda=iw/2:ih/2 -an -c:v h264_nvenc -preset p4 -rc vbr -cq 23 -b:v 0 "%FILENAME%"
```

**驗證與還原：** 檢查遊戲目錄 `export.log` 的 `Stream mapping` 中是否有 `h264_nvenc`，再核對解析度、畫質與耗時。若匯出失敗或沒有改善，點擊參數旁的 `X` 還原預設集，或貼回備份的兩個欄位。`X` 也會清除自訂的 FFmpeg 路徑。歡迎社群透過 PR 提供經過實測的 AMD 設定。

## 回報問題須知

請透過 [mclo.gs](https://mclo.gs/) 上傳日誌，並註明 GTNH 版本與額外安裝的模組。使用其他方式分享日誌，可能無法提供足夠資訊來定位問題。

若未上傳日誌，只提供崩潰截圖，也未說明額外安裝的模組，Issue 很可能會以 **Not planned** 關閉。

為確保交流順暢，請您使用中文或 **English** 提交 Issue。

## 更新紀錄

**v1.0** — 借鏡 [replaymod-gtnh-compat](https://github.com/Luoxueruoling/replaymod-gtnh-compat) 專案的探索，讓 ReplayMod 能在 GTNH 環境中運作。本版本不包含其他相容性功能。

**v1.1** — 修正於模組新增的維度之間跨維度移動時，回放錄影崩潰的問題。

**v1.2** — 修正 JourneyMap 因空指標例外（NullPointerException，NPE）反覆大量輸出日誌的問題。

**v1.3** — 修正跳轉錄影時，機器 GUI 反覆開啟並堆疊的問題。

**已知問題：** GTNH 是大型整合包，本身佔用較多記憶體。長距離往回跳轉有機率觸發記憶體不足錯誤（OutOfMemoryError，OOM），請勿在記憶體較少的環境使用。被抑制的畫面仍可能產生 ModularUI2 日誌雜訊，忽略即可，不影響遊戲。

**v1.4** — 修正開啟 Tinkers’ Construct 模組的 Crafting Station（合成站）介面導致遊戲崩潰的問題。

**v1.5** — 修正 v1.4 的修正所導致的 Crafting Station 介面透明問題。

**v1.6 — 重要更新。** 修正新版 GT 工具包可能導致整個回放卡住的問題。沿用 v1.3 的方式，在回放期間抑制機器 GUI 的開啟與關閉，避免干擾回放編輯。可在設定檔中重新調整 GUI 抑制。

**v1.7 — 重要更新：重大缺陷修正。** 修正原版地形與 GTNH 修改後的地形存在差異，導致拆分錄影或影片時地形區塊封包遺失，進而無法載入錄影或回放呈現虛空的問題。**新增地形修補：** 以拆分前的上一段回放為基準，為 v1.7 之前建立的舊回放補充缺失的地形，避免區塊封包遺失造成虛空。

**可能發生的問題：** 拆分點恰好位於維度切換點時，可能導致遊戲崩潰。此問題較難重現，尚未確認。

**v1.8** — 修正開啟光影時，Angelica 渲染回放相機實體可能產生玩家形狀陰影的問題。

**已知問題：** GTNH 使用 Angelica 並包含真實黑暗類模組。除 Complementary 系列外，其他光影包可能使黑暗區域難以看清；排查時建議先移除 Darkerer 模組再試。

**v2.0 — 重要更新。** 新增實驗性硬體匯出加速，可偵測 NVIDIA（建議）、AMD 與 Intel 顯示卡並自動設定參數。AMD 與 Intel 尚未在對應硬體上實測。同時修正了在回放中使用 FindIt 按下 T 搜尋物品時，相機視角被扭轉的問題。

**v2.1 — 舊錄影檔移轉。** 支援在 GTNH 2.9.3 中編輯及匯出 2.9.2 錄影檔的相容副本，修正舊版 WAILAPlugins 設定導致重播時地形消失的問題。新增 macOS 和 Linux 實驗性硬體匯出支援。

## 未來規劃

- 修正暮色森林的保護結界影響相機視野的問題（難度較高）。
- 以 Qz-UILib 為基礎重構 ReplayMod 介面，使其符合現代化編輯風格。可預見的未來暫無此計畫。

## 致謝

- ReplayMod 原作者：**CrushedPixel**、**johni0702**。
- 相容補丁層思路作者 Luoxueruoling 與專案：[replaymod-gtnh-compat](https://github.com/Luoxueruoling/replaymod-gtnh-compat)。
- AI 輔助工具：DeepSeek V4.1-Flash-1214、ChatGPT 6.3-Astra、Codex，以及 DSH 工具。
