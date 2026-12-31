package com.gtnh.replaycompat.util;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Pack labels are for filenames only. MigrationPlan checks the actual mod versions independently. */
final class MigrationCopyName {
    private static final String VERSION = "[0-9]+(?:\\.[0-9]+){2,3}(?:[-+][A-Za-z0-9]+(?:[.-][A-Za-z0-9]+)*)?";
    private static final Pattern CONFIG = Pattern.compile("S:ModPackVersion\\s*=\\s*(" + VERSION + ")");
    private static final Pattern MENU = Pattern.compile("GTNH\\s+(" + VERSION + ")(?:\\s+\\(.*\\))?");
    private static final Pattern PREVIOUS = Pattern.compile("-GT New Horizons " + VERSION + "-compat\\.mcpr$");

    private final String suffix;
    private final String legacySuffix;
    private final boolean acceptsLegacy;

    MigrationCopyName(Path config, long streamCrc, String profileVersion) {
        String version = read(config.resolve("GTNewHorizons/dreamcraft.cfg"), CONFIG);
        if (version == null) version = read(config.resolve("txloader/load/mainmenu/version.txt"), MENU);
        if (version == null) version = profileVersion;
        acceptsLegacy = "2.9.3".equals(version);
        suffix = "-GT New Horizons " + version + "-compat.mcpr";
        legacySuffix = "-GTNH293-" + Long.toHexString(streamCrc) + ".mcpr";
    }

    private static String read(Path file, Pattern pattern) {
        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                Matcher match = pattern.matcher(line.trim());
                if (match.matches() && match.group(1).length() <= 32) return match.group(1);
            }
        } catch (IOException | SecurityException ignored) {
            // Some launcher profiles omit the menu or override the default config.
        }
        return null;
    }

    boolean matches(Path path) {
        String name = path.getFileName().toString();
        return name.endsWith(suffix) || (acceptsLegacy && name.endsWith(legacySuffix));
    }

    Path destination(Path source) {
        String name = source.getFileName().toString();
        Matcher previous = PREVIOUS.matcher(name);
        int end = name.length() - ".mcpr".length();
        if (name.endsWith(legacySuffix)) end = name.length() - legacySuffix.length();
        else if (previous.find()) end = previous.start();
        return source.resolveSibling(name.substring(0, end) + suffix);
    }
}
