<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/images/Ocean.png">
    <source media="(prefers-color-scheme: light)" srcset="docs/images/Frost.png">
    <img src="docs/images/Frost.png" alt="ReplayMod for GT New Horizons" width="160" height="160">
  </picture>
</p>

# ReplayMod 1.7.10 · GTNH 兼容补丁

[English](README.md) | **简体中文** | [繁體中文](README.zh-TW.md) | [日本語](README.ja.md) | [한국어](README.ko.md)

> ⚠️ **免责声明（务必阅读）**：本补丁层主要由 AI 编码代理协作完成。1.0–1.5 版由 DeepSeek V4.1 Pro / Flash 实现；自 2026-12-14 起，由 GPT-6.3-Astra 主导实现，DeepSeek 协助取证与复核；后续由 Codex 接手项目维护。维护者本人不是专业程序员，未完全掌握相关代码知识。因此，本项目**可能存在未知缺陷、兼容性问题或数据风险**。请自行评估风险后使用；欢迎反馈问题，但无法保证及时修复。如果您具备相关专业知识，欢迎提交 PR 协助修复。

## 项目用途

让 **ReplayMod 1.7.10（2.5.2）** 在 **GT New Horizons（GTNH）2.9.0–2.9.2（Java 17–26 / lwjgl3ify）** 上正常工作，用于录制、回放和导出视频。本兼容补丁面向 ReplayMod（MIT，原作者 **CrushedPixel**、**johni0702**）。

**GTNH 2.9.3**：已实测录制、拆分以及从主世界进入私人维度的回放。使用 2.9.2 录像的兼容副本成功导出 1080p60 视频（171 帧，`libx264`）。

## 安装

1. 下载 `Replaymod-2.5.2-GTNH-release2.1.jar`，放入 GTNH 实例的 `mods/` 文件夹。
2. 确保已安装以下**运行时依赖**（缺一不可）：

   | 依赖 | 最低版本 | 用途 |
   |---|---|---|
   | UniMixins | 0.1.7 | Mixin 0.8.7 运行时 |
   | GTNHLib | 0.6.6 | GTNH 公共库 |
   | LWJGL3ify | 1.5.7（+ forgePatches） | Java 17+ 下的 LWJGL3 兼容层 |

3. **务必移除原版** `replaymod-1.7.10-2.5.2.jar`。两者使用相同的 modid（`replaymod`），同时加载会产生重复模组冲突。
4. 启动游戏，主菜单右侧会出现 **Replay Center** 入口。使用 ReplayMod 的快捷键开始或停止录制。

## 升级 GTNH 时的迁移注意事项

请先等录像保存和视频导出完成，再关闭游戏并备份旧实例。如果升级后使用新实例，请按上文安装一份兼容的 ReplayMod，并将以下内容从旧实例的游戏目录复制到新实例的对应位置。遇到同名文件时，请保留两份，避免覆盖。

- **录像：** 请完整复制 `replay_recordings/`，包括 `raw/`、所有 `.mcpr` 文件及拆分前的备份。录像文件中已包含保存过的相机路径和标记。请保留原文件名和目录结构，以便恢复拆分录像时找到对应原片。
- **成片与截图：** 按需保留 `replay_videos/` 和 `screenshots/` 中的作品。如果在 `config/replaymod.cfg` 中修改过 `recordingPath` 或 `renderPath`，请以实际目录为准，并在新实例中核对路径。
- **设置（可选）：** 如需沿用原设置，请复制已有的 `config/replaymod.cfg`、`config/replaycompat.cfg`（硬件导出加速和拆分提示）、`config/replaymod-rendersettings.json` 和 `config/replaymod-screenshotsettings.json`。快捷键请在「控制」中重新核对，不建议直接覆盖整个 `options.txt`。
- **FFmpeg：** 若安装在实例内，请复制 `ffmpeg/` 或重新安装。导出前请检查自定义的可执行文件路径和输出路径。`.replay_cache/` 和 `export.log` 无需迁移。

**GTNH 2.9.2 → 2.9.3**：在 **Replay Center** 中单独打开一份旧录像，选择「创建兼容副本并编辑」。继续编辑时，请打开以 `-GT New Horizons 2.9.3-compat.mcpr` 结尾的文件。旧版 `-GTNH293-…` 副本仍可打开。迁移会保留原录像，确认回放和已保存的相机路径正常后，可手动删除原录像。

如果缺少已注册的方块，或无法确认机器型号是否兼容，程序可能会阻止加载。此时请使用原实例。其他版本组合尚未验证。

