package com.gtnh.replaycompat.util;

import com.replaymod.lib.org.apache.commons.exec.CommandLine;
import com.replaymod.render.RenderSettings;
import com.replaymod.render.RenderSettings.AntiAliasing;
import com.replaymod.render.RenderSettings.EncodingPreset;
import com.replaymod.render.RenderSettings.RenderMethod;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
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

    private static void testSelection(RenderSettings normal, RenderSettings aa) throws Exception {
        for (HardwareEncoder available : HardwareEncoder.values()) {
            StringBuilder attempts = new StringBuilder();
            HardwareProbe result = HardwareProbe.check(executable, false, (file, encoder, scale) -> {
                attempts.append(scale ? "CUDA " : encoder.name() + " ");
                return !scale && encoder == available;
            });
            String expected = available == HardwareEncoder.NVENC ? "NVENC CUDA "
                    : available == HardwareEncoder.AMF ? "NVENC AMF " : "NVENC AMF QSV ";
            require(expected.equals(attempts.toString()), "unexpected probe order " + attempts);
            HardwareExport.activate(result);
            require(HardwareExport.forJob(normal).contains(available.arguments), "wrong encoder");
            require(HardwareExport.forJob(aa).contains("%FILTERS%"), "missing software downscale");
            HardwareExport.activate(null);
        }
        for (boolean legacy : new boolean[] { true, false }) {
            try {
                HardwareProbe.check(executable, legacy, (file, encoder, scale) -> {
                    require(!legacy || encoder == HardwareEncoder.NVENC, "legacy opt-in expanded");
                    return false;
                });
                throw new AssertionError("accepted unavailable encoder");
            } catch (IOException expected) {
                require(DEFAULT.equals(HardwareExport.forJob(normal)), "failed probe changed export");
            }
        }
        System.out.println("PASS simulated encoder selection, CUDA fallback, legacy consent, all unavailable");
    }

    public static void main(String[] args) throws Exception {
        executable = new File(args[0]);
        RenderSettings normal = job(AntiAliasing.NONE, "", DEFAULT, 1920);
        RenderSettings aa = job(AntiAliasing.X2, "", DEFAULT, 1920);
        require(DEFAULT.equals(HardwareExport.forJob(normal)), "off");
        testSelection(normal, aa);
        require(HardwareExport.template(aa, HardwareEncoder.NVENC, false).contains("%FILTERS%-an -c:v h264_nvenc"), "fallback scale");
        require(HardwareExport.template(aa, HardwareEncoder.NVENC, true).contains("scale_cuda=iw/2:ih/2"), "CUDA scale");
        require(!HardwareExport.template(aa, HardwareEncoder.NVENC, true).contains("%FILTERS%"), "duplicate scale");
        require(!HardwareExport.template(normal, HardwareEncoder.NVENC, true).contains("cuda"), "unnecessary upload");
        for (HardwareEncoder encoder : new HardwareEncoder[] { HardwareEncoder.AMF, HardwareEncoder.QSV }) {
            String codec = encoder == HardwareEncoder.AMF ? "h264_amf" : "h264_qsv";
            for (RenderSettings setting : new RenderSettings[] { normal, aa }) {
                String template = HardwareExport.template(setting, encoder, false);
                require(template.contains("-c:v " + codec + " "), "missing " + codec);
                require(template.contains("-pix_fmt nv12") && !template.contains("yuv420p"), "pixel format");
                require(!template.contains("cuda") && !template.contains("nvenc"), "NVIDIA filter on " + codec);
                require(template.contains("%FILTERS%"), "lost ReplayMod scale");
                System.out.println(encoder + " " + setting.getAntiAliasing().name() + ": "
                        + template.replace("%FILTERS%", setting.getVideoFilters()));
            }
            System.out.println(encoder + " local probe: " + HardwareProbe.encode(executable, encoder, false));
        }
        HardwareProbe check = HardwareProbe.check(executable, false);
        HardwareExport.activate(check);
        require(DEFAULT.equals(HardwareExport.forJob(job(AntiAliasing.NONE, "other", DEFAULT, 1920))), "custom tool");
        String custom = DEFAULT.replace("ultrafast", "slow");
        require(custom.equals(HardwareExport.forJob(job(AntiAliasing.NONE, "", custom, 1920))), "custom args");
        require(DEFAULT.equals(HardwareExport.forJob(job(AntiAliasing.X4, "", DEFAULT, 1920))), "X4");
        require(DEFAULT.equals(HardwareExport.forJob(job(AntiAliasing.NONE, "", DEFAULT, 1919))), "odd");
        require(DEFAULT.equals(HardwareExport.forJob(job(AntiAliasing.NONE, "", DEFAULT, 7680))), "oversize");
        File original = executable;
        executable = new File("different-ffmpeg");
        require(DEFAULT.equals(HardwareExport.forJob(normal)), "changed executable");
        executable = original;
        encode(normal, check.encoder);
        encode(aa, check.encoder);
        require(DEFAULT.equals(normal.getExportArguments()) && DEFAULT.equals(aa.getExportArguments()), "mutation");
        HardwareExport.activate(null);
        require(DEFAULT.equals(HardwareExport.forJob(aa)), "queued job after disabling");
        System.out.println("PASS " + check.encoder + ", cuda=" + check.cuda + ", presets, custom settings, fallback and queue");
    }

    private static void encode(RenderSettings settings, HardwareEncoder encoder) throws Exception {
        String template = HardwareExport.forJob(settings);
        require(template.contains(encoder.arguments) && !template.contains("libx264"), "encoder");
        File output = settings.getOutputFile();
        require(!output.exists(), "use a fresh test directory");
        String args = template.replace("%WIDTH%", String.valueOf(settings.getVideoWidth()))
                .replace("%HEIGHT%", String.valueOf(settings.getVideoHeight()))
                .replace("%FPS%", String.valueOf(settings.getFramesPerSecond()))
                .replace("%FILENAME%", output.getName()).replace("%FILTERS%", settings.getVideoFilters());
        System.out.println(args);
        CommandLine cmd = new CommandLine(executable).addArguments(args, false);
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
