<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/images/Ocean.png">
    <source media="(prefers-color-scheme: light)" srcset="docs/images/Frost.png">
    <img src="docs/images/Frost.png" alt="ReplayMod for GT New Horizons" width="160" height="160">
  </picture>
</p>

# ReplayMod 1.7.10 · GTNH Compatibility Patch

**English** | [简体中文](README.zh-CN.md) | [繁體中文](README.zh-TW.md) | [日本語](README.ja.md) | [한국어](README.ko.md)

> ⚠️ **Please read this disclaimer first.** This patch layer was developed **mainly through collaboration between AI coding agents**: DeepSeek V4.1 Pro / Flash built releases 1.0–1.5, and since 2026-12-14, GPT-6.3-Astra has led implementation with DeepSeek assisting with investigation and review. Codex now handles ongoing maintenance. The maintainer is not a professional programmer and does not fully understand the code. **Unknown bugs, compatibility problems or data risks may remain.** Use this patch at your own risk. Feedback is welcome, but prompt fixes cannot be guaranteed. If you have the relevant expertise, pull requests are welcome.

## Project purpose

Make **ReplayMod 1.7.10 (2.5.2)** work on **GT New Horizons (GTNH) 2.9.0–2.9.2 (Java 17–26 / lwjgl3ify)** for recording, replay and video export. This compatibility patch is built for ReplayMod (MIT, original authors **CrushedPixel** and **johni0702**).

**GTNH 2.9.3:** Recording, splitting and playback across the Overworld and a personal dimension have been tested. A compatible copy of a 2.9.2 recording also exported successfully at 1080p60 (171 frames, `libx264`).

## Install

1. Download `Replaymod-2.5.2-GTNH-release2.1.jar` and place it in the GTNH instance’s `mods/` folder.
2. Make sure the following **runtime dependencies** are installed (all are required):

   | Dependency | Minimum version | Purpose |
   |---|---|---|
   | UniMixins | 0.1.7 | Mixin 0.8.7 runtime |
   | GTNHLib | 0.6.6 | Shared GTNH library |
   | LWJGL3ify | 1.5.7 (+ forgePatches) | LWJGL3 compatibility layer for Java 17+ |

3. **Remove the original** `replaymod-1.7.10-2.5.2.jar`. Both files use the same mod ID (`replaymod`), so loading both causes a duplicate-mod conflict.
4. Launch the game. A **Replay Center** entry appears on the main menu. Use ReplayMod’s keybinds to start and stop recording.

## Moving your replays when upgrading GTNH

Finish saving recordings and exporting videos, then close Minecraft and back up the old instance. If the upgrade creates a new instance, install one compatible ReplayMod JAR as described above. Copy the following items from the old game directory to the same locations in the new one. Keep both copies if names conflict.

- **Recordings:** Copy the entire `replay_recordings/` folder, including `raw/`, all `.mcpr` files and any pre-split backups. Saved camera paths and markers are stored in the replay. Keep file names and subfolders intact so split recordings can be matched to their originals for recovery.
- **Finished work:** Keep `replay_videos/` and any screenshots you want from `screenshots/`. If you changed `recordingPath` or `renderPath` in `config/replaymod.cfg`, use the actual folders and check the paths in the new instance.
- **Optional settings:** To keep your preferences, copy `config/replaymod.cfg`, `config/replaycompat.cfg` (hardware export and split warnings), `config/replaymod-rendersettings.json` and `config/replaymod-screenshotsettings.json` if present. Recheck keybinds in Controls instead of replacing the entire `options.txt`.
- **FFmpeg:** If installed inside the instance, copy `ffmpeg/` or reinstall it. Check any custom executable and output paths before exporting. You can skip `.replay_cache/` and `export.log`.

**GTNH 2.9.2 → 2.9.3:** Open one old recording in **Replay Center** and choose **Create and edit a copy**. Reopen the file ending in `-GT New Horizons 2.9.3-compat.mcpr` to continue editing. Earlier `-GTNH293-…` copies still work. Check playback and saved camera paths before manually deleting the original. ReplayMod never deletes it during migration.

If a registered block is missing or a machine variant cannot be verified, loading may be blocked. Use the original instance in that case. Other version pairs have not been verified.

## Video export needs FFmpeg

ReplayMod depends on **FFmpeg** to export videos. On Windows, it searches in this order:

1. `<GAMEDIR>\ffmpeg\bin\ffmpeg.exe` (**recommended**).
2. Otherwise, it recursively searches the **entire game directory** for any `ffmpeg.exe`.
3. If neither search finds FFmpeg, exporting reports that FFmpeg needs to be installed.

**Installation (choose one):**

- **Recommended:** Place the downloaded Windows `ffmpeg.exe` at `<GAMEDIR>\ffmpeg\bin\ffmpeg.exe`. `<GAMEDIR>` is the instance’s `.minecraft` or version directory.
- Alternatively, place `ffmpeg.exe` anywhere under the game directory.

**Downloads:** <https://ffmpeg.org/download.html> or <https://www.gyan.dev/ffmpeg/builds/>. Choose a build that includes `libx264`; both the essentials and full builds work. This patch has been tested with **FFmpeg 9.1 full_build**.

## Hardware export (experimental)

Hardware export is off by default. These steps apply to the default renderer, the standard MP4 preset and the automatic setup.

