package com.gtnh.replaycompat.util;

import com.replaymod.render.RenderSettings;
import com.replaymod.render.RenderSettings.AntiAliasing;
import com.replaymod.render.RenderSettings.EncodingPreset;
import com.replaymod.render.RenderSettings.RenderMethod;

import java.io.File;
import java.util.Locale;

/** One policy for the settings preview and the final FFmpeg argument expansion. */
public final class HardwareExport {
    static final String TAG = "[replaycompat] alpha: ";
    static final String KEY = "hardwareExport.enabled";
    static final String LEGACY_KEY = "nvidiaExport.enabled";
    static final String SCALE = "format=nv12,hwupload_cuda,scale_cuda=iw/2:ih/2";
    private static final String SOFTWARE = "-c:v libx264 -preset ultrafast";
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

    static String template(RenderSettings settings, HardwareEncoder encoder, boolean cuda) {
        String original = settings.getExportArguments();
        if (!accepts(settings) || !original.contains(SOFTWARE) || !original.contains("%FILTERS%")) {
            return original;
        }
        String encoded = original.replace(SOFTWARE, encoder.arguments)
                .replace("-pix_fmt yuv420p", "-pix_fmt " + encoder.pixelFormat);
        // ReplayMod supplies doubled BGRA dimensions for X2. Apply exactly one downscale.
        if (encoder == HardwareEncoder.NVENC && cuda && settings.getAntiAliasing() == AntiAliasing.X2) {
            return encoded.replace("%FILTERS%", "-vf " + SCALE + " ").replace(" -pix_fmt yuv420p", "");
        }
        return encoded;
    }

    public static String forJob(RenderSettings settings) {
        String original = settings.getExportArguments();
        HardwareProbe check = active;
        if (check == null || !accepts(settings) || settings.getOutputFile() == null
                || !settings.getOutputFile().getName().toLowerCase(Locale.ROOT).endsWith(".mp4")) {
            return original;
        }
        File executable = new File(settings.getExportCommandOrDefault());
        if (!check.matches(executable)) {
            System.out.println(TAG + "FFmpeg changed, using original export arguments");
            return original;
        }
        String result = template(settings, check.encoder, check.cuda);
        if (!result.equals(original)) {
            System.out.println(TAG + "export using " + check.encoder
                    + (result.contains("scale_cuda") ? " + CUDA scale" : ""));
        }
        return result;
    }
}
