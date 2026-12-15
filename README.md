# ReplayMod 1.7.10 · GT New Horizons 兼容补丁

**简体中文** | [English](README.en.md) | [日本語](README.ja.md) | [한국어](README.ko.md)

> 让 **ReplayMod 1.7.10（2.5.2）** 在 **GTNH 2.9.0 – 2.9.2（Java 17–26 / lwjgl3ify）** 上正常工作：
> 录制、回放、导出视频。
> 基于 ReplayMod（MIT，原作者 **CrushedPixel** / **johni0702**）。

**当前版本：Release 1.6** · 对应 jar：`Replaymod-2.5.2-GTNH-release1.6.jar`

**1.6 更新**：修复 ReplayMod 单次按键热键失效（Controlling 取消 `KeyBinding.onTick` 致 `KeyBindingEventCallback` 不触发，含小键盘键位），并新增回放期间的界面抑制：回放中不再显示 ModularUI2（GT 机器）界面，连续播放与跳转期间也会拒绝第三方容器界面（箱子、背包、EnderIO 管道等）叠加到时间轴；正常游玩不受影响。详见下方「已知限制」与配置说明。

> ⚠️ **免责声明（务必阅读）**：本补丁层的实现**主要由 AI 编码代理协作完成**（1.0–1.5 版由 DeepSeek V4.1 Pro / Flash 实现；自 2026-12-14 起由 GPT-6.3-Astra 主施工，DeepSeek 负责取证与复核）；维护者本人不是专业程序员，未完全掌握相关计算机代码知识。因此本项目**可能存在未知缺陷、兼容性问题或数据风险**。请**自行评估风险**后使用；欢迎反馈问题，但**不保证及时修复**。

---

## 这是什么

本仓库是**补丁层（patch layer）**，不重编译 ReplayMod 源码，而是在运行时用 Mixin/ASM 对官方
`replaymod-1.7.10-2.5.2.jar` 注入补丁，并为 GTNH 补齐运行时依赖（UniMixins / GTNHLib / LWJGL3ify）。

- **不包含任何 ReplayMod / Forge / Minecraft 源码**（见 [`NOTICE.md`](NOTICE.md)）。
- 产物是一个**完整替代**官方 jar 的补丁 jar（内含原版全部类 + 补丁层）：
  **不需要**再放原版 ReplayMod。

## 安装

1. 下载 `Replaymod-2.5.2-GTNH-release1.6.jar`，放入 GTNH 实例的 `mods/`。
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

> 默认导出命令为：
> `-y -f rawvideo -pix_fmt bgra -s <W>x<H> -r <FPS> -i - -an -c:v libx264 -b:v <码率> -pix_fmt yuv420p "<out.mp4>"`
> 该命令在 ffmpeg 7/8/9 上均可用。

## 光影（Shaders）与照明模式兼容性警告

ReplayMod 的照明模式（FullBrightness）只修改原版 `gammaSetting`（Gamma 模式设为 1000）或附加夜视效果，影响的是原版光照贴图；启用光影后光照由光影包自行计算，是否生效取决于光影包是否兼容：

- **已实测正常**：Complementary Unbound r5.10（显式把 `screenBrightness > 1.0` 当作 fullbright 处理）。
- **已实测不兼容**：BSL v10.1.8、Steadfast 0.9.0 —— 光影包按原始光照贴图坐标自行计算亮度，不读取/不认可 `screenBrightness > 1`，因此回放中开启照明模式后黑暗区域仍看不清（配合真实黑暗类模组如 Darkerer 会更黑）。其它未做 fullbright 兼容的光影包也可能存在同样问题。
- 这属于光影包与 ReplayMod 照明模式的兼容性问题，**不是 ReplayMod 或本补丁的缺陷**；关闭光影或换用兼容光影即可恢复。该问题同样会影响启用光影时的视频导出画面（导出所见即当前渲染结果）。
- 是否在开启照明模式时检测并提示或临时关闭不兼容光影，留待后续评估。

## 已知限制（Release 1.6 接受）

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

- **拆分回放的后段可能没有地形（2026-12-06 新增）**：在回放中心把录像拆成 `_0` / `_1` 两段后，后一段打开时玩家周围可能不加载区块（夜空、脚下没有地面）。
  根因是拆分时 ReplayMod 的 ReplayStudio 把世界快照按**原版 1.7.10** 的包格式重写，而 GTNH 的 ChunkAPI / EndlessIDs 扩展了区块包格式，客户端解析失败后把这些包丢弃。
  我们另有一个实验性的离线修补方案（未随本仓库发布）：从 `raw\` 原始录像搬运地形包（原字节、不解码），插在后段 `S01 JoinGame` 之后，**尚未实机验证**。1.5 起在编辑器中「插入分割」后点「应用」会先弹确认窗口（继续拆分 / 取消 / 备份后继续，可勾选不再提示）。
  *建议*：拆分后不要期待后段 0 秒就有地形；或暂时不拆分，等修补器验证完。
- **拆分后的后段可能堆叠之前打开的容器界面（2026-12-06 新增，1.6 已被界面抑制覆盖）**：快照会把切点之前打开的 ModularUI2 界面状态（约 1.8 万个包）在 0 秒重放；1.6 起回放期间容器界面与 MUI2 OpenGui 均被抑制，该堆叠不再出现（后段缺地形问题仍未修复）。不影响录像本身。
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
