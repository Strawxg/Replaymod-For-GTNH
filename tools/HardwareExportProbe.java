package com.gtnh.replaycompat.util;

import com.replaymod.lib.org.apache.commons.exec.CommandLine;
import com.replaymod.render.RenderSettings;
import com.replaymod.render.RenderSettings.AntiAliasing;
import com.replaymod.render.RenderSettings.EncodingPreset;
import com.replaymod.render.RenderSettings.RenderMethod;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.util.List;
import java.util.concurrent.TimeUnit;

/** Run with the real ReplayMod jar, a clean output directory and the instance FFmpeg path. */
public final class HardwareExportProbe {
    private static final String DEFAULT = EncodingPreset.MP4_DEFAULT.getValue();
    private static File executable;

    private HardwareExportProbe() {
    }

    private static void require(boolean valid, String reason) {
        if (!valid) {
            throw new AssertionError(reason);
        }
    }

    private static RenderSettings job(AntiAliasing aa, String command, String template, int width) {
        return new RenderSettings(RenderMethod.DEFAULT, EncodingPreset.MP4_DEFAULT, width, 1080, 60,
                10485760, new File("test " + aa.name() + ".mp4"), true, false, false, false, null, 360, 180,
                false, false, false, aa, command, template, false) {
            @Override
            public String getExportCommandOrDefault() {
                return executable.getAbsolutePath();
            }
        };
    }

    private static String arguments(RenderSettings settings) {
        return HardwareExport.forJob(settings).arguments;
    }

    private static void testSelection(RenderSettings normal, RenderSettings aa) throws Exception {
        List<HardwareRoute> windows = HardwareRoute.candidates("Windows 11", null, false);
        for (HardwareEncoder available : new HardwareEncoder[] {
                HardwareEncoder.NVENC, HardwareEncoder.AMF, HardwareEncoder.QSV }) {
            StringBuilder attempts = new StringBuilder();
            HardwareProbe result = HardwareProbe.check(executable, windows, (file, route, scale) -> {
                attempts.append(scale ? "CUDA " : route.encoder.name() + " ");
                return !scale && route.encoder == available;
            });
            String expected = available == HardwareEncoder.NVENC ? "NVENC CUDA "
                    : available == HardwareEncoder.AMF ? "NVENC AMF " : "NVENC AMF QSV ";
            require(expected.equals(attempts.toString()), "unexpected probe order " + attempts);
            HardwareExport.activate(result);
            require(arguments(normal).contains(available.arguments), "wrong encoder");
            require(arguments(aa).contains("%FILTERS%"), "missing software downscale");
            HardwareExport.activate(null);
        }
        for (boolean legacy : new boolean[] { true, false }) {
            try {
                List<HardwareRoute> candidates = HardwareRoute.candidates("Windows 11", null, legacy);
                HardwareProbe.check(executable, candidates, (file, route, scale) -> {
                    require(!legacy || route.encoder == HardwareEncoder.NVENC, "legacy opt-in expanded");
                    return false;
                });
                throw new AssertionError("accepted unavailable encoder");
            } catch (IOException expected) {
                require(DEFAULT.equals(arguments(normal)), "failed probe changed export");
            }
        }
        System.out.println("PASS simulated encoder selection, CUDA fallback, legacy consent, all unavailable");
    }

