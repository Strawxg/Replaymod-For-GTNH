package com.gtnh.replaycompat.util;

import com.replaymod.render.RenderSettings;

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
    private static final int TRIAL_SECONDS = 8;
    private static final int FRAMES = 2;

    private final File executable;
    private final long size;
    private final long modified;
    final HardwareEncoder encoder;
    final HardwareRoute route;
    final boolean cuda;

    private HardwareProbe(File executable, HardwareRoute route, boolean cuda) {
        this.executable = executable;
        this.size = executable.length();
        this.modified = executable.lastModified();
        this.route = route;
        this.encoder = route.encoder;
        this.cuda = cuda;
    }

    boolean matches(File file) {
        return executable.equals(file) && file.isFile() && file.canExecute()
                && file.length() == size && file.lastModified() == modified
                && (route.device == null || (route.device.canRead() && route.device.canWrite()));
    }

    static File resolve(String command) throws IOException {
        return resolve(command, System.getProperty("os.name"), System.getenv("PATH"));
    }

    static File resolve(String command, String os, String path) throws IOException {
        File requested = new File(command);
        if (requested.isAbsolute()) {
            return requested;
        }
        if (!"ffmpeg".equals(command) || !(os.startsWith("Linux") || os.startsWith("Mac")
                || os.startsWith("Darwin"))) {
            throw new IOException("expected a local FFmpeg executable");
        }
        List<String> dirs = new ArrayList<>();
        if (path != null) {
            dirs.addAll(Arrays.asList(path.split(File.pathSeparator)));
        }
        if (!os.startsWith("Linux")) {
            dirs.add("/opt/homebrew/bin");
            dirs.add("/usr/local/bin");
        }
        dirs.add("/usr/bin");
        for (String dir : dirs) {
            File candidate = new File(dir, command);
            if (new File(dir).isAbsolute() && candidate.isFile() && candidate.canExecute()) {
                return candidate;
            }
        }
        throw new IOException("default FFmpeg not found");
    }

    interface Trial {
        boolean run(File file, HardwareRoute route, boolean scale) throws IOException, InterruptedException;
    }

    static HardwareProbe check(File file, boolean nvidiaOnly) throws IOException, InterruptedException {
        String os = System.getProperty("os.name");
        File[] nodes = os.startsWith("Linux") && !nvidiaOnly
                ? new File("/dev/dri").listFiles(node -> node.canRead() && node.canWrite()) : null;
        long start = System.nanoTime();
        return check(file, HardwareRoute.candidates(os, nodes, nvidiaOnly), (ffmpeg, route, scale) -> {
            long remaining = TimeUnit.SECONDS.toMillis(TIMEOUT_SECONDS)
                    - TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
            // A cold CUDA context can take longer than a regular encoder probe.
            long budget = route.encoder == HardwareEncoder.NVENC ? remaining
                    : Math.min(remaining, TimeUnit.SECONDS.toMillis(TRIAL_SECONDS));
            return budget > 0 && encode(ffmpeg, route, route.filter(scale, scale), "640x360:rate=30", budget);
        });
    }

    static HardwareProbe check(File file, List<HardwareRoute> routes, Trial trial)
            throws IOException, InterruptedException {
        if (!file.isAbsolute() || !file.isFile()
                || !("ffmpeg.exe".equalsIgnoreCase(file.getName()) || "ffmpeg".equals(file.getName()))) {
            throw new IOException("expected a local FFmpeg executable");
        }
        long size = file.length();
        long modified = file.lastModified();
        for (HardwareRoute route : routes) {
            if (!trial.run(file, route, false)) {
                continue;
            }
            // CUDA filters are optional and have no part in AMF or QSV exports.
            boolean scaled = route.encoder == HardwareEncoder.NVENC && trial.run(file, route, true);
            HardwareProbe result = new HardwareProbe(file, route, scaled);
            if (!file.isFile() || result.size != size || result.modified != modified) {
                throw new IOException("FFmpeg changed during detection");
            }
            return result;
        }
        throw new IOException("no usable H.264 hardware encoder");
    }

    // Validate the new backends at the real frame size before FFmpeg can open the user's file.
    boolean supports(RenderSettings settings) throws IOException, InterruptedException {
        if (route.device == null && encoder != HardwareEncoder.VIDEOTOOLBOX) {
            return true;
        }
        boolean doubled = settings.getAntiAliasing() == RenderSettings.AntiAliasing.X2;
        String filter = route.filter(doubled, false);
        if (doubled && filter.isEmpty()) {
            filter = "scale=iw/2:ih/2";
        }
        String source = settings.getVideoWidth() + "x" + settings.getVideoHeight()
                + ":rate=" + settings.getFramesPerSecond();
        return encode(executable, route, filter, source, TimeUnit.SECONDS.toMillis(TRIAL_SECONDS));
    }

    static boolean encode(File file, HardwareRoute route, String filter, String source, long timeoutMillis)
            throws IOException, InterruptedException {
        if (Thread.interrupted()) {
            throw new InterruptedException();
        }
        List<String> args = new ArrayList<>(Arrays.asList(file.getAbsolutePath(), "-nostdin", "-hide_banner",
                "-loglevel", "error", "-nostats", "-progress", "pipe:1"));
        if (!route.init().isEmpty()) {
            args.addAll(Arrays.asList(route.init().split(" ")));
        }
        args.addAll(Arrays.asList("-f", "lavfi", "-i", "testsrc2=size=" + source + ",format=bgra",
                "-frames:v", String.valueOf(FRAMES), "-an"));
        if (!filter.isEmpty()) {
            args.addAll(Arrays.asList("-vf", filter));
        }
        HardwareEncoder encoder = route.encoder;
        args.addAll(Arrays.asList(encoder.arguments.split(" ")));
        if (!route.uploadsFrames() && !filter.contains("hwupload_cuda")) {
            args.addAll(Arrays.asList("-pix_fmt", encoder.pixelFormat));
        }
        args.addAll(Arrays.asList("-f", "null", "-"));
        String name = filter.contains("hwupload_cuda") ? "CUDA" : encoder.name();
        Process process = new ProcessBuilder(args).redirectErrorStream(true).start();
        try (BufferedReader output = new BufferedReader(
                new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
            process.getOutputStream().close();
            if (!process.waitFor(timeoutMillis, TimeUnit.MILLISECONDS)) {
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
