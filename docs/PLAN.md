# 后续规划（2026-12-14 定稿，Lead + GPT-6.3-Astra）

配套：`COLLABORATION.md`（协作规程）、`CODE_STYLE.md`（代码风格）、`工作记录.md` §54/§55/§56/§57。
口径：每完成一个任务走「Lead 可行性与方案确认 → 用户拍板 → Astra 主施工 → Lead 复核/构建 → 用户实机 → beta → release」，不跳步；实机测试只由用户执行。

## 已确认的行为决定

- 回放中（含 1x / 暂停 / 导出）**modularui2 OpenGui 一律不执行**（用户 m01636 确认接受，回放中看不到 MUI 机器界面）。
- 保留回退开关 `config\replaycompat.cfg` → `suppressModularUiGuis=true`（用户确认保留）。

## 优先级总表

| 任务号 | 内容 | 阶段 | 状态 | 依赖 |
|---|---|---|---|---|
| T-20261214-01 | beta1.10：回放期 MUI OpenGui 全静音 | beta | 已完成并进入 release1.6（实机通过，文档已同步） | — |
| T-20261214-02 | 拆分录像修复产品化（去掉外部脚本） | Alpha→beta | 待设计确认 | T-01 之后 |
| T-20261214-04 | beta1.11：键位修复（单次按键 ReplayMod 热键失效，Controlling 取消 onTick 致 KeyBindingEventCallback 不触发）+ GUI/键盘增强 | beta | 已完成并进入 release1.6（§70/§72；用户实机确认 GUI 不再渲染、热键正常、前跳/暂停/倍速/关键帧/1080p60 导出一致；10,911,381 B，SHA256 `3C342E0B…DDC9F`） | — |
| T-20261215-01 | 暮色结界盒（EntityTFProtectionBox）回放视角处理 | Alpha | 待选型 | — |
| T-20261215-02 | README.ko 补齐 2026-12-06 拆分说明 | 文档 | 已随 release1.6 文档同步完成 | — |
| T-20261215-03 | 1080p60 无 PBO 导出卡顿预研 | 预研 | 待做 | — |
| T-20261216-01 | GTNH 2.10 预研（依赖漂移 + mixin 目标指纹）+ AE2-NH 影响分析 | 预研 | 待做（AE2-NH 影响分析与预研清单见 §65） | — |
| M-01 | MixinJourneymapWorldName 注入失败（JM 6.0.x） | 维护 | 待修 | — |
| M-02 | MixinGuiTimeline* 方法覆盖冲突改名 | 维护 | 待修 | — |
| M-03 | 非 MUI/非 GT 机器 GUI 回放堆叠残留（EnderIO 管道等，GuiExternalConnection） | 维护 | 已由 release1.6 回放容器界面抑制覆盖（待确认无残留） | — |
| T-20261214-03 | 文档：AI 协作声明（四语言 README / NOTICE / RELEASE_NOTES） | 文档 | 已随 release1.6 文档同步完成 | — |

## T-20261214-04 · beta1.11 键位修复（§62 分析）

**现象**：ReplayMod 的「位置/旁观者关键帧」绑 KEYPAD 8 无效；且非冲突热键（H 等）全部无效。
**根因（推断，证据见 §62.2）**：Controlling 的 `MixinKeyBinding` 在 `KeyBinding.onTick` HEAD 无条件 `cancel()`（织入晚于 ReplayMod 的 `MixinKeyboardListener`），ReplayMod 的 RETURN 注入（`KeyBindingEventCallback`）不执行，`KeyBindingRegistry.handleKeyBindings()` 的 `wasPressed()` 循环永不运行。
**方案 1（推荐）**：兼容层每客户端 tick 纯反射投递 `KeyBindingEventCallback.EVENT.invoker().onKeybindingEvent()`；调用点 `ReplayMouseState.tick` 的 `lockedVisible` 早退之前（不改键位/冲突处理/第三方 jar）；反射失败即退回现状；回滚=移除调用。
**不改**：红框冲突键位（用户 m01917）。
**测试范围**：后跳/回跳因 GTNH 后期原生 OOM 属已知问题，不再纳入验收（§71）；其余前跳、连续播放、暂停、倍速、关键帧、导出、退出回放照常。
**复核（§64，2026-12-14 21:21 Lead；A1 建议勘误见 §67）**：独立复核 + 联合测试通过；阻塞项 A1：`ReplayKeyEventPoller.allowBridgePress()` 依赖 `ReplayGuiPolicy.keySession()`（受 `enableReplayKeyEventFallback` 开关影响），开关为 false 时返回 true，导致 `ReplayKeyBridge` 焦点保护失效（`failed=true` 时同理 fail-open）。**修正口径以 §66/§67 为准**：会话查询、client 更新、焦点反射须独立于补偿开关与注册表解析；无有效会话/焦点未知/反射或补偿失败时对新按下 fail-closed（不转发），不改变原生输入；不得只改 `keySession()`（否则关闭补偿时 client 恒 null 会拒绝全部合法桥接输入）。并建议退出回放清零 `lockedVisible`。修正并补测试前不正式打包 beta1.11。