    private static void testUnix(RenderSettings normal, RenderSettings aa) throws Exception {
        List<HardwareRoute> mac = HardwareRoute.candidates("Mac OS X", null, false);
        require(mac.size() == 1 && HardwareRoute.candidates("Darwin", null, true).isEmpty(), "Mac consent");
        String apple = mac.get(0).template(aa, false);
        require(apple.contains("h264_videotoolbox -allow_sw 0") && apple.contains("-pix_fmt nv12")
                && apple.contains("%FILTERS%") && !apple.contains("cuda"), "VideoToolbox");
        File first = new File("/dev/dri/renderD128");
        File second = new File("/dev/dri/renderD129");
        File[] nodes = { second, new File("/dev/dri/card0"), first };
        require(HardwareRoute.candidates("Linux", null, false).size() == 1, "no render node");
        require(HardwareRoute.candidates("Linux", nodes, true).size() == 1, "Linux legacy opt-in");
        List<HardwareRoute> linux = HardwareRoute.candidates("Linux", nodes, false);
        for (HardwareEncoder target : new HardwareEncoder[] {
                HardwareEncoder.VAAPI, HardwareEncoder.VAAPI_BITRATE, HardwareEncoder.QSV }) {
            HardwareProbe verified = HardwareProbe.check(executable, linux, (file, route, scale) ->
                    second.equals(route.device) && route.encoder == target);
            HardwareRoute route = verified.route;
            String scaled = route.template(aa, false);
            require(scaled.contains(second.toString()) && !scaled.contains(first.toString()), "wrong render node");
            require(scaled.contains(target.arguments) && !scaled.contains("cuda"), "wrong Linux codec");
            if (target == HardwareEncoder.QSV) {
                require(scaled.contains("qsv:hw,child_device=") && scaled.contains("%FILTERS%"), "QSV scale");
            } else {
                require(scaled.contains("-vf scale=iw/2:ih/2,format=nv12,hwupload ")
                        && scaled.indexOf("-vf") == scaled.lastIndexOf("-vf")
                        && !scaled.contains("%FILTERS%") && !scaled.contains("-pix_fmt yuv420p"), "VA-API X2");
                require(route.template(normal, false).contains("-vf format=nv12,hwupload "), "VA-API NONE");
                require(!scaled.contains("null") && scaled.indexOf("-init_hw_device") < scaled.indexOf("-i -"),
                        "VA-API option placement");
            }
        }
        File bin = Files.createTempDirectory(new File(".").getAbsoluteFile().toPath(), "ffmpeg test ").toFile();
        File tool = new File(bin, "ffmpeg");
        try {
            Files.createFile(tool.toPath());
            tool.setExecutable(true);
            String path = "." + File.pathSeparator + bin;
            require(tool.equals(HardwareProbe.resolve("ffmpeg", "Linux", path)), "PATH lookup");
            require(tool.equals(HardwareProbe.resolve("ffmpeg", "Mac OS X", path)), "Mac PATH lookup");
            HardwareProbe stale = HardwareProbe.check(tool, mac, (file, route, scale) -> true);
            Files.write(tool.toPath(), new byte[] { 1 });
            require(!stale.matches(tool), "replaced executable");
        } finally {
            Files.deleteIfExists(tool.toPath());
            Files.deleteIfExists(bin.toPath());
        }
        System.out.println("PASS simulated Mac/Linux, PATH, stale binary, render nodes, rate control, X2");
    }

