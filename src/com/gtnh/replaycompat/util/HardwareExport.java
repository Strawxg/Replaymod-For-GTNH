package com.gtnh.replaycompat.util;

import com.replaymod.render.RenderSettings;
import com.replaymod.render.RenderSettings.AntiAliasing;
import com.replaymod.render.RenderSettings.EncodingPreset;
import com.replaymod.render.RenderSettings.RenderMethod;

import java.io.File;
import java.io.IOException;
import java.util.Locale;

/** One policy for the settings preview and the final FFmpeg argument expansion. */
public final class HardwareExport {
    static final String TAG = "[replaycompat] alpha: ";
    static final String KEY = "hardwareExport.enabled";
    static final String LEGACY_KEY = "nvidiaExport.enabled";
    private static volatile HardwareProbe active;

    private HardwareExport() {
    }

    static void activate(HardwareProbe result) {
        active = result;
    }

    static HardwareProbe verified() {
        return active;
    }

    static boolean accepts(RenderSettings settings) {
        int width = settings.getTargetVideoWidth();
        int height = settings.getTargetVideoHeight();
        return settings.getRenderMethod() == RenderMethod.DEFAULT
                && settings.getEncodingPreset() == EncodingPreset.MP4_DEFAULT
                && !settings.isDepthMap() && "".equals(settings.getExportCommand())
                && EncodingPreset.MP4_DEFAULT.getValue().equals(settings.getExportArguments())
                && (settings.getAntiAliasing() == AntiAliasing.NONE || settings.getAntiAliasing() == AntiAliasing.X2)
                && width > 0 && height > 0 && (width % 2 == 0) && (height % 2 == 0)
                && width <= 4096 && height <= 4096;
    }

    public static final class Job {
        public final String command;
        public final String arguments;

        private Job(String command, String arguments) {
            this.command = command;
            this.arguments = arguments;
        }
    }

    public static Job forJob(RenderSettings settings) {
        String original = settings.getExportArguments();
        HardwareProbe check = active;
        if (check == null || !accepts(settings) || settings.getOutputFile() == null
                || !settings.getOutputFile().getName().toLowerCase(Locale.ROOT).endsWith(".mp4")) {
            return new Job(null, original);
        }
        try {
            File executable = HardwareProbe.resolve(settings.getExportCommandOrDefault());
            String result = check.route.template(settings, check.cuda);
            if (!result.equals(original) && check.matches(executable) && check.supports(settings)) {
                System.out.println(TAG + "export using " + check.encoder
                        + (result.contains("scale_cuda") ? " + CUDA scale" : ""));
                return new Job(executable.getAbsolutePath(), result);
            }
        } catch (InterruptedException cancelled) {
            Thread.currentThread().interrupt();
        } catch (IOException | SecurityException error) {
            System.out.println(TAG + "cannot verify FFmpeg: " + error);
        }
        System.out.println(TAG + "using original export arguments");
        return new Job(null, original);
    }
}
