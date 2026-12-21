package com.gtnh.replaycompat.util;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

/** Only invoke the default FFmpeg selected by ReplayMod, never a custom command from a job. */
final class HardwareProbe {
    private static final int TIMEOUT_SECONDS = 30;
    private static final int FRAMES = 2;

    private final File executable;
    private final long size;
    private final long modified;
    final HardwareEncoder encoder;
    final boolean cuda;

    private HardwareProbe(File executable, HardwareEncoder encoder, boolean cuda) {
        this.executable = executable;
        this.size = executable.length();
        this.modified = executable.lastModified();
        this.encoder = encoder;
        this.cuda = cuda;
    }

    boolean matches(File file) {
        return executable.equals(file) && file.isFile() && file.length() == size && file.lastModified() == modified;
    }

    interface Trial {
        boolean run(File file, HardwareEncoder encoder, boolean scale) throws IOException, InterruptedException;
    }

    static HardwareProbe check(File file, boolean nvidiaOnly) throws IOException, InterruptedException {
        return check(file, nvidiaOnly, HardwareProbe::encode);
    }

    static HardwareProbe check(File file, boolean nvidiaOnly, Trial trial) throws IOException, InterruptedException {
        if (!file.isAbsolute() || !file.isFile()
                || !("ffmpeg.exe".equalsIgnoreCase(file.getName()) || "ffmpeg".equals(file.getName()))) {
            throw new IOException("expected a local FFmpeg executable");
        }
        long size = file.length();
        long modified = file.lastModified();
        for (HardwareEncoder encoder : HardwareEncoder.values()) {
            if (nvidiaOnly && encoder != HardwareEncoder.NVENC) {
                continue;
            }
            if (!trial.run(file, encoder, false)) {
                continue;
            }
            // CUDA filters are optional and have no part in AMF or QSV exports.
            boolean scaled = encoder == HardwareEncoder.NVENC && trial.run(file, encoder, true);
            HardwareProbe result = new HardwareProbe(file, encoder, scaled);
            if (!file.isFile() || result.size != size || result.modified != modified) {
                throw new IOException("FFmpeg changed during detection");
            }
            return result;
        }
        throw new IOException(nvidiaOnly ? "NVENC unavailable" : "no usable H.264 hardware encoder");
    }

    static boolean encode(File file, HardwareEncoder encoder, boolean scale)
            throws IOException, InterruptedException {
        if (Thread.interrupted()) {
            throw new InterruptedException();
        }
        List<String> args = new ArrayList<>(Arrays.asList(file.getAbsolutePath(), "-nostdin", "-hide_banner",
                "-loglevel", "error", "-nostats", "-progress", "pipe:1", "-f", "lavfi", "-i",
                "testsrc2=size=640x360:rate=30,format=bgra", "-frames:v", String.valueOf(FRAMES), "-an"));
        if (scale) {
            args.addAll(Arrays.asList("-vf", HardwareExport.SCALE));
        }
        args.addAll(Arrays.asList(encoder.arguments.split(" ")));
        if (!scale) {
            args.addAll(Arrays.asList("-pix_fmt", encoder.pixelFormat));
        }
        args.addAll(Arrays.asList("-f", "null", "-"));
        String name = scale ? "CUDA" : encoder.name();
        Process process = new ProcessBuilder(args).redirectErrorStream(true).start();
        try (BufferedReader output = new BufferedReader(
                new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
            process.getOutputStream().close();
            if (!process.waitFor(TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                System.out.println(HardwareExport.TAG + name + " probe timed out");
                return false;
            }
            boolean frames = false;
            boolean finished = false;
            String error = "";
            for (String line; (line = output.readLine()) != null;) {
                if (line.equals("frame=" + FRAMES)) {
                    frames = true;
                } else if (line.equals("progress=end")) {
                    finished = true;
                } else if (line.startsWith("[") && error.isEmpty()) {
                    error = line;
                }
            }
            if (process.exitValue() == 0 && frames && finished) {
                return true;
            }
            System.out.println(HardwareExport.TAG + name + " probe failed " + error);
            return false;
        } finally {
            if (process.isAlive()) {
                process.destroyForcibly();
            }
        }
    }
}