## 导出视频需要 FFmpeg

ReplayMod 导出视频依赖 **FFmpeg**。在 Windows 上，它会按以下顺序查找：

1. `<GAMEDIR>\ffmpeg\bin\ffmpeg.exe`（**推荐**）。
2. 若未找到，则递归搜索**整个游戏目录**中的任意 `ffmpeg.exe`。
3. 若两处都未找到，导出时会提示需要安装 FFmpeg。

**安装方法（二选一）：**

- **推荐：** 将下载的 Windows 版 `ffmpeg.exe` 放到 `<GAMEDIR>\ffmpeg\bin\ffmpeg.exe`。`<GAMEDIR>` 即该实例的 `.minecraft` 或版本目录。
- 或者，将 `ffmpeg.exe` 放到游戏目录下的任意位置。

**下载：** <https://ffmpeg.org/download.html> 或 <https://www.gyan.dev/ffmpeg/builds/>。请选择包含 `libx264` 的构建，essentials 与 full 均可。本补丁已在 **FFmpeg 9.1 full_build** 上实测导出正常。

## 硬件导出加速（实验性）

硬件导出加速默认关闭。以下步骤适用于默认渲染方式、标准 MP4 预设和自动填入参数功能。

1. 在**渲染设置**中选择默认渲染方式和 **MP4 - 一般质量**。首次建议使用 1920×1080，关闭抗锯齿。
2. 打开**命令行设置**，点击**硬件导出加速（实验性）· 关**。阅读确认提示后选择**启用**。提示内容为：「本功能为实验性功能，稳定性仍在测试中，是否启用？」
3. 等待按钮显示检测结果。检测期间再次点击可取消。关闭加速即可恢复原参数。

FFmpeg 会短时试编码，采用首个通过的编码器。Windows 依次尝试 **NVENC → AMF → QSV**；Linux 先尝试 **NVENC**，再对每个渲染设备依次尝试 **VA-API → QSV**；macOS 尝试 **VideoToolbox**。在 Linux 和 macOS 上，请确保启动器能从 `PATH` 找到 `ffmpeg`。若均未通过，沿用原参数。只有启用 NVENC、已选 2× 抗锯齿且缩放测试通过时才使用 CUDA 缩放。

自动填入参数要求使用默认 FFmpeg 命令和未经修改的预设、不导出深度图，且抗锯齿关闭或为 2×；输出宽高均须为不超过 4096 的正偶数。自定义命令和参数会保留。曾在旧版仅启用 NVIDIA 加速的用户，如需检测其他品牌的编码器，请先关闭再重新启用。

AMD、Intel 显卡以及 macOS、Linux 平台尚未实机验证。遇到问题时，请在重试前保存 `export.log`，并在 GitHub Issues 中附上显卡、驱动、FFmpeg 版本和渲染设置。

### 手动调整导出参数（可选）

手动设置前请先关闭自动加速。

无论使用哪种显卡，都可以在**渲染设置**中按住 **Ctrl** 点击渲染或添加到队列，减少进度界面刷新；渲染时也可以取消勾选**显示预览**。两项操作都不会改变已设置的输出帧率。

如果你的显卡和驱动支持 H.264 NVENC，且所用 FFmpeg 包含 `h264_nvenc`，可以手动使用 **NVIDIA NVENC** 减轻 CPU 编码负担。光影渲染和从显卡读回画面仍可能限制导出速度。

1. 选择默认渲染器和 **MP4 - 一般质量**，宽高均使用偶数，并先用新文件名试导出几秒。
2. 在**命令行设置**中备份原有两栏。保留**命令**栏原值，只把**命令行参数**整栏替换为下面一行。保留所有 `%…%` 占位符和引号。更换预设后请重新检查参数。

```text
-y -f rawvideo -pix_fmt bgra -s %WIDTH%x%HEIGHT% -r %FPS% -i - %FILTERS%-an -c:v h264_nvenc -preset p4 -rc vbr -cq 23 -b:v 0 -pix_fmt yuv420p "%FILENAME%"
```

**仅在已经使用 2× 抗锯齿时试用 CUDA 缩放。** 若 FFmpeg 同时支持 `hwupload_cuda` 和 `scale_cuda`，可以改用下面一行，在 GPU 上将宽高各缩小一半，再用 NVENC 编码。它会替代 ReplayMod 自带的缩放。其他抗锯齿档位请使用上一行，否则成片尺寸会出错。为了提速无需开启 2×，因为它会让游戏渲染四倍的像素。

