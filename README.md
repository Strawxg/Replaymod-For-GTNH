<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/images/Ocean.png">
    <source media="(prefers-color-scheme: light)" srcset="docs/images/Frost.png">
    <img src="docs/images/Frost.png" alt="ReplayMod for GT New Horizons" width="160" height="160">
  </picture>
</p>

# ReplayMod 1.7.10 · GT New Horizons 兼容补丁

**简体中文** | [English](README.en.md) | [日本語](README.ja.md) | [한국어](README.ko.md)

> 让 **ReplayMod 1.7.10（2.5.2）** 在 **GTNH 2.9.0 – 2.9.2（Java 17–26 / lwjgl3ify）** 上正常工作：
> 录制、回放、导出视频。
> 基于 ReplayMod（MIT，原作者 **CrushedPixel** / **johni0702**）。

**当前版本：Release 2.0** · 对应 jar：`Replaymod-2.5.2-GTNH-release2.0.jar`（`10,946,585` 字节，`SHA-256 00D7B2EF2F7C70CA2DC0D99028F7EAAEB2787076716406CC9F23D8502CB9BB09`）

**2.0 更新**

- **FindIt 物品检索**：回放收到容器位置时，自由相机不再自动转向。普通游戏中的自动转向设置和检索高亮仍然有效。
- **硬件导出加速（实验性）**：首次使用默认关闭。启用后，ReplayMod 会试用本机可用的硬件编码器，并为符合条件的任务自动填入参数。

> ⚠️ **免责声明（务必阅读）**：本补丁层的实现**主要由 AI 编码代理协作完成**（1.0–1.5 版由 DeepSeek V4.1 Pro / Flash 实现；自 2026-12-14 起由 GPT-6.3-Astra 主施工，DeepSeek 负责取证与复核）；维护者本人不是专业程序员，未完全掌握相关计算机代码知识。因此本项目**可能存在未知缺陷、兼容性问题或数据风险**。请**自行评估风险**后使用；欢迎反馈问题，但**不保证及时修复**。

---

## 这是什么

本仓库是**补丁层（patch layer）**，不重编译 ReplayMod 源码，而是在运行时用 Mixin/ASM 对官方
`replaymod-1.7.10-2.5.2.jar` 注入补丁，并为 GTNH 补齐运行时依赖（UniMixins / GTNHLib / LWJGL3ify）。

- **不包含任何 ReplayMod / Forge / Minecraft 源码**（见 [`NOTICE.md`](NOTICE.md)）。
- 产物是一个**完整替代**官方 jar 的补丁 jar（内含原版全部类 + 补丁层）：
  **不需要**再放原版 ReplayMod。

## 安装

1. 下载 `Replaymod-2.5.2-GTNH-release2.0.jar`，放入 GTNH 实例的 `mods/`。
2. 确保 `mods/` 里有以下**运行时依赖**（缺一不可）：

   | 依赖 | 最低版本 | 说明 |
   |---|---|---|
   | UniMixins | 0.1.7 | Mixin 0.8.7 运行时 |
   | GTNHLib | 0.6.6 | GTNH 公共库 |
   | LWJGL3ify | 1.5.7（+ forgePatches） | Java 17+ 下的 LWJGL3 兼容层 |

3. **务必移除原版** `replaymod-1.7.10-2.5.2.jar`：
   两者 modid 相同（`replaymod`），同时放会重复加载冲突。
4. 启动游戏，主菜单右侧出现「回放中心」入口；按 ReplayMod 键位（默认）开始/停止录制。

## 导出视频需要 ffmpeg

ReplayMod 导出视频依赖 **ffmpeg**。ReplayMod 会按下面顺序查找（Windows）：

1. `<游戏目录>\ffmpeg\bin\ffmpeg.exe`（**推荐**）
2. 否则递归搜索**整个游戏目录**里的任意 `ffmpeg.exe`
3. 都找不到 → 导出时提示「要渲染视频需要安装 ffmpeg」

**装法（二选一）**：

- **推荐**：把下载的 Windows 版 `ffmpeg.exe` 放到
  `<游戏目录>\ffmpeg\bin\ffmpeg.exe`
  （`<游戏目录>` 即该实例的 `.minecraft` / 版本目录）。
- 或：把 `ffmpeg.exe` 放到游戏目录任意位置。

**下载**：<https://ffmpeg.org/download.html> 或 <https://www.gyan.dev/ffmpeg/builds/>
（需含 `libx264` 的构建；essentials / full 均可）。
本补丁在 **ffmpeg 9.1 full_build** 上实测导出正常。

## 硬件导出加速（实验性）

