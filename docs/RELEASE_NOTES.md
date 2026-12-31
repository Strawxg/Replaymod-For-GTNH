# ReplayMod 2.5.2 for GTNH · Release 2.1

You can now edit and export a compatible copy of a GTNH 2.9.2 recording in GTNH 2.9.3. This release also adds experimental hardware encoding for macOS and Linux.

## Open an older recording

1. Close Minecraft, back up your recordings and replace the old ReplayMod JAR in the new instance’s `mods/` folder. Keep only one ReplayMod JAR. If FFmpeg was installed inside the old instance, copy its `ffmpeg/` folder as well.
2. Copy `replay_recordings/` to the new instance. Open one 2.9.2 recording in **Replay Center** and select **Create and edit a copy**.
3. Continue editing the file ending in `-GT New Horizons 2.9.3-compat.mcpr`. Earlier `-GTNH293-…` copies still open. Existing copies are never overwritten during creation. Check playback and saved camera paths before deleting the original manually.

The migration path is limited to the tested 2.9.2 → 2.9.3 profile. ReplayMod checks registrations before opening and may block loading if blocks are missing or machine variants cannot be verified. For those recordings, use the original instance. Some machines may look different after migration.

Fixed a case where an obsolete WAILAPlugins configuration packet disconnected playback before terrain loaded. The compatible copy uses local tooltip settings. The recorded packet stream and normal multiplayer checks are unchanged.

## Experimental hardware export

Off by default. In **Render Settings**, select the default renderer and **MP4 - Default Quality**, then enable hardware export in **Command Line Settings**. Keep the default command and preset. If probing fails, the original arguments are preserved.

- Windows: NVIDIA NVENC, AMD AMF, then Intel QSV.
- macOS: VideoToolbox.
- Linux: NVENC first, then VA-API and QSV per render device. The launcher must be able to access the device and find FFmpeg.

The migration test build exported a 171-frame clip from a compatible copy at 1920×1080, 60 fps (2.85 s, H.264 via `libx264`). All frames decoded successfully. This was a software encode. AMD and Intel GPUs, macOS and Linux still need testing on real hardware. Please report issues in English or Chinese with your pack version, steps to reproduce and relevant logs. For export issues, save `export.log` before retrying.

**Asset:** `Replaymod-2.5.2-GTNH-release2.1.jar` (10,974,167 bytes)

**SHA-256:** `08840D54C746F3E78935E1E6F492D25C972A6D2B0E8A61448CE51F86AA7507F9`

---

# Release notes — release1.6

**Attach to this release:** `Replaymod-2.5.2-GTNH-release1.6.jar`
(`10911381` bytes · `SHA256 3C342E0B4D3971F3F2641FFFCF05EA695247BE5AB43C3844AA0C0082AE3DDC9F`)

> ⚠️ **Disclaimer**: the patch layer is implemented by AI coding agents — GPT-6.3-Astra (main
> construction since 2026-12-14) and DeepSeek Harness (evidence gathering, review, build, docs). The
> maintainer is not a professional programmer and does not fully understand the code, so **unknown
> defects may exist** — use at your own risk.

## What changed in 1.6

* **Replay GUI suppression.** During a replay, ModularUI2 (GT machine) `OpenGui`/`ReopenGui` packets are
  cancelled before execution (since 1.10), and foreign container screens (`GuiContainer` subclasses:
  chests, backpacks, EnderIO conduits, etc.) are refused at `Minecraft#displayGuiScreen` during
  continuous playback and jumps (since 1.6). The timeline is no longer covered by these screens.
  ReplayMod's own screens, chat and the ESC menu are untouched; normal gameplay is unchanged. Config
  switches in `config/replaycompat.cfg`: `suppressModularUiGuis=true`,
  `suppressReplayContainerGuis=true` (set to `false` to roll back).
* **ReplayMod hotkey fix.** Controlling cancels `KeyBinding.onTick` at HEAD, so ReplayMod's
  `KeyBindingEventCallback` never fires and single-press hotkeys (numpad, H, etc., non-conflicting
  bindings) stop working. 1.6 adds `ReplayKeyEventPoller` (per-tick reflection fallback that consumes
  pending `pressTime` only when focus/overlay checks pass) and focus protection for the locked-mouse
  `ReplayKeyBridge`. Conflict-marked (red) bindings are left untouched. Config switch:
  `enableReplayKeyEventFallback=true`.
