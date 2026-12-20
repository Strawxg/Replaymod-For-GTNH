# Known issues and limitations

**Read this before installing.** This compatibility layer makes ReplayMod usable on GTNH, but it is
an adaptation of a mod whose 1.7.10 branch was abandoned upstream in 2021 — several things are still
broken, and a few things that *look* broken are actually by design (of ReplayMod, of GTNH, or of
1.7.10 itself). This page is the honest list.

Updated for **release1.8** (free-camera shadow filtering under shaders; terrain snapshots, legacy segment recovery and FML OpenGui protection from release1.7).

---

## 1. Not verified in the field

| Thing | Status |
|---|---|
| **Disconnect during the network handshake** (multiplayer) | A guard exists (`MixinOpenGuiHandlerConnectingGuard`) that drops a "open this GUI" packet arriving before the client world exists. The underlying cause is a **third-party mod's null-check bug**, not ReplayMod and not this patch. ⚠️ The guard has **never actually been observed firing** — the timing window is narrow. It is defensive, not proven. |
| Other 1.7.10 packs | Developed and tested against **GT New Horizons 2.9.0 / 2.9.1 / 2.9.2** only (lwjgl3ify + Angelica + a ~340 mod pack). Other packs may need adjustments. |
| Video export edge cases | Export was fixed for the common path; unusual resolutions/encoders are untested. |

## 2. Known broken or imperfect

### Replay content

* **A recording started after the world finished loading contains no terrain.** ReplayMod records
  chunks when they arrive; the initial burst is sent once, at join. A late-started recording therefore
  replays as sky only. **Workaround: enable ReplayMod's `AUTO_START_RECORDING`.**
  Making late recordings complete again is an open design question (server-side resend vs. client-side
  backfill) and is **not implemented**.
* **A recording started after join has no entry for the recording player**, so you may not see your own
  character in that replay until you change dimension inside it. This is a second, independent
  consequence of the same "recorded only what it saw when it saw it" behaviour.
* **"The player disappears"** is usually *not* a missing entity: the camera is simply co-located with
  the player (first person) or attached to another player you are spectating. Use the free camera.
* **Jumping backwards in the timeline "flies"** for a moment, and the player can briefly vanish — this
  is upstream's replay mechanism plus a camera reset, not a regression.

### Camera & input

* **The camera speed cannot be kept across dimension changes while using the *spectator* camera
  controller** — that controller stores no speed at all (its `increaseSpeed`/`decreaseSpeed` are empty
  methods upstream). It works for the default (vanilla) camera and the classic one.
* **With the mouse unlocked, WASD does not drive the replay camera.** Upstream design — press Ctrl to
  grab the mouse back.
* **The wheel sensitivity scale differs per camera type.** The default camera uses a ±1000 "gear"
  scale, so the default 10 steps per notch is coarse; `/replaycompat wheel 1` makes it fine-grained.
* **ReplayMod single-press hotkeys (numpad and non-conflicting bindings) are fixed in 1.6.** In GTNH,
  Controlling cancels `KeyBinding.onTick` at HEAD, so ReplayMod's RETURN-injected
  `KeyBindingEventCallback` never fires and `KeyBindingRegistry`'s `wasPressed()` loop never runs.
  1.6 adds a per-tick pure-reflection fallback (`ReplayKeyEventPoller`) plus focus protection for the
  locked-mouse bridge (`ReplayKeyBridge`); conflict-marked (red) bindings are left untouched.
  `enableReplayKeyEventFallback=false` in `config/replaycompat.cfg` disables the fallback.

### Interface & rendering

* **Other mods' container screens are no longer shown during a replay (new in 1.6).** During a replay
  (continuous playback, pause, 8x, jumps and export) GT machine (ModularUI2), chest, backpack, EnderIO
  conduit and other foreign `GuiContainer` screens are suppressed: ModularUI2 `OpenGui`/`ReopenGui`
  packets are cancelled at HEAD (since 1.10) and `Minecraft#displayGuiScreen` refuses foreign container
  screens during continuous playback and jumps (since 1.6), so the timeline is no longer covered.
  ReplayMod's own screens, chat and the ESC menu are unaffected, and normal gameplay is unchanged.
  Set `suppressModularUiGuis` and/or `suppressReplayContainerGuis` to `false` in
  `config/replaycompat.cfg` to roll back (default `true`). HUD overlays (Galaxy Map, NEI overlay, GC HUD
  warnings) are not containers and are still drawn on top.