1. 在渲染设置中选择「默认渲染」和「MP4 - 一般质量」。首次建议使用 1920×1080，关闭抗锯齿。
2. 打开「命令行设置」，点击「硬件导出加速（实验性）· 关」。看到「本功能为实验性功能，稳定性仍在测试中，是否启用？」后选择「启用」。
3. 等待按钮显示检测结果。检测期间再次点击可取消。关闭加速即可恢复原参数。

FFmpeg 依次试编码 **NVIDIA NVENC → AMD AMF → Intel QSV**，使用首个通过的编码器。若均不可用，则沿用原参数。只有在已选 2× 抗锯齿、使用 NVENC 且 CUDA 缩放测试通过时，才会改用 CUDA 缩放。

自动填参要求默认 FFmpeg 命令和原始预设、不导出深度图、抗锯齿关闭或为 2×，输出宽高均为不超过 4096 的正偶数。自定义命令和参数会保留。曾在旧版仅启用 NVIDIA 加速的用户，如需检测其他品牌，请先关闭再重新启用。

AMD 和 Intel 尚未在对应硬件上实测。遇到问题时，请在重试前保存 `export.log`，并在 Issues 中附上显卡、驱动、FFmpeg 版本和渲染设置。

### 手动调整导出参数（可选）

手动设置前请先关闭自动加速。

先试试在渲染设置里按住 **Ctrl** 点击渲染或添加到队列，减少进度界面刷新。渲染时也可以取消勾选「显示预览」。这两项适用于各品牌显卡，成片帧率保持原设置。

**NVIDIA 用户可手动使用 NVENC 编码。** 需要支持 H.264 NVENC 的显卡、可用的驱动和带 `h264_nvenc` 的 FFmpeg。它能减轻 CPU 编码负担。光影渲染和从显卡读回画面仍可能限制导出速度。

1. 选择普通渲染和「MP4 - 一般质量」，宽高均用偶数，先用新文件名试导出几秒。
2. 在「命令行设置」里备份原有两栏。保留「命令」栏原值，只把「命令行参数」整栏替换为下面一行。保留所有 `%…%` 占位符和引号。更换预设后请重新检查参数。

```text
-y -f rawvideo -pix_fmt bgra -s %WIDTH%x%HEIGHT% -r %FPS% -i - %FILTERS%-an -c:v h264_nvenc -preset p4 -rc vbr -cq 23 -b:v 0 -pix_fmt yuv420p "%FILENAME%"
```

**仅在已经使用 2× 抗锯齿时试用 CUDA 缩放。** 若 FFmpeg 同时支持 `hwupload_cuda` 和 `scale_cuda`，可以改用下面一行，将宽高各缩小一半再用 NVENC 编码。它会替代 ReplayMod 自带的缩放。其他抗锯齿档位请用上一行，否则成片尺寸会出错。为了提速无需开启 2×，它会让游戏渲染四倍像素。

```text
-y -f rawvideo -pix_fmt bgra -s %WIDTH%x%HEIGHT% -r %FPS% -i - -vf format=nv12,hwupload_cuda,scale_cuda=iw/2:ih/2 -an -c:v h264_nvenc -preset p4 -rc vbr -cq 23 -b:v 0 "%FILENAME%"
```

**验证与恢复**　检查游戏目录 `export.log` 的 `Stream mapping` 是否有 `h264_nvenc`，再核对分辨率、画质和耗时。若失败或没有改善，点击参数旁的 `X` 恢复预设，或粘回备份的两栏。`X` 也会清空自定义 FFmpeg 路径。AMD 加速参数待社区提供实测 PR。

## 光影（Shaders）与照明模式兼容性警告

ReplayMod 的照明模式（FullBrightness）只修改原版 `gammaSetting`（Gamma 模式设为 1000）或附加夜视效果，影响的是原版光照贴图；启用光影后光照由光影包自行计算，是否生效取决于光影包是否兼容：

- **已实测正常**：Complementary Unbound r5.10（显式把 `screenBrightness > 1.0` 当作 fullbright 处理）。
- **已实测不兼容**：BSL v10.1.8、Steadfast 0.9.0 —— 光影包按原始光照贴图坐标自行计算亮度，不读取/不认可 `screenBrightness > 1`，因此回放中开启照明模式后黑暗区域仍看不清（配合真实黑暗类模组如 Darkerer 会更黑）。其它未做 fullbright 兼容的光影包也可能存在同样问题。
- 这属于光影包与 ReplayMod 照明模式的兼容性问题，**不是 ReplayMod 或本补丁的缺陷**；关闭光影或换用兼容光影即可恢复。该问题同样会影响启用光影时的视频导出画面（导出所见即当前渲染结果）。
- 是否在开启照明模式时检测并提示或临时关闭不兼容光影，留待后续评估。