1. In **Render Settings**, choose the default renderer and **MP4 - Default Quality**. For your first test, try 1920×1080 with anti-aliasing off.
2. Open **Command Line Settings** and click **Hardware export (experimental) - off**. Read the confirmation dialog and select **Enable**.
3. Wait for the button to show the result. Click it again during detection to cancel. Turning acceleration off restores the original arguments.

FFmpeg runs a short test and uses the first working encoder. Windows tries **NVENC → AMF → QSV**; Linux tries **NVENC**, then **VA-API → QSV** per render device. macOS tries **VideoToolbox**. On Linux and macOS, make sure the launcher can find `ffmpeg` on its `PATH`. If no test succeeds, the original arguments are kept. CUDA scaling requires NVENC, 2× anti-aliasing and a successful scaling test.

Automatic setup requires the default FFmpeg command and an unmodified preset, no depth map, and anti-aliasing set to off or 2×. Both output dimensions must be positive even numbers no greater than 4096. Custom commands and arguments are left unchanged. If you enabled NVIDIA acceleration in an earlier build, turn it off and back on to check other vendors’ encoders.

AMD and Intel GPUs, macOS and Linux still need testing on real hardware. If you encounter problems, save `export.log` before retrying and include your GPU, driver, FFmpeg version and render settings in a GitHub issue.

### Manual export settings (optional)

Turn off automatic acceleration before changing the arguments manually.

On any GPU, hold **Ctrl** while clicking Render or Add to Queue in **Render Settings** to refresh the progress screen less often. You can also uncheck **Show Preview** during export. Both options keep the selected output frame rate.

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

**Check and restore:** Look for `h264_nvenc` under `Stream mapping` in the game directory’s `export.log`. Compare the resolution, quality and elapsed time. If the export fails or does not improve, click `X` beside the arguments to reset the preset or restore both saved fields. `X` also clears any custom FFmpeg path. If you have tested AMD settings, please share them in a pull request.

## How to ask a question

Please upload your log through [mclo.gs](https://mclo.gs/) and include your GTNH version and any additional mods you have installed. Logs shared another way may not contain enough information to diagnose the problem.

Issues that include only a crash screenshot, with no log or list of additional mods, will most likely be closed as **Not planned**.

To keep communication clear, please submit issues in **Chinese or English**.

## Update history

**v1.0** — Initial release inspired by the work on [replaymod-gtnh-compat](https://github.com/Luoxueruoling/replaymod-gtnh-compat). It enables ReplayMod to run in the GTNH environment, with no other compatibility features.

**v1.1** — Fixed replay crashes when moving between modded dimensions.

**v1.2** — Fixed JourneyMap flooding the log with NullPointerExceptions (NPEs).

**v1.3** — Fixed machine GUIs repeatedly opening and stacking up during replay jumps.

**Known issues:** GTNH is a large modpack that already uses a lot of memory. Long backward jumps can trigger an OutOfMemoryError (OOM), so avoid them on low-memory setups. Suppressed screens may still produce ModularUI2 log noise. This can be ignored and does not affect gameplay.

**v1.4** — Fixed a game crash when opening the Tinkers’ Construct Crafting Station interface.

**v1.5** — Fixed transparent Crafting Station interfaces caused by the v1.4 fix.

**v1.6 — Important update.** Fixed an issue where newer GT toolkits could cause the entire replay to hang. The v1.3 approach now blocks machine GUIs from opening or closing during a replay, preventing them from interfering with replay editing. You can reconfigure GUI suppression in the config file.

**v1.7 — Important update: major bug fix.** Fixed an issue where terrain chunk packets were lost when splitting recordings or videos. Differences between vanilla and modified GTNH terrain could prevent a recording from loading or leave a replay with no terrain. **New: terrain repair.** Using the replay before the split as a reference, this feature restores missing terrain in replays created before v1.7, preventing missing chunk packets from leaving a replay as an empty void.

**Possible issue:** Splitting at a dimension transition may crash the game. It is difficult to reproduce and has not been confirmed.

**v1.8** — Fixed player-shaped shadows that could appear with shaders enabled when Angelica rendered the replay camera entity.

**Known issue:** GTNH uses Angelica and realistic-darkness mods. Shader packs other than the Complementary series may leave dark areas hard to see. Try removing Darkerer first when troubleshooting.

**v2.0 — Important update.** Added experimental hardware acceleration for exports. It can detect NVIDIA (recommended), AMD and Intel graphics cards and configure the arguments automatically. AMD and Intel have not yet been tested on matching hardware. Also fixed FindIt turning the replay camera while you search for items with T.

**v2.1 — Replay migration.** Edit and export compatible copies of GTNH 2.9.2 recordings in 2.9.3. Fixed missing terrain caused by an obsolete WAILAPlugins setting. Added experimental hardware export paths for macOS and Linux.

## Future plans

- Fix the Twilight Forest protection boundary interfering with the camera view. This is difficult to address.
- Refactor the ReplayMod interface using Qz-UILib for a more modern editing experience. There are no plans to do this in the foreseeable future.

## Acknowledgements

- **CrushedPixel** and **johni0702**, original authors of ReplayMod.
- Luoxueruoling, who developed the compatibility patch layer concept, and the [replaymod-gtnh-compat](https://github.com/Luoxueruoling/replaymod-gtnh-compat) project.
- AI-assisted tools: DeepSeek V4.1-Flash-1214, ChatGPT 6.3-Astra, Codex, and DSH.