* 1.5 split confirmation dialog, 1.4 TConstruct crafting-station guard, 1.3 jump GUI cleanup, 1.2
  JourneyMap fix and 1.1 unregistered-dimension guard are retained.

## Tested with

* **GT New Horizons 2.9.2** (Java 26, Qomicex launcher, 16 GB heap): user-verified on 2026-12-14 —
  all GUI screens no longer render during replay; forward jump, pause, speed change, keyframes and
  1080p60 export match the current edit; hotkeys work normally. Backward jumps are not part of the
  acceptance (ReplayMod's own native OOM path, see KNOWN_ISSUES).
* Release artifact: 64 classes (36 mixin + 15 util + 13 coremod/asm), jar 6166 unique / 6167 raw
  entries, verified 2026-12-14.

## Known limitations (accepted for 1.6)

Full list in [`KNOWN_ISSUES.md`](KNOWN_ISSUES.md). Highlights: long backward jumps can run out of heap
(ReplayMod path); split replays can still lose terrain in the second half; Twilight Forest protection
boxes remain visible; JourneyMap / HUD overlays still draw over the timeline.

# Release notes — release1.3

**Attach to this release:** `Replaymod-2.5.2-GTNH-release1.3.jar`
(`10892548` bytes · `SHA256 CB15985AA4AC553F6586C91BBE40D5998EF18E7FBB1F7E1E6523FFF1996C5158`)

> ⚠️ **Disclaimer**: the patch layer was implemented **mainly by an AI coding agent (DeepSeek Harness / flash)**. The maintainer is not a professional programmer and does not fully understand the code, so **unknown defects may exist** — use at your own risk.

## What changed in 1.3

* **A replay jump no longer leaves machine / NEI GUIs on screen.** In a replay, jumping to a time
  re-opens whatever container was open at that moment (the recording's own `OpenGui` packets). Those
  screens used to stay on top of the timeline and had to be closed one by one with ESC. From 1.3 the
  jump arms a guard that **refuses to display** foreign `GuiContainer` screens
  (`Minecraft#displayGuiScreen`, `MixinMinecraftBlockGuiOnJump`) and drops jGui wrapper leftovers
  (`VanillaGuiScreen.WRAPPERS`, `util/JumpScreenCloser`). The guard ends when the **replay time**
  passes the jump target by 5 s, or after 60 s. Chat, the ESC menu and ReplayMod's own screens are
  never touched, and nothing is suppressed outside a jump — during normal playback recorded GUIs are
  still shown as before.
* The 1.1 skip-unregistered-dimension guard and the 1.2 JourneyMap fix are unchanged.

## What changed in 1.2

* **JourneyMap's replay-time NPE flood is gone.** While a replay was open, JourneyMap asked the game
  for a "Realms server name", got `null` (1.7.10 has no Realms), and then logged a full stack trace
  every time it resolved its map directory — once per dimension change. Measured on GTNH 2.9.1:
  **217 lines in a 77-second replay** (`554` in one 10-minute session). 1.2 hands JourneyMap a stable
  world name while a replay is open (`MixinJourneymapWorldName`, hooked at
  `journeymap.client.data.WorldData#getWorldName`), so the null path is never entered. Outside a
  replay JourneyMap behaves exactly as before; the patch never touches the replay's world data,
  dimension logic, input handling or draw order.
* The 1.1 "skip an unregistered-dimension respawn" guard is unchanged.

## Tested with

* **GT New Horizons 2.9.2** (Java 26, Qomicex launcher): recorded Overworld → personal dimension 180 →
  Twilight Forest → Overworld, replayed at 2×; 30 mixins applied, no crash, `Couldn't get service name`
  went from 217 (2.9.1) to **0**.
* GTNH 2.9.0 / 2.9.1: the same dependency check passes (AE2 `rv3-beta-1104`, Et Futurum `2.6.66`,
  CustomMainMenu `1.14.1`, UniMixins `0.3.1` — the target class bytes are identical on all three).

## Known limitations (accepted for 1.3)

Full list in [`KNOWN_ISSUES.md`](KNOWN_ISSUES.md). Highlights:

* **Long backward jumps can run out of heap.** A backward jump makes ReplayMod rebuild the world and
  replay from the start of the recording; its `doJump` loop can even push the target to the end of the
  recording (measured: 4142 iterations / 37 s on a 75-minute replay). With `-Xmx5120m` that ended in
  `OutOfMemoryError` inside `S26PacketMapChunkBulk` — ReplayMod's own path, not this patch. Use 6–16 GB
  and restart the client before long back-jumps.
* **ModularUI2 noise after a refused GT machine GUI.** Blocking a GT machine screen leaves it
  half-initialised, which can print `ModularUI: Failed to resize sub tree of widget …` in chat and a
  `NullPointerException … "world" is null` in the log. Cosmetic only.
* **While the guard is armed (≤60 s) a container GUI you open yourself is refused too** — press play to
  end the guard.
* **During normal playback** (not right after a jump) recorded GUIs are still drawn over the timeline,
  exactly like 1.2. Jump cleanup only covers the jump itself.
* **A recording started after the world finished loading contains no terrain / no player entry.**
  Enable ReplayMod's "auto start recording".
* A replay that respawns into a dimension the client has never registered still skips that dimension
  change (1.1 behaviour, unchanged).

## Install

1. Put `Replaymod-2.5.2-GTNH-release1.3.jar` into the GTNH instance `mods/`.
2. Make sure these runtime dependencies are present: **UniMixins ≥ 0.1.7**, **GTNHLib ≥ 0.6.6**,
   **LWJGL3ify ≥ 1.5.7**.
3. Remove the original `replaymod-1.7.10-2.5.2.jar` (same modid — this jar replaces it).
4. Restart. The "回放中心" entry appears on the main menu.
5. Video export needs ffmpeg: drop `ffmpeg.exe` at `<GAMEDIR>\ffmpeg\bin\ffmpeg.exe` (or anywhere
   under the game directory). Tested with **ffmpeg 9.1 full_build**.

## Verifying your download

```powershell
Get-FileHash .\Replaymod-2.5.2-GTNH-release1.3.jar -Algorithm SHA256
# expected: CB15985AA4AC553F6586C91BBE40D5998EF18E7FBB1F7E1E6523FFF1996C5158
```

The jar contains **6157** unique entries (6158 raw), 55 classes under `com/gtnh/replaycompat/**`
(32 mixins). Upstream has 6101 unique (6102 raw): both numbers are +56.

---

# Release notes — release1.1 (previous)

**Attach to this release:** `Replaymod-2.5.2-GTNH-release1.1.jar`
(`10882998` bytes · `SHA256 E9AACAB9DF6859151A537CF7419C078314EB7B9419D8DD74F28412429F9EE1DB`)

> ⚠️ **Disclaimer**: the patch layer was implemented **mainly by an AI coding agent (DeepSeek V4.1 Pro / Flash)**. The maintainer is not a professional programmer and does not fully understand the code, so **unknown defects may exist** — use at your own risk.

---

## What this is

**ReplayMod 1.7.10-2.5.2, made usable on GT New Horizons 2.9.0** (Minecraft 1.7.10 on lwjgl3ify /
LWJGL 3 / SDL3 with no GLFW, Angelica, Mixin 0.8.7 via UniMixins, Java 17–26).

Stock ReplayMod either fails to start on this stack or breaks in many ways. This build adds a patch
layer (`com.gtnh.replaycompat`: 29 mixins + 9 helper classes + a coremod/ASM entry point) on top of
the **unmodified upstream jar** — nothing is deleted from it, three of its files are replaced, and
52 entries are added.

## What changed in 1.1

* **Replaying a respawn to a dimension this client has not registered no longer crashes.**
  Vanilla would build a `WorldClient` for the target dimension and throw
  `IllegalArgumentException: Could not get provider type for dimension N` — this is what happened when
  a recording entered **PersonalSpace's personal dimension (dimension 180)**. The respawn is now
  skipped, the replay keeps the world it already has, and one diagnostic line is written to
  `logs/fml-client-latest.log`:

  ```
  [replaycompat] skipped respawn to unregistered dimension 180 (registered: -1,0,1,2,7,...)
  ```

  The judge is `DimensionManager.isDimensionRegistered(dim)` — no dimension id or mod name is
  hardcoded, so any mod's "registered at world load / on demand" dimension is covered (personal
  dimensions, modded planets, outer lands, ...). Dimensions that are registered normally
  (vanilla, Galacticraft, and everything else present at replay time) behave exactly as before.
  **What you lose:** that one dimension change is not shown — the replay stays in the previous
  dimension for the skipped segment.

## Known limitations (accepted for 1.1)

Full list in [`KNOWN_ISSUES.md`](KNOWN_ISSUES.md). Highlights:

* **Other mods' interfaces overlap the replay timeline.** Galaxy Map, GT machine screens and GC
  warnings (e.g. the oxygen warning) are drawn on top of the timeline and speed bar, so you cannot see
  or click the timeline while they are open. This is a draw-order issue: the replay overlay is drawn
  in the HUD layer (`RenderGameOverlayEvent.Text`), while those screens/HUDs draw later. **Not fixed in
  1.1.**
* **A recording started after the world finished loading contains no terrain / no player entry.**
  Enable ReplayMod's "auto start recording".
* A disappearing player during a replay is usually the camera being in first person / on a spectated
  player, not a missing entity.
* With the mouse unlocked, **WASD does not drive the camera** — upstream design (press Ctrl).

## Install

1. Put `Replaymod-2.5.2-GTNH-release1.1.jar` into the GTNH instance `mods/`.
2. Make sure these runtime dependencies are present: **UniMixins ≥ 0.1.7**, **GTNHLib ≥ 0.6.6**,
   **LWJGL3ify ≥ 1.5.7**.
3. Remove the original `replaymod-1.7.10-2.5.2.jar` (same modid — this jar replaces it).
4. Restart. The "回放中心" entry appears on the main menu.
5. Video export needs ffmpeg: drop `ffmpeg.exe` at `<GAMEDIR>\ffmpeg\bin\ffmpeg.exe` (or anywhere
   under the game directory). Tested with **ffmpeg 9.1 full_build**.

## What this build fixes

| Area | Symptom | Fixed by |
|---|---|---|
| Startup | stock transformers made GTNH unusable | transformers re-implemented, made opt-in |
| Main menu | no Replay entry; panel not clickable | 3 mixins |
| Input | mouse lock loops / stuck mouse / dead hotkeys / broken wheel | 6 patches + a key bridge |
| Replay | opened in first person with hand rendered; crashes while loading | 4 mixins |
| Replay | crash on a respawn to an unregistered dimension (e.g. personal dimension 180) | `MixinNetHandlerPlayClientNullWorldGuard` + `NullWorldGuard` |
| Camera | speed resets on dimension change | `ReplayCameraSpeed` |
| Recording | no entry for the recording player | `MixinS0CPacketSpawnPlayerProfileGuard` + `ReplaySpawnProfile` |
| Recording | log flooded with `RejectedExecutionException` | `MixinPacketListenerSaveGuard` |
| Editing | saving / applying markers crashed | 2 mixins |
| Export | video export rendered a blank frame | `MixinPipelinesNoPbo`, `MixinPboFrameCapturerGlReadPixels` |
| Misc | AE2+Waila crash; Et Futurum NPE; multiplayer handshake disconnect | 3 mixins |

## Verifying your download

```powershell
Get-FileHash .\Replaymod-2.5.2-GTNH-release1.1.jar -Algorithm SHA256
# expected: E9AACAB9DF6859151A537CF7419C078314EB7B9419D8DD74F28412429F9EE1DB
```

The jar contains **6153** unique entries (6154 raw); the upstream jar has 6101 unique (6102 raw).
Both numbers are +52 over upstream.

## Building it yourself

See [`BUILDING.md`](BUILDING.md).

## Credits

**The maintainer** (in-game testing and field reports), **AI coding agents** (DeepSeek Harness /
`deepseek-flash` for releases 1.0–1.5, bytecode analysis and review; GPT-6.3-Astra as main
implementer since 2026-12-14), two external testers,
and the toolchain: Java 8 `javac`, Mixin 0.8.7 / UniMixins, ASM 9.x, RetroFuturaGradle, `javap`.
Upstream ReplayMod is **MIT** by CrushedPixel and johni0702.

> The patch-layer approach was inspired by the
> [`replaymod-gtnh-compat`](https://github.com/Luoxueruoling/replaymod-gtnh-compat) project. Thanks for
> paving the way.

## License

MIT — see [`LICENSE`](../LICENSE). The upstream jar is not redistributed in the repository; this
release attaches a jar that contains it, with its original `LICENSE.txt` / `NOTICE.txt` kept inside.