**自由摄像机的玩家形阴影（1.8 已修复，A3-M）**：与上述照明模式兼容性问题无关。1.8 起回放合成的 `CameraEntity` 在 `RenderManager` 实体分发入口被跳过，不再进入光影的 shadow map；被录制玩家、观战对象与其它实体的阴影不受影响，也不需要关闭玩家阴影。已在 GTNH 2.9.2（Angelica 2.2.46）下用 SteadFast 0.9.0 与 Complementary Unbound r5.10 实测通过；BSL 仅加载未做视觉验收，其它光影或版本未逐一验证。

## 已知限制（Release 2.0 接受）

- **回放期间的 JourneyMap NPE 刷屏已在 1.2 修复**：以前每次维度切换都会打一组
  `Couldn't get service name: java.lang.NullPointerException ... getRealmsServerName()`，现在不再出现
  （回放期间 JourneyMap 拿到的是一个固定的世界名；非回放状态行为不变）。
- **回放遇到「未注册维度」会被跳过（1.1 已修复崩溃）**：例如 PersonalSpace 的个人维度（维度 180）。
  旧版本会直接抛 `IllegalArgumentException: Could not get provider type ...`；现在会**保留当前世界**并写一行日志
  `[replaycompat] skipped respawn to unregistered dimension N`。代价是那一段维度切换不会真的切过去（画面停在原维度）。
  判断依据是 `DimensionManager.isDimensionRegistered`，不写死任何维度名；GC 等正常注册的维度行为完全不变。
- **跳转后的容器界面会被自动清理（1.3 新增）**：在回放里跳到某个时间点后，回放会按录像重开当时的 GT 机器界面 / NEI 容器 /
  箱子等，以前它们会留在屏幕上盖住时间轴、要逐个按 ESC 关。1.3 起跳转会武装一个守卫：在 `Minecraft#displayGuiScreen` 上
  直接拒绝这些 `GuiContainer` 界面的显示，并清掉 jGui 包装层遗留的绘制残留；守卫在「回放时间越过跳转点 +5 秒」或 60 秒
  上限时解除。聊天框、ESC 菜单、ReplayMod 自己的界面一律不受影响。
- **回放中其它 mod 的容器界面不再显示（1.6 新增）**：回放期间（含连续播放、暂停、8x、跳转与导出）不会显示 GT 机器（ModularUI2）、
  箱子、背包、EnderIO 管道等第三方容器界面，时间轴不会再被它们盖住；ReplayMod 自身界面、聊天框与 ESC 菜单不受影响，
  正常游戏行为不变。可在 `config/replaycompat.cfg` 中把 `suppressModularUiGuis`（MUI 数据包）与
  `suppressReplayContainerGuis`（容器界面）设为 `false` 回退。
- **超长回跳可能内存不足**：回跳会让 ReplayMod 重建世界并从录像开头重放（`doJump` 的重发循环还可能把目标一路推到录像
  结尾，实测一次 75 分钟录像被整段重放、耗时 37 秒）。5 GB 堆会 OOM；建议 **6–16 GB** 堆，并在长回跳前重启客户端。
- **回放中被抑制的 GT 机器界面（ModularUI2）自 1.6 起在构造前拦截**，通常不再出现 `ModularUI: Failed to resize sub tree ...`
  聊天提示或日志 NPE；若把 `suppressModularUiGuis` 设为 `false` 仍可能出现。
- **中途开始录制的录像可能缺地形 / 缺玩家条目**：ReplayMod 只在区块/玩家首次到达时记录。
  *建议*：开启 ReplayMod 的 **自动开始录制（AUTO_START_RECORDING）**，从进世界就开始录。
- **回放里「人消失」通常是相机视角问题**（相机贴在第一人称/旁观者身上），不是实体丢失；用自由相机查看。
- 更完整的已知问题见 [`docs/KNOWN_ISSUES.md`](docs/KNOWN_ISSUES.md)。

