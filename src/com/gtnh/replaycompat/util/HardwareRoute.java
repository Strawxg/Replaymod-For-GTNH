package com.gtnh.replaycompat.util;

import com.replaymod.render.RenderSettings;
import com.replaymod.render.RenderSettings.AntiAliasing;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** One codec and its optional Linux render node. Never add a second -vf to ReplayMod's scale. */
final class HardwareRoute {
    private static final String SOFTWARE = "-c:v libx264 -preset ultrafast";
    private static final String OUTPUT_FORMAT = " -pix_fmt yuv420p";
    private static final String CUDA_SCALE = "format=nv12,hwupload_cuda,scale_cuda=iw/2:ih/2";

    final HardwareEncoder encoder;
    final File device;

    HardwareRoute(HardwareEncoder encoder, File device) {
        this.encoder = encoder;
        this.device = device;
    }

    static List<HardwareRoute> candidates(String os, File[] nodes, boolean nvidiaOnly) {
        String platform = os.toLowerCase(Locale.ROOT);
        List<HardwareRoute> routes = new ArrayList<>();
        if (platform.startsWith("mac") || platform.startsWith("darwin")) {
            if (!nvidiaOnly) {
                routes.add(new HardwareRoute(HardwareEncoder.VIDEOTOOLBOX, null));
            }
        } else if (platform.startsWith("windows") || platform.startsWith("linux")) {
            routes.add(new HardwareRoute(HardwareEncoder.NVENC, null));
            if (!nvidiaOnly && platform.startsWith("windows")) {
                routes.add(new HardwareRoute(HardwareEncoder.AMF, null));
                routes.add(new HardwareRoute(HardwareEncoder.QSV, null));
            } else if (!nvidiaOnly && nodes != null) {
                Arrays.sort(nodes);
                for (File node : nodes) {
                    if (node.getName().matches("renderD[0-9]+")) {
                        routes.add(new HardwareRoute(HardwareEncoder.VAAPI, node));
                        routes.add(new HardwareRoute(HardwareEncoder.VAAPI_BITRATE, node));
                        routes.add(new HardwareRoute(HardwareEncoder.QSV, node));
                    }
                }
            }
        }
        return routes;
    }

    boolean uploadsFrames() {
        return encoder == HardwareEncoder.VAAPI || encoder == HardwareEncoder.VAAPI_BITRATE;
    }

    String init() {
        if (device == null) {
            return "";
        }
        if (uploadsFrames()) {
            return "-init_hw_device vaapi=va:" + device + " -filter_hw_device va ";
        }
        return "-init_hw_device qsv:hw,child_device=" + device + " ";
    }

    String filter(boolean doubled, boolean cuda) {
        if (uploadsFrames()) {
            return (doubled ? "scale=iw/2:ih/2," : "") + "format=nv12,hwupload";
        }
        return doubled && cuda && encoder == HardwareEncoder.NVENC ? CUDA_SCALE : "";
    }

    String outputFormat(String filter) {
        return filter.isEmpty() ? " -pix_fmt " + encoder.pixelFormat : "";
    }

    String template(RenderSettings settings, boolean cuda) {
        String original = settings.getExportArguments();
        if (!HardwareExport.accepts(settings) || !original.contains(SOFTWARE)
                || !original.contains(OUTPUT_FORMAT) || !original.contains("%FILTERS%")) {
            return original;
        }
        String filter = filter(settings.getAntiAliasing() == AntiAliasing.X2, cuda);
        String encoded = init() + original.replace(SOFTWARE, encoder.arguments)
                .replace(OUTPUT_FORMAT, outputFormat(filter));
        return filter.isEmpty() ? encoded : encoded.replace("%FILTERS%", "-vf " + filter + " ");
    }
}