## T-20261214-01 · beta1.10 回放期 MUI OpenGui 全静音

**要解决**：§55 的 modularui2 OpenGui 异常断线/卡死（工具箱 `orElseThrow`、`PlayerInventoryGuiData` NPE），以及 §47 的回放内 GUI 堆叠（8x 倍速、t=0 squash 刷屏）。

**行为**：
- 回放进行中：`com.cleanroommc.modularui.network.packets.OpenGuiPacket#executeClient` HEAD 直接 `ci.cancel()`；不构造 UI，因此不抛错、不开屏、不堆叠。
- 非回放（正常游戏）：行为不变。
- 配置 `suppressModularUiGuis=true`（默认 true）；`false` 时完全退回原行为。
- 日志：每次回放第一次拦截时打一条 `[replaycompat] beta: replay GUI suppression ...`，不逐包刷屏。

**实现清单**：
1. `util\ReplayGuiPolicy.java`（新）：`shouldSuppress()` = 配置开关 && 回放上下文存在；`logSuppressedOnce(...)`。回放判定用反射缓存（参考 `JumpScreenCloser` 对 `ReplayModReplay` 的取法），不动 MC 字段。
2. `mixin\MixinOpenGuiPacketReplaySuppress.java`（新）：`@Mixin(targets = "com.cleanroommc.modularui.network.packets.OpenGuiPacket")`，`@Inject(method = "executeClient", at = @At("HEAD"), cancellable = true, remap = false, require = 0)`，整体 `try/catch (Throwable)`。
3. `overlay\mixins.replaycompat.json`：`client` 列表新增一条。
4. 配置读写复用现有 `config\replaycompat.cfg`（`SplitWarning` 已有读写，抽公共或照抄即可）。

**风险 / 回滚**：
- 低。若 MUI 升级改动包类：`require = 0` 退化为无操作。
- 回滚：配置改 `false`；或回退到 beta1.9 jar。

**验收（用户实机）**：
1. 打开含 GT 工具箱操作的录像（2026-12-14 的 `2026_12_10_18_08_28.mcpr` / `2026_12_10_13_09_41.mcpr`），8x 播放 + 多次跳转 + 编辑；
2. 日志无 `SimpleChannelHandlerWrapper exception`（modularui2）、无 `OpenMods ... onDisconnect` 异常断线、无 100 s 级停顿；
3. 正常游戏中打开任意 GT 机器界面正常；
4. 关闭开关后重启，行为退回（可选抽查）。

**交付物**：`dist\Replaymod-2.5.2-GTNH-beta1.10.jar`、哈希、安装到实例、§58 收口、KNOWN_ISSUES 更新。

## T-20261214-02 · 拆分录像修复产品化

**背景**：§28 起，拆分后第二段因 squash 快照把 ChunkAPI 包重序列化为原版格式而丢区块；目前用外部 Python 工具生成 `_1-fixed2.mcpr`（把原始地形包插到 S01 JoinGame 之后）。用户要求"尽量不用外部脚本"。