* **A refused GT machine GUI (ModularUI2) is blocked before construction since 1.6** (so the
  `ModularUI: Failed to resize sub tree ...` chat line and log NPE normally no longer appear; setting
  `suppressModularUiGuis` to `false` may bring them back).
* **Clicking far along the big timeline reloads the replay** (you see `Client disconnected from
  server`). Verified to be upstream's replay mechanism, not an input bug — jumping is a reload by design.
* **Export does not support depth output**, and is somewhat slower than stock ReplayMod.
* **The vanilla health bar is still drawn in replays** — GTNH never sends `HEALTH` events.
* **JourneyMap's minimap and InGameInfoXML panels keep drawing** during replays; those mods draw them
  themselves. The old *NPE flood* (`Couldn't get service name` — one stack trace per dimension change)
  is **fixed in 1.2**: JourneyMap is handed a stable world name while a replay is open.
* Close to a character in a replay, the near field can look **dark** until the camera moves away
  (upstream renderer behaviour).
* **Shader packs and ReplayMod's lighting mode (FullBrightness).** Lighting mode only sets the
  vanilla gamma (`GameSettings.gammaSetting` = 1000), which affects the vanilla lightmap texture
  produced by `EntityRenderer.updateLightmap`. With shaders enabled, lighting is computed by the
  shader pack from raw lightmap coordinates, so support depends on the pack: **Complementary
  Unbound r5.10 works** (it explicitly treats `screenBrightness > 1` as fullbright), while
  **BSL v10.1.8 and Steadfast 0.9.0 do not honor it**, leaving dark areas dark during replay
  playback (worse with real-darkness mods such as Darkerer, which removes the vanilla light floor).
  Other shader packs without fullbright support may behave the same. This is a shader-pack
  compatibility limitation, **not a ReplayMod or patch defect**; disable shaders or switch to a
  compatible pack. Shader-enabled video export shows the same result. A workaround (warning or
  temporarily disabling incompatible packs while lighting mode is on) is deferred for later review.

* **Player-shaped shadow of the free camera under shaders (fixed in 1.8, A3-M).** In GTNH 2.9.2
  (Angelica 2.2.46 / Iris) with a shader pack enabled, the replay free camera used to cast a
  player-outline shadow onto the ground or nearby objects; it followed the camera and was
  reproducible at 1.0x and 8.0x. During a replay `Minecraft.thePlayer` is ReplayMod's synthetic
  `CameraEntity` (upstream sets `shouldRenderInPass(int)=false` so it should not be drawn as an
  entity), but Angelica/Iris's shadow pass (`ShadowRenderer.renderEntities` /
  `renderPlayerEntity`) does not check that flag and only skips by `isSpectator()`. ReplayMod also
  uses the ADVENTURE GameType, so the camera entity was drawn into the shadow map as a normal
  player model (both SteadFast 0.9.0 entity-shadow configurations trigger this). Since 1.8,
  `MixinReplayCameraNoRender` hooks the `RenderManager` entity-dispatch entry
  (`func_147937_a` / `renderEntitySimple`, parameters `Entity` and `partialTicks`) and returns
  `false` early only for `CameraEntity`. Recorded players, spectated players and other entities
  keep their rendering and shadows; shader settings, GameType, camera control and recordings are
  untouched. The first skip logs one line, `[replaycompat] A3-M skipped CameraEntity before
  RenderManager dispatch; caller=…` (INFO, once per session). Verified in GTNH 2.9.2 with
  SteadFast 0.9.0 (`MINISHITA_MEDIUM`) and Complementary Unbound r5.10; BSL v10.1.8 was loaded but
  not visually verified, and other shader packs or game versions were not tested one by one. This
  fix is separate from the lighting-mode compatibility issue above. Shipped in `release1.8`
  (69 classes = 37 mixin + 19 util + 13 coremod/asm).

### Replay splitting (2026-12-17)

* **New splits and stop/restart recordings** preserve GTNH terrain packets (S21/S22/S23/S26)
  instead of rewriting them in vanilla format. This can increase file size and memory use.
  A dimension change inside a cut may abort processing if the starting dimension is unknown.
  Keep the original in `raw/`. The split dialog still offers a backup and a don't-show-again option.
* **Older segments with missing terrain:** open a standard `_1` or later segment in the editor
  and use the terrain recovery button. A uniquely matching original in `raw/` is required.
  Recovery writes a separate `-recovered.mcpr` without overwriting files. It cannot reconstruct
  missing raw data or repair an arbitrary cut in the middle of a recording.