- **旧已拆分回放的后段可能没有地形（1.7 起新拆分已修复，旧分段可恢复）**：在回放中心把录像拆成 `_0` / `_1` 后，1.6 及以前产出的后段打开时玩家周围可能不加载区块（夜空、脚下没有地面）。
  根因是拆分时 ReplayMod 的 ReplayStudio 把世界快照按**原版 1.7.10** 的包格式重写，而 GTNH 的 ChunkAPI / EndlessIDs 扩展了区块包格式，客户端解析失败后把这些包丢弃。
  **1.7 起**：新拆分与停止后重新开始录制时，切点快照直接保留 GTNH 原始地形包（S21/S22/S23/S26），后段开场按原样补齐，不再改写为原版格式；代价是录像体积与内存占用会增加，请保留 `raw/` 中的原始录像。若一次剪切跨维度且起始维度未知，为安全起见会中止处理。拆分确认弹窗（继续拆分 / 取消 / 备份后继续 / 不再提示）仍保留。
  **1.7 之前**已拆好的旧分段：在编辑界面选中标准 `_1` 或更后的分段，点击「从 raw 恢复旧分段地形（另存副本）」，补丁会从 `raw/` 中唯一匹配的原始录像恢复缺失的地形包，另存为新的 `-recovered.mcpr` 副本，不覆盖任何现有文件；没有匹配的原件时无法恢复，也不能修复录制中途的任意剪切。恢复后的副本回放时，开场可能出现的模组容器 OpenGui 由上面的 FML OpenGui 前置保护拦截。
- **拆分后的后段可能堆叠之前打开的容器界面（2026-12-06 新增，1.6 已被界面抑制覆盖）**：快照会把切点之前打开的 ModularUI2 界面状态（约 1.8 万个包）在 0 秒重放；1.6 起回放期间容器界面与 MUI2 OpenGui 均被抑制，该堆叠不再出现。1.7 起在回放激活时还会于构造容器之前取消 FML OpenGui 数据包（例如储物桶界面），避免旧副本因缺少方块实体数据而在开场抛出空指针、被 FML 当作致命错误终止回放连接；该保护独立于 `suppressModularUiGuis` / `suppressReplayContainerGuis` 等界面开关。不影响录像本身。
- **1.7 的实机验证范围与边界**：新功能先在 alpha 测试版（0.1–0.4）上实机确认，正式包 release1.7 与之功能代码一致（差异仅文案、日志、注释及移除实验类）。暂停 / 继续与纯剪切下的地形快照路径、跨维度剪切的中途中止、无标记（marker）的普通保存、长录制与异常保存提示、超长回跳内存等边界未在 1.7 单独复验；回放开场仍可能出现约 20 行 `Failed to get world for dimension ID: 0` 的无害日志噪声。
- **回放热键（1.6 修复）**：GTNH 中 Controlling 会取消 `KeyBinding.onTick`，导致 ReplayMod 的 `KeyBindingEventCallback` 不触发、单次按键类热键（小键盘与非冲突键位）失效。1.6 增加每 tick 补偿与焦点保护后已恢复正常；红框冲突键位不做修改。可用 `enableReplayKeyEventFallback=false` 关闭补偿。
- **回放中打开匠魂制造站界面会崩溃（2026-12-06 修复，1.5 修正 1.4 的无箱回归）**：回放里缺少容器簿记，`CraftingStationGui.drawChest` 对空 `ChestLayout` 无保护，直接 NPE 崩溃；属上游 TConstruct 缺陷。**1.4 起本补丁在客户端渲染入口加了防御守卫**；但 1.4 的守卫在「制造站没有相邻箱子」（此时布局本就合法地为空）时也会取消背景绘制，导致界面透明。**1.5 起守卫先判断是否有箱子：无箱直接交还原逻辑；仅「有箱但布局缺失」才重建、仍缺失则跳过背景绘制**，带箱界面与 1.4 一致。*建议*：使用 1.5 及以上版本。

## 构建（可选，从源码复现 jar）

详见 [`docs/BUILDING.md`](docs/BUILDING.md)。需要：

- **JDK 8**（编译补丁层）、**JDK 25 + Gradle 9.4.1**（用 RFG 产出反编译基座 `recompiled_minecraft-1.7.10.jar`）
- 编译依赖（**不随仓库分发**）：官方 `replaymod-1.7.10-2.5.2.jar`、Forge 1.7.10 dev jar、
  launchwrapper、netty、gson、guava、asm、AE2 等
- 两步：`tools/build.ps1` 编译补丁层 → `tools/apply.ps1` 注入官方 jar

## 许可与致谢

- 本补丁层以 **MIT** 发布（见 [`LICENSE`](LICENSE)）。
- 基于 **ReplayMod**（MIT，原作者 **CrushedPixel**、**johni0702**）；补丁 jar 内保留其 `LICENSE.txt`。
- 第三方组件说明见 [`NOTICE.md`](NOTICE.md)；与上游的精确关系（含目标 jar 的 SHA-256）见 [`UPSTREAM.md`](UPSTREAM.md)。
- 思路致谢：补丁层方案借鉴了 [`replaymod-gtnh-compat`](https://github.com/Luoxueruoling/replaymod-gtnh-compat) 项目的探索，特此感谢。