**候选方案**：
- A（推荐先做，风险中低）：回放中心/编辑器内加"修复拆分回放"入口，复用同一份 Java 修复逻辑（读 raw 原始录像 → 取 t=0 地形包 → 插入 JoinGame 之后），弹出进度，产出 `_fixed` 文件；
- B（体验最好，风险中）：拆分完成后自动修复所有分段；
- C（不推荐）：继续外部脚本。

**待用户拍板**：A 还是 B；是否同时修复已有 `_0/_1`（需要 raw 原始文件在位）；多段拆分（_0.._n）是否都处理。
**技术要点**：处理 `loginPhase`（地形包必须在 S01 JoinGame 之后）；S26 逐区块去重（当前 v2 为全量前置）；维度混入检查；写出后校验包流；大文件用后台任务 + 进度弹窗，不阻塞客户端线程。

## T-20261215-01 · 暮色结界盒

**背景**：暮色森林的 `EntityTFProtectionBox`（结构保护盒，`sendAreaProtectionPacket` 广播、客户端生成、3 秒、`RenderTFProtectionBox` 半透明盒）在回放的第三方视角下可见并遮挡画面。
**候选**：A 仅在自由相机/回放相机时隐藏该实体渲染（推荐）；B 回放中全部隐藏；C 只保留粒子不渲染盒体。
**风险**：A 低（纯渲染过滤），B/C 低-中；都需实机确认暮色森林 2.7.47 的实体类名与渲染器。
**验收**：在暮色结构保护区域附近的回放，第三人称/自由相机看不到盒子；非回放时原样显示。

## 其余任务要点

- **T-20261215-02**：`README.ko.md` 补 2026-12-06 拆分说明 + 1.5 弹窗说明，与 zh/en/ja 对齐；同步 `D:\GitHub Project\Replaymod For GTNH`（提交仍由用户做）。
- **T-20261215-03**：`MixinPipelinesNoPbo` 在 Angelica 下禁用 PBO 导致 1080p60 导出慢；预研是否可用无 `long` 的读回路径/分块异步读回，只出分析不改代码。
- **T-20261216-01**：写离线扫描脚本：对 GTNH 2.10 的 mods 目录做 GTNHLib/UniMixins/Angelica/GT 版本对比 + 对每个 mixin 目标做类/方法存在性指纹，输出报告。**AE2-NH（2.10/3.0 已加入）影响与预研清单见 §65**：重点复核 `MixinAe2PartAccessorNullMop` 目标 `appeng.integration.modules.waila.part.PartAccessor#getMaybePart`、`libs\ae2.jar` 依赖、`tools\check-gtnh-compat.ps1` 的 AE2 jar 匹配规则；核心回放预计无需整体重适配。
- **M-01**：JourneyMap 6.0.x `getWorldName` 单参重载，当前注入失败；改为按描述符匹配或加单参注入点。
- **M-02**：`MixinGuiTimelineClickProbe` 与 `MixinGuiTimelineViewportGuard` 在 `AbstractGuiTimeline` 上同名私有方法 `replaycompat$resolve` / `field`，改唯一名。

## 执行顺序建议

1. T-01（先做，最阻塞用户日常使用）→ 用户实机 → beta1.10 文档与 §；
2. 与用户确认 T-02 形态后实现（改动较大，放 Alpha 优先）；
3. T-20261215-02 / M-01 / M-02 小修可穿插；
4. T-20261215-01 需要暮色录像复现后再动 Alpha；
5. T-20261216-01 在 2.10 发布前完成即可。

## 协作执行约定（摘要，2026-12-14 19:03 更新）

- 主施工 = GPT-6.3-Astra：改文件前在 `工作记录.md` 写 `CLAIM: 路径 by Astra T-...`，负责风险确认、代码推理与编写，并把改动文件/风险点/未验证假设写回 §。
- Lead 负责可行性与方案确认（与用户）、离线取证、复核、构建、打包、文档与跨模型交接；不在 Astra 施工期间改同一文件。
- 用户：决策、实机测试、`git commit/tag/push`、发布。
- § 只追加不复排；Astra 的复核/回答如无法直接改工作树，放 `collab\inbox\astra\` 由 Lead 应用。
- 每次构建/安装前确认游戏已退出。