    public static void main(String[] args) throws Exception {
        executable = new File(args[0]);
        RenderSettings normal = job(AntiAliasing.NONE, "", DEFAULT, 1920);
        RenderSettings aa = job(AntiAliasing.X2, "", DEFAULT, 1920);
        require(DEFAULT.equals(arguments(normal)), "off");
        testSelection(normal, aa);
        testUnix(normal, aa);
        HardwareRoute nvenc = new HardwareRoute(HardwareEncoder.NVENC, null);
        require(nvenc.template(aa, false).contains("%FILTERS%-an -c:v h264_nvenc"), "fallback scale");
        require(nvenc.template(aa, true).contains("scale_cuda=iw/2:ih/2"), "CUDA scale");
        require(!nvenc.template(aa, true).contains("%FILTERS%"), "duplicate scale");
        require(!nvenc.template(normal, true).contains("cuda"), "unnecessary upload");
        for (HardwareEncoder encoder : new HardwareEncoder[] { HardwareEncoder.AMF, HardwareEncoder.QSV }) {
            String codec = encoder == HardwareEncoder.AMF ? "h264_amf" : "h264_qsv";
            for (RenderSettings setting : new RenderSettings[] { normal, aa }) {
                String template = new HardwareRoute(encoder, null).template(setting, false);
                require(template.contains("-c:v " + codec + " "), "missing " + codec);
                require(template.contains("-pix_fmt nv12") && !template.contains("yuv420p"), "pixel format");
                require(!template.contains("cuda") && !template.contains("nvenc"), "NVIDIA filter on " + codec);
                require(template.contains("%FILTERS%"), "lost ReplayMod scale");
                System.out.println(encoder + " " + setting.getAntiAliasing().name() + ": "
                        + template.replace("%FILTERS%", setting.getVideoFilters()));
            }
            System.out.println(encoder + " local probe: " + HardwareProbe.encode(
                    executable, new HardwareRoute(encoder, null), "", "640x360:rate=30", 8000));
        }
        HardwareProbe check = HardwareProbe.check(executable, false);
        HardwareExport.activate(check);
        require(DEFAULT.equals(arguments(job(AntiAliasing.NONE, "other", DEFAULT, 1920))), "custom tool");
        String custom = DEFAULT.replace("ultrafast", "slow");
        require(custom.equals(arguments(job(AntiAliasing.NONE, "", custom, 1920))), "custom args");
        require(DEFAULT.equals(arguments(job(AntiAliasing.X4, "", DEFAULT, 1920))), "X4");
        require(DEFAULT.equals(arguments(job(AntiAliasing.NONE, "", DEFAULT, 1919))), "odd");
        require(DEFAULT.equals(arguments(job(AntiAliasing.NONE, "", DEFAULT, 7680))), "oversize");
        File original = executable;
        executable = new File("different-ffmpeg");
        require(DEFAULT.equals(arguments(normal)), "changed executable");
        executable = original;
        encode(normal, check.encoder);
        encode(aa, check.encoder);
        require(DEFAULT.equals(normal.getExportArguments()) && DEFAULT.equals(aa.getExportArguments()), "mutation");
        HardwareExport.activate(null);
        require(DEFAULT.equals(arguments(aa)), "queued job after disabling");
        System.out.println("PASS " + check.encoder + ", cuda=" + check.cuda + ", presets, custom settings, fallback and queue");
    }

    private static void encode(RenderSettings settings, HardwareEncoder encoder) throws Exception {
        HardwareExport.Job selected = HardwareExport.forJob(settings);
        require(executable.getAbsolutePath().equals(selected.command), "verified executable");
        String template = selected.arguments;
        require(template.contains(encoder.arguments) && !template.contains("libx264"), "encoder");
        File output = settings.getOutputFile();
        require(!output.exists(), "use a fresh test directory");
        String args = template.replace("%WIDTH%", String.valueOf(settings.getVideoWidth()))
                .replace("%HEIGHT%", String.valueOf(settings.getVideoHeight()))
                .replace("%FPS%", String.valueOf(settings.getFramesPerSecond()))
                .replace("%FILENAME%", output.getName()).replace("%FILTERS%", settings.getVideoFilters());
        System.out.println(args);
        CommandLine cmd = new CommandLine(selected.command).addArguments(args, false);
        Process process = new ProcessBuilder(cmd.toStrings()).redirectError(ProcessBuilder.Redirect.INHERIT).start();
        try {
            try (OutputStream input = process.getOutputStream()) {
                int width = settings.getVideoWidth();
                byte[] pixels = new byte[width * settings.getVideoHeight() * 4];
                for (int i = 0; i < pixels.length; i += 4) {
                    pixels[i + 2] = (byte) ((i / 4) % width < width / 2 ? 255 : 0);
                    pixels[i] = (byte) (255 - pixels[i + 2]);
                    pixels[i + 3] = (byte) 255;
                }
                for (int n = 0; n < 12; n++) {
                    input.write(pixels);
                }
            }
            require(process.waitFor(45, TimeUnit.SECONDS) && process.exitValue() == 0, "MP4 export");
        } finally {
            if (process.isAlive()) {
                process.destroyForcibly();
            }
        }
    }
}
