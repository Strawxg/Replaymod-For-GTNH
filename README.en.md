<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/images/Ocean.png">
    <source media="(prefers-color-scheme: light)" srcset="docs/images/Frost.png">
    <img src="docs/images/Frost.png" alt="ReplayMod for GT New Horizons" width="160" height="160">
  </picture>
</p>

# ReplayMod 1.7.10 · GT New Horizons Compatibility Patch

[简体中文](README.md) | **English** | [日本語](README.ja.md) | [한국어](README.ko.md)

> Makes **ReplayMod 1.7.10 (2.5.2)** actually work on **GT New Horizons 2.9.0 – 2.9.2 (Java 17–26 / lwjgl3ify)**:
> recording, replay, and video export.
> Based on ReplayMod (MIT, by **CrushedPixel** / **johni0702**).

**Current version: Release 2.0** · jar: `Replaymod-2.5.2-GTNH-release2.0.jar` (`10,946,585` bytes, `SHA-256 00D7B2EF2F7C70CA2DC0D99028F7EAAEB2787076716406CC9F23D8502CB9BB09`)

**What’s new in 2.0**

- **FindIt searches**: When a replay receives a container location, the free camera keeps its heading. Search highlights and your normal in-game rotation settings still work.
- **Hardware export (experimental)**: Hardware export is off by default. Once enabled, ReplayMod tests the available encoders and fills in the arguments for supported jobs.

> ⚠️ **Disclaimer (please read)**: this patch layer was implemented **mainly by AI coding agents working together** (releases 1.0–1.5 by DeepSeek V4.1 Pro / Flash; since 2026-12-14, GPT-6.3-Astra as main implementer with DeepSeek handling evidence gathering and review). The maintainer is not a professional programmer and does not fully understand the code, so **unknown defects, compatibility issues or data risks may exist**. Use at your own risk; feedback is welcome, but fixes are not guaranteed.

---

## What this is

An **injection-style patch layer**: it does not recompile ReplayMod's source. Instead it uses Mixin/ASM
at runtime to patch the official `replaymod-1.7.10-2.5.2.jar`, and adds the runtime dependencies GTNH
needs (UniMixins / GTNHLib / LWJGL3ify).

- **Contains no ReplayMod / Forge / Minecraft source code** (see [`NOTICE.md`](NOTICE.md)).
- The artifact is a **complete replacement** for the official jar (all upstream classes + the patch layer):
  you do **not** need the original ReplayMod jar as well.

## Install

1. Download `Replaymod-2.5.2-GTNH-release2.0.jar` and put it into the GTNH instance's `mods/`.
2. Make sure the following **runtime dependencies** are present (all required):

   | Dependency | Minimum | Notes |
   |---|---|---|
   | UniMixins | 0.1.7 | Mixin 0.8.7 runtime |
   | GTNHLib | 0.6.6 | GTNH common library |
   | LWJGL3ify | 1.5.7 (+ forgePatches) | LWJGL3 compat layer for Java 17+ |

3. **Remove the original** `replaymod-1.7.10-2.5.2.jar`: both use the same modid (`replaymod`), so
   having both loaded causes a duplicate-mod conflict.
4. Launch the game; the "回放中心" (Replay Center) entry appears on the main menu. Use ReplayMod's
   keybind (default) to start/stop recording.

## Video export needs ffmpeg

ReplayMod's video export depends on **ffmpeg**. On Windows it looks for it in this order:

1. `<GAMEDIR>\ffmpeg\bin\ffmpeg.exe` (**recommended**)
2. otherwise, recursively search the **whole game directory** for any `ffmpeg.exe`
3. if neither is found → export reports "要渲染视频需要安装 ffmpeg" (installing ffmpeg is required)

**How to install (either one)**:

