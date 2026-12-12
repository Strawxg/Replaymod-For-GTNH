# ReplayMod 1.7.10 · GT New Horizons Compatibility Patch

[简体中文](README.md) | **English** | [日本語](README.ja.md) | [한국어](README.ko.md)

> Makes **ReplayMod 1.7.10 (2.5.2)** actually work on **GT New Horizons 2.9.0 – 2.9.2 (Java 17–26 / lwjgl3ify)**:
> recording, replay, and video export.
> Based on ReplayMod (MIT, by **CrushedPixel** / **johni0702**).

**Current version: Release 1.5** · jar: `Replaymod-2.5.2-GTNH-release1.5.jar`

**New in 1.5**: fixed a regression introduced in 1.4 — opening a Tinkers' Construct Crafting Station **without an adjacent chest** in a replay turned the GUI background transparent. The 1.5 guard lets the chest-less case run TConstruct's own logic; only "has chest but layout missing" rebuilds/falls back. Chest-attached screens behave as in 1.4.

> ⚠️ **Disclaimer (please read)**: this patch layer was implemented **mainly by an AI coding agent (DeepSeek V4.1 Pro / Flash)**. The maintainer is not a professional programmer and does not fully understand the code, so **unknown defects, compatibility issues or data risks may exist**. Use at your own risk; feedback is welcome, but fixes are not guaranteed.

---

## What this is

An **injection-style patch layer**: it does not recompile ReplayMod's source. Instead it uses Mixin/ASM
at runtime to patch the official `replaymod-1.7.10-2.5.2.jar`, and adds the runtime dependencies GTNH
needs (UniMixins / GTNHLib / LWJGL3ify).

- **Contains no ReplayMod / Forge / Minecraft source code** (see [`NOTICE.md`](NOTICE.md)).
- The artifact is a **complete replacement** for the official jar (all upstream classes + the patch layer):
  you do **not** need the original ReplayMod jar as well.

## Install

1. Download `Replaymod-2.5.2-GTNH-release1.5.jar` and put it into the GTNH instance's `mods/`.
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

> The default export command is:
> `-y -f rawvideo -pix_fmt bgra -s <W>x<H> -r <FPS> -i - -an -c:v libx264 -b:v <bitrate> -pix_fmt yuv420p "<out.mp4>"`
> It works on ffmpeg 7/8/9.

## Known limitations (accepted for Release 1.5)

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
- **During normal playback (not a jump) other mods' screens still overlap the timeline** — Galaxy Map,
  GT machine GUIs, NEI, the AE2 / GT input-output bus and GC HUD warnings are still drawn on top; that
  is draw order and 1.3 only covers the jump case.
- **Long backward jumps can run out of heap** — a back-jump makes ReplayMod rebuild the world and replay
  from the start of the recording (its `doJump` loop can even push the target to the end; a 75-minute
  replay was fully replayed in 37 s). 5 GB ends in OOM; use 6–16 GB and restart the client before long
  back-jumps.
- **A refused GT machine GUI (ModularUI2) may print one chat line**
  (`ModularUI: Failed to resize sub tree ...`) and a log NPE. Cosmetic only.
- **A recording started after the world finished loading may lack terrain / the player entry** —
  ReplayMod only records chunks/players when they first arrive.
  *Suggestion*: enable ReplayMod's **AUTO_START_RECORDING** so recording starts as soon as you enter.
- **A "disappearing player" during a replay is usually a camera issue** (the camera is in first person
  or attached to a spectated player), not a missing entity; use the free camera.
- More complete known issues: [`docs/KNOWN_ISSUES.md`](docs/KNOWN_ISSUES.md).

- **A split replay's second segment may show no terrain (new, 2026-12-06)** — after splitting a recording into `_0` / `_1` in the replay center, the second half may open with missing chunks around the player (night sky, no ground under your feet).
  Cause: ReplayMod's ReplayStudio rewrites the world snapshot in **vanilla 1.7.10** packet layouts, while GTNH's ChunkAPI / EndlessIDs extend those chunk packets; the client fails to parse them and drops them.
  An experimental offline repair approach exists on the Alpha line (not shipped with this repository): it copies terrain packets (raw bytes, never decoded) from the original recording in `raw\` and inserts them after `S01 JoinGame` in the second segment. It is **not verified in-game yet**. Since 1.5, applying a split in the editor shows a confirmation dialog first (continue / cancel / back up first, with a don't-show-again option).
  *Suggestion*: don't expect terrain at 0 s in the second segment after a split, or avoid splitting until the repairer is verified.
- **The second segment may stack container screens that were open at the split point (new, 2026-12-06)** — the snapshot replays the ModularUI2 screen state from before the split at t=0 (about 18k packets), so those screens pile up without full container data. Press ESC to close them; the recording itself is unaffected.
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