```text
-y -f rawvideo -pix_fmt bgra -s %WIDTH%x%HEIGHT% -r %FPS% -i - -vf format=nv12,hwupload_cuda,scale_cuda=iw/2:ih/2 -an -c:v h264_nvenc -preset p4 -rc vbr -cq 23 -b:v 0 "%FILENAME%"
```

**验证与恢复：** 检查游戏目录 `export.log` 的 `Stream mapping` 中是否有 `h264_nvenc`，再核对分辨率、画质和耗时。若导出失败或没有改善，点击参数旁的 `X` 恢复预设，或粘回备份的两栏。`X` 也会清空自定义的 FFmpeg 路径。欢迎社区通过 PR 提供经过实机验证的 AMD 配置。

## 提交问题须知

请通过 [mclo.gs](https://mclo.gs/) 上传日志，并注明 GTNH 版本和额外安装的模组。使用其他方式分享日志，可能无法提供足够的信息来定位问题。

如果不上传日志，只提供崩溃截图，也没有说明额外安装的模组，Issue 很可能会以 **Not planned** 关闭。

为保证交流顺畅，请您使用中文或 **English** 提交 Issue。

## 更新记录

**v1.0** — 借鉴 [replaymod-gtnh-compat](https://github.com/Luoxueruoling/replaymod-gtnh-compat) 项目的探索，使 ReplayMod 能在 GTNH 环境中运行。该版本不包含其他兼容性功能。

**v1.1** — 修复在模组新增的维度中跨维度时，回放录像崩溃的问题。

**v1.2** — 修复 JourneyMap 因空指针异常（NPE）反复刷屏日志的问题。

**v1.3** — 修复跳转录像时，机器 GUI 反复弹出并堆叠的问题。

**已知问题：** GTNH 是大型整合包，本身占用较多内存。长距离回跳有概率触发内存溢出（OOM），请勿在低内存环境中使用。被抑制的界面仍可能产生 ModularUI2 日志噪音，忽略即可，不影响游戏。

**v1.4** — 修复打开 Tinkers’ Construct 模组的 Crafting Station（合成站）界面导致游戏崩溃的问题。

**v1.5** — 修复 v1.4 的修复所导致的 Crafting Station 界面透明问题。

**v1.6 — 重要更新。** 修复新版 GT 工具包可能导致整个回放卡住的问题。沿用 v1.3 的方式，在回放期间抑制机器 GUI 的打开和关闭，避免干扰回放编辑。可在配置文件中重新调整 GUI 抑制。

**v1.7 — 重要更新：重大缺陷修复。** 修复原版地形与 GTNH 修改后的地形存在差异，导致拆分录像或视频时地形区块包丢失，进而无法加载录像或回放呈现虚空的问题。**新增地形修补：** 以拆分前的上一段回放为基准，为 v1.7 之前创建的旧回放补充缺失的地形，避免区块包丢失造成虚空。

**可能出现的问题：** 拆分点恰好位于维度切换点时，可能导致游戏崩溃。该问题较难复现，尚未确认。

**v1.8** — 修复开启光影时，Angelica 渲染回放相机实体可能产生玩家形阴影的问题。

**已知问题：** GTNH 使用 Angelica 并包含真实黑暗类模组。除 Complementary 系列外，其他光影包可能使黑暗区域难以看清；排查时建议先移除 Darkerer 模组再试。

**v2.0 — 重要更新。** 新增实验性硬件导出加速，可检测 NVIDIA（推荐）、AMD 和 Intel 显卡并自动配置参数。AMD 和 Intel 尚未在对应硬件上实测。同时修复了在回放中使用 FindIt 按 T 搜索物品时，相机视角被扭转的问题。

**v2.1 — 旧录像迁移。** 支持在 GTNH 2.9.3 中编辑和导出 2.9.2 录像的兼容副本，修复旧版 WAILAPlugins 配置导致回放显示虚空的问题。新增 macOS 和 Linux 实验性硬件导出支持。

## 未来规划

- 修复暮色森林的保护结界影响相机视野的问题（难度较高）。
- 以 Qz-UILib 为基础重构 ReplayMod 界面，使其符合现代编辑风格。可预见的未来暂无这项计划。

## 鸣谢

- ReplayMod 原作者：**CrushedPixel**、**johni0702**。
- 兼容补丁层思路作者 Luoxueruoling 与项目：[replaymod-gtnh-compat](https://github.com/Luoxueruoling/replaymod-gtnh-compat)。
- AI 辅助工具：DeepSeek V4.1-Flash-1214、ChatGPT 6.3-Astra、Codex，以及 DSH 工具。