- **Recommended**: put the downloaded Windows `ffmpeg.exe` at
  `<GAMEDIR>\ffmpeg\bin\ffmpeg.exe`
  (`<GAMEDIR>` is the instance's `.minecraft` / version directory).
- Or: put `ffmpeg.exe` anywhere under the game directory.

**Download**: <https://ffmpeg.org/download.html> or <https://www.gyan.dev/ffmpeg/builds/>
(needs a build with `libx264`; essentials or full both work).
This patch was tested with **ffmpeg 9.1 full_build**.

## Hardware export (experimental)

1. In Render Settings, select the default rendering method and the standard MP4 preset (normal quality). For your first test, try 1920×1080 with anti-aliasing off.
2. Open the command-line settings, click **Hardware export (experimental) - off**, then select **Enable** in the confirmation dialog.
3. Wait for the button to show the result. Click again during detection to cancel. Turning acceleration off restores the original arguments.

FFmpeg tries **NVIDIA NVENC → AMD AMF → Intel QSV** in order. It uses the first encoder that passes a short encoding test. If none pass, ReplayMod keeps the original arguments. CUDA scaling is used only when 2× anti-aliasing is already selected, NVENC is active and the CUDA test passes.

Automatic setup requires the default FFmpeg command and unmodified preset, no depth map, and anti-aliasing set to off or 2×. Both output dimensions must be positive even numbers no greater than 4096. Custom commands and arguments are preserved. If you enabled NVIDIA acceleration in an earlier build, turn it off and back on to check other vendors’ encoders.

AMD and Intel support has not yet been tested on those GPUs. If you encounter problems, save `export.log` before retrying and include your GPU, driver, FFmpeg version and render settings in a GitHub issue.

### Manual export settings (optional)

Turn off automatic acceleration before changing the arguments manually.

On any GPU, hold **Ctrl** while clicking Render or Add to Queue in Render Settings to refresh the progress screen less often. You can also uncheck **Show Preview** during export. Both keep the selected output frame rate.

**NVIDIA NVENC** can reduce CPU load if your GPU and driver support H.264 NVENC and your FFmpeg build includes `h264_nvenc`. Shaders and reading frames back from the GPU can still limit export speed.

1. Choose the default renderer and **MP4 - Default Quality**. Use even dimensions and a new filename for a short test.
2. Save both original fields under **Command Line Settings**. Leave **Command** as it is and replace **Command Line Arguments** with the entire line below. Keep the `%…%` placeholders and quotes. Check the arguments again after switching presets.

```text
-y -f rawvideo -pix_fmt bgra -s %WIDTH%x%HEIGHT% -r %FPS% -i - %FILTERS%-an -c:v h264_nvenc -preset p4 -rc vbr -cq 23 -b:v 0 -pix_fmt yuv420p "%FILENAME%"
```

**CUDA scaling for existing 2× anti-aliasing jobs only.** If FFmpeg includes `hwupload_cuda` and `scale_cuda`, use the next line instead to halve each dimension on the GPU before NVENC encoding. This replaces ReplayMod’s scaling. Use the first line at all other anti-aliasing settings to keep the correct output size. Enabling 2× just for speed adds work because the game renders four times as many pixels.

```text
-y -f rawvideo -pix_fmt bgra -s %WIDTH%x%HEIGHT% -r %FPS% -i - -vf format=nv12,hwupload_cuda,scale_cuda=iw/2:ih/2 -an -c:v h264_nvenc -preset p4 -rc vbr -cq 23 -b:v 0 "%FILENAME%"
```

**Check and restore.** Look for `h264_nvenc` under `Stream mapping` in the game directory’s `export.log`. Compare resolution, quality and elapsed time. If it fails or does not help, click `X` beside the arguments to reset the preset or restore both saved fields. `X` also clears any custom FFmpeg path. Tested AMD settings are welcome via a community PR.

## Shader compatibility warning (lighting mode)

ReplayMod's lighting mode (FullBrightness) only sets the vanilla `gammaSetting` (1000 in Gamma mode) or applies a night-vision effect, which affects the vanilla lightmap texture. With shaders enabled, lighting is computed by the shader pack itself, so whether the mode works depends on the pack:

- **Verified working**: Complementary Unbound r5.10 (explicitly treats `screenBrightness > 1.0` as fullbright).
- **Verified incompatible**: BSL v10.1.8 and Steadfast 0.9.0 — they compute brightness from raw lightmap coordinates and do not read/honor `screenBrightness > 1`, so dark areas stay dark when lighting mode is on during a replay (even darker with real-darkness mods such as Darkerer). Other shader packs without fullbright support may have the same issue.
- This is a compatibility limitation between the shader pack and ReplayMod's lighting mode, **not a ReplayMod or patch defect**. Disable shaders or switch to a compatible pack to restore lighting mode. Shader-enabled video exports are affected the same way (the export records what is rendered).
- Whether to detect and warn about (or temporarily disable) incompatible packs while lighting mode is on is left for later review.
- **Player-shaped shadow of the free camera under shaders (fixed in 1.8, A3-M)** — unrelated to the lighting-mode issue above. Since 1.8 the synthetic replay `CameraEntity` is skipped at the `RenderManager` entity-dispatch entry, so it no longer enters the shader's shadow map; recorded players, spectated players and other entities keep their shadows. Verified on GTNH 2.9.2 (Angelica 2.2.46) with SteadFast 0.9.0 and Complementary Unbound r5.10 without disabling player shadows; BSL was only loaded and not visually verified, and other shader packs or versions were not tested one by one.

## Known limitations (accepted for Release 2.0)

- **JourneyMap's replay-time NPE flood is fixed in 1.2** — previously every dimension change logged a
  full `Couldn't get service name: java.lang.NullPointerException ... getRealmsServerName()` stack
  trace; that no longer happens (JourneyMap is given a stable world name while a replay is open;
  outside a replay nothing changes).
- **A respawn to a dimension the client has not registered is now skipped (crash fixed in 1.1)** — e.g.
  PersonalSpace's personal dimension (dimension 180). Older builds threw
  `IllegalArgumentException: Could not get provider type ...`; the replay now **keeps its current world**
  and writes one log line, `[replaycompat] skipped respawn to unregistered dimension N`.
  The trade-off: that dimension change is not shown (the replay stays in the previous dimension).
  The test is `DimensionManager.isDimensionRegistered`, with no dimension name hardcoded, so normally
  registered dimensions (Galacticraft and everything else present at replay time) behave exactly as before.
- **Container GUIs are cleared after a jump (new in 1.3)** — when you jump in a replay, the recording
  re-opens the GT machine / NEI / chest screen that was open at that time. Those used to stay on top of
  the timeline until you pressed ESC on each of them. From 1.3 a jump arms a guard that refuses to
  display foreign `GuiContainer` screens (`Minecraft#displayGuiScreen`) and drops jGui wrapper
  leftovers; it ends when the replay time passes the jump target by 5 s, or after 60 s. Chat, the ESC
  menu and ReplayMod's own screens are never touched.
- **Other mods' container screens are no longer shown during a replay (new in 1.6)** — during a replay
  (continuous playback, pause, 8x, jumps and export) GT machine (ModularUI2), chest, backpack, EnderIO
  conduit and other foreign container screens are not shown, so they no longer cover the timeline.
  ReplayMod's own screens, chat and the ESC menu are unaffected, and normal gameplay is unchanged.
  Set `suppressModularUiGuis` (MUI packets) and `suppressReplayContainerGuis` (container screens) to
  `false` in `config/replaycompat.cfg` to roll back.
- **Long backward jumps can run out of heap** — a back-jump makes ReplayMod rebuild the world and replay
  from the start of the recording (its `doJump` loop can even push the target to the end; a 75-minute
  replay was fully replayed in 37 s). 5 GB ends in OOM; use 6–16 GB and restart the client before long
  back-jumps.
- **GT machine GUIs (ModularUI2) suppressed in replays are blocked before construction since 1.6**,
  so the `ModularUI: Failed to resize sub tree ...` chat line and log NPE normally no longer appear;
  setting `suppressModularUiGuis` to `false` may bring them back.
- **A recording started after the world finished loading may lack terrain / the player entry** —
  ReplayMod only records chunks/players when they first arrive.
  *Suggestion*: enable ReplayMod's **AUTO_START_RECORDING** so recording starts as soon as you enter.
- **A "disappearing player" during a replay is usually a camera issue** (the camera is in first person
  or attached to a spectated player), not a missing entity; use the free camera.
- More complete known issues: [`docs/KNOWN_ISSUES.md`](docs/KNOWN_ISSUES.md).

- **Older split replays may lack terrain in the second segment (new splits fixed in 1.7; old segments recoverable)** — after splitting a recording into `_0` / `_1` in the replay center, second halves produced by 1.6 and earlier may open with missing chunks around the player (night sky, no ground under your feet).
  Cause: on a split, ReplayMod's ReplayStudio rewrites the world snapshot in **vanilla 1.7.10** packet layouts, while GTNH's ChunkAPI / EndlessIDs extend those chunk packets; the client fails to parse them and drops them.
  **Since 1.7**: new splits and stop-then-restart recordings keep GTNH terrain packets (S21/S22/S23/S26) verbatim in the cut snapshot, so the later segment opens with its terrain instead of a vanilla rewrite; file size and memory use increase, and the original in `raw/` should be kept. If a cut crosses dimensions and the starting dimension is unknown, processing is aborted to be safe. The split confirmation dialog (continue / cancel / back up first / don't show again) is unchanged.
  **For segments split before 1.7**: select a standard `_1` or later segment in the editor and click “从 raw 恢复旧分段地形（另存副本）” (Recover terrain for an old segment from raw, saving a copy). The patch finds the uniquely matching original recording in `raw/` and restores the missing terrain packets as a new `-recovered.mcpr` copy without overwriting any existing file; without a matching original it cannot recover anything, and it cannot repair an arbitrary cut in the middle of a recording. When a recovered copy is replayed, any mod container OpenGui at the start is stopped by the FML OpenGui guard described above.
- **The second segment may stack container screens that were open at the split point (new, 2026-12-06; covered by GUI suppression in 1.6)** — the snapshot replays the ModularUI2 screen state from before the split at t=0 (about 18k packets); since 1.6 container screens and MUI2 OpenGui packets are suppressed during replay, so the stacking no longer appears. Since 1.7, FML OpenGui packets (e.g. barrel screens) are also cancelled before container construction while a replay is active, so an old copy missing block-entity data can no longer fail with a NullPointerException that FML treats as fatal and ends the replay connection; this guard is independent of the `suppressModularUiGuis` / `suppressReplayContainerGuis` switches. The recording itself is unaffected.
- **Field-verification scope and boundaries of 1.7** — the new features were verified in-game on alpha test builds (0.1–0.4); release1.7 shares the same functional code (differences are limited to wording, log messages, comments and the removal of experimental classes). The snapshot paths for pause/resume and pure cuts, the cross-dimension abort path, plain saves without a marker, long recordings and anomaly-save prompts, and heap use on very long backward jumps were not separately re-verified for 1.7. About 20 harmless `Failed to get world for dimension ID: 0` lines may still appear at the start of a replay.
- **Replay hotkeys (fixed in 1.6)** — in GTNH, Controlling cancels `KeyBinding.onTick`, so ReplayMod's `KeyBindingEventCallback` never fires and single-press hotkeys (numpad and non-conflicting bindings) stop working. 1.6 adds a per-tick fallback plus focus protection; conflict-marked (red) bindings are left untouched. `enableReplayKeyEventFallback=false` disables the fallback.
- **Opening a Tinkers' Construct Crafting Station screen during a replay crashes the client (fixed in 1.4; 1.5 fixes the chest-less regression)** — replay lacks the container bookkeeping, and `CraftingStationGui.drawChest` dereferences a null `ChestLayout` without a guard; it is an upstream TConstruct defect. **Since 1.4 the patch adds a defensive guard at the client render entry**, but 1.4's guard also cancelled the background for a chest-less station (where a null layout is legal), making the GUI transparent. **Since 1.5 the guard checks for an adjacent chest first: chest-less passes through unchanged, and only a chest-attached screen with a missing layout is rebuilt or has its background skipped**; chest-attached screens behave as in 1.4. *Suggestion*: use 1.5 or newer.

## Building (optional, to reproduce the jar from source)

See [`docs/BUILDING.md`](docs/BUILDING.md). Requires:

- **JDK 8** (compile the patch layer), **JDK 25 + Gradle 9.4.1** (use RFG to produce the decompiled base
  `recompiled_minecraft-1.7.10.jar`)
- Compile dependencies (**not distributed with this repository**): the official
  `replaymod-1.7.10-2.5.2.jar`, the Forge 1.7.10 dev jar, launchwrapper, netty, gson, guava, asm, AE2, etc.
- Two steps: `tools/build.ps1` compiles the patch layer → `tools/apply.ps1` injects it into the official jar.

## License & credits

- This patch layer is released under **MIT** (see [`LICENSE`](LICENSE)).
- Based on **ReplayMod** (MIT, by **CrushedPixel** and **johni0702**); the patched jar keeps its
  original `LICENSE.txt`.
- Third-party notices: [`NOTICE.md`](NOTICE.md); exact upstream relationship (including the target jar's
  SHA-256): [`UPSTREAM.md`](UPSTREAM.md).
- Approach credit: the patch-layer approach was inspired by the
  [`replaymod-gtnh-compat`](https://github.com/Luoxueruoling/replaymod-gtnh-compat) project; thanks for
  paving the way.