* **The second half may stack the container screens that were open at the split point (covered by the
  1.6 GUI suppression).** The snapshot replays the ModularUI2 screen state from before the cut at t=0
  (about 18.6k packets in one recording), without the vanilla open-window/slot bookkeeping (this pack
  sends no `S2D`/`S2E` packets at all). Since 1.6 container screens and ModularUI2 OpenGui packets are
  suppressed during replay. In 1.7, FML OpenGui is also blocked before constructing containers
  during an active replay, independently of GUI display settings. This prevents a missing block
  entity from terminating playback during snapshot loading.
* **Opening a Tinkers' Construct Crafting Station screen during a replay crashes the client.**
  `CraftingStationGui.drawChest` dereferences a null `ChestLayout` (`CraftingStationGui.java:546`)
  because the replay lacks the container bookkeeping:
  `NullPointerException: Cannot read field "lShaped" because "x0" is null`. The stack contains no
  `com.gtnh.replaycompat` or ReplayMod frames, and it also happens without this patch — an upstream
  TConstruct defect. Since 1.4 the patch adds a defensive guard at the render entry, and since 1.5 it first checks
  for an adjacent chest: a chest-less station (null layout is legal there) is left to TConstruct's
  own logic, and only a chest-attached screen with a missing layout is rebuilt or has its background
  skipped. Opening that screen no longer crashes. Workaround: don't open that screen while a replay is playing; restart
  the client after the crash, the recording is not damaged.

## 3. Explicitly out of scope

* **Server-side recording.** There is a separate, unfinished server recorder project. It is **not
  deployed** and its core gap (some entity packets are missed) is unsolved.
* **Making old, already-recorded replays complete.** If the chunks are not in the file, nothing can
  bring them back.
* Client-side terrain backfill for late-started recordings (see §2).

## 4. Things that are *not* bugs (please don't report them)

`F` = first-person hand hidden in replays · health bar visible · backwards jump "flies" ·
timeline click reloads · minimap/overlay mods still draw · wheel stops responding at the ends of its
range (upstream silently ignores out-of-range values).

---

## 5. Jump cleanup (beta1.4), extended to continuous playback (1.6) — what it does and what it cannot fix

**What it does**: after a replay jump, container GUIs (`GuiContainer` subclasses: GT machines, NEI
recipe screens, chests/barrels) that the replay re-opens at the jump target are **refused**, and jGui
wrappers left over from screens that are no longer current are dropped. The guard ends when the
**replay time** passes the jump target by 5 s, or after 60 s. Chat, the ESC menu and ReplayMod's own
screens are never touched. Since 1.6 the same refusal also applies to foreign `GuiContainer` screens
outside jumps during continuous playback, and the guard resolves the replay handler before the first
jump as well.

Known limits (all verified, none of them a regression):

1. **Long backward jumps can run out of heap.** A backward jump makes ReplayMod rebuild the world and
   replay every packet from the start of the recording; the guard loop in `ReplayHandler#doJump`
   (`targetTime += 500` while the terrain screen is up) can end up replaying the *whole* recording
   (measured: 4142 iterations, 37 s, on a 75-minute replay). With `-Xmx5120m` this ended in
   `java.lang.OutOfMemoryError` inside `S26PacketMapChunkBulk` — ReplayMod's own path, not this patch.
   Use 6–8 GB and restart the client before long back-jumps.
2. **ModularUI2 noise.** Blocking a GT machine GUI (`com.cleanroommc.modularui.screen.GuiContainerWrapper`)
   leaves that screen half-initialised; during the world-null window of a jump it can print
   `ModularUI: Failed to resize sub tree of widget ...` in chat and
   `NullPointerException: Cannot invoke "net.minecraft.world.World.func_72863_F()"` in the log.
   Cosmetic only — the game keeps running. Since 1.6 ModularUI2 OpenGui packets are cancelled before
   construction, so this normally no longer occurs.
3. **Continuous playback now suppresses foreign container GUIs too (1.6)**: a container GUI the player
   opens during replay playback is refused; pressing play is no longer required to end a jump guard for
   loaded replays. A container GUI opened *while* the jump guard is armed is also refused — press play
   to pass +5 s of replay time.

## Reporting an issue
Please include:

1. GTNH version, and your mod count (or `mods/` listing) — this patch is environment-sensitive;
2. **`logs/fml-client-latest.log`** — *not* `latest.log`: the patch's diagnostics go through
   `System.out` and only appear in the FML log;
3. For anything visual, an **F3 screenshot**;
4. For replay problems, the **original `.mcpr`** file (not a re-encoded video);
5. What you did, and roughly when (`hh:mm`).
