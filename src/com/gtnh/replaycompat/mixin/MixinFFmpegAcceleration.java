package com.gtnh.replaycompat.mixin;

import com.gtnh.replaycompat.util.HardwareExport;

import com.replaymod.render.RenderSettings;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 2026-12-21, section 105: "Starting ... ffmpeg.exe with args: ... -c:v libx264".
 * Target the optional writer by name. Resolve the verified preset at job start, before
 * ReplayMod expands its own placeholders. Never change the saved settings or retry a partial file.
 */
@Mixin(targets = "com.replaymod.render.FFmpegWriter", remap = false)
public abstract class MixinFFmpegAcceleration {
    @Redirect(method = "<init>", at = @At(value = "INVOKE",
            target = "Lcom/replaymod/render/RenderSettings;getExportArguments()Ljava/lang/String;"),
            require = 0, remap = false)
    private String replaycompat$acceleratedArguments(RenderSettings settings) {
        try {
            return HardwareExport.forJob(settings);
        } catch (Throwable error) {
            System.out.println("[replaycompat] alpha: retaining original export arguments " + error);
            return settings.getExportArguments();
        }
    }
}
