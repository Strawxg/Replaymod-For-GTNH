package com.gtnh.replaycompat.util;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Properties;
import java.util.Set;

import com.replaymod.replaystudio.data.Marker;

/**
 * Shared state for the split warning dialog (added 2026-12-12, release1.5).
 *
 * <p>Why this exists: in GTNH the chunk packet format is extended (ChunkAPI), while ReplayMod's
 * marker-based split rebuilds each segment from an ORIGINAL-format snapshot at the split time.
 * The second segment therefore loses the chunk packets for anything that was not re-sent after
 * the split, and the replay opens into an empty world. The defect can only be fixed properly on
 * the packet level (alpha work), so until then the editor warns when it is opened for editing.
 *
 * <p>Important: this class is a plain class inside the compatibility jar, so Minecraft references
 * are NEVER linked by name at compile time (they would stay MCP names at runtime and throw
 * {@code NoSuchMethodError}, which is exactly what happened with the first release1.5 build).
 * Everything is resolved reflectively and tries the MCP name first (development) and the SRG name
 * second (production), the same convention the other compatibility utilities use.
 *
 * <p>The "don't show again" answer lives in {@code config/replaycompat.cfg} instead of ReplayMod's
 * {@code SettingKey} registry: the registry loads the config during ReplayMod initialization and our
 * key is registered later, so a stored value would silently be ignored. A plain properties file is
 * read on demand and deleting the file (or the line) restores the warning.
 */
public final class SplitWarning {

    /** Same marker name ReplayMod's own MarkerProcessor uses when it splits a replay. */
    public static final String MARKER_NAME = "_RM_SPLIT";

    private static final String CONFIG_NAME = "replaycompat.cfg";
    private static final String KEY_DONT_SHOW = "splitWarning.dontShowAgain";

    private static final String[] ZH_LINES = {
            "在GTNH中，区块包格式已被修改，而回放世界在建立时使用的是原版格式的区块包。",
            "拆分回放后，除第一段外的其余分段会丢失区块包，其中的地形可能无法正常加载。是否继续拆分？"
    };
    private static final String[] EN_LINES = {
            "GTNH changes the chunk packet format, while replay worlds are built from chunk packets in the vanilla format.",
            "After splitting, every segment except the first loses its chunk packets, so its terrain may fail to load. Continue splitting?"
    };

    private static boolean minecraftResolved;
    private static Method getMinecraft;
    private static Field mcDataDir;
    private static Field gameSettings;
    private static Field language;

    private SplitWarning() {
    }

    /** True when the given marker set contains a split marker (see {@link #MARKER_NAME}). */
    public static boolean hasSplit(Set<?> markers) {
        if (markers == null) {
            return false;
        }
        for (Object marker : markers) {
            if (marker instanceof Marker && MARKER_NAME.equals(((Marker) marker).getName())) {
                return true;
            }
        }
        return false;
    }

    /** Chinese for a Chinese client language, English for everything else (only two languages). */
    public static boolean isChinese() {
        String value = clientLanguage();
        if (value == null) {
            value = Locale.getDefault().getLanguage();
        }
        return value != null && value.toLowerCase(Locale.ROOT).startsWith("zh");
    }

    public static String[] lines() {
        return isChinese() ? ZH_LINES.clone() : EN_LINES.clone();
    }

    public static String labelContinue() {
        return isChinese() ? "继续拆分" : "Continue Splitting";
    }

    public static String labelCancel() {
        return isChinese() ? "取消" : "Cancel";
    }

    public static String labelBackup() {
        return isChinese() ? "备份后继续" : "Backup and Continue";
    }

    public static String labelDontShow() {
        return isChinese() ? "不再提示" : "Don't show again";
    }

    /** True when the user ticked "don't show again" in an earlier session. */
    public static boolean isSuppressed() {
        Properties properties = load();
        return Boolean.parseBoolean(properties.getProperty(KEY_DONT_SHOW, "false"));
    }

    /** Persists the "don't show again" answer (written only when the user continues). */
    public static void setSuppressed(boolean suppressed) {
        Properties properties = load();
        properties.setProperty(KEY_DONT_SHOW, Boolean.toString(suppressed));
        File file = configFile();
        if (file == null) {
            return;
        }
        File parent = file.getParentFile();
        if (parent != null && !parent.isDirectory() && !parent.mkdirs()) {
            System.out.println("[replaycompat] cannot create config directory: " + parent);
            return;
        }
        try (FileOutputStream out = new FileOutputStream(file)) {
            properties.store(out, "ReplayMod GTNH compatibility - split warning");
        } catch (IOException e) {
            System.out.println("[replaycompat] cannot write " + file + ": " + e);
        }
    }

    /**
     * Copies the replay about to be split next to itself (never overwrites an earlier backup; a
     * timestamp is appended when the name is taken).
     *
     * @return the backup file, or null when the copy failed (the split then continues anyway, the
     *         dialog already told the user this is best-effort).
     */
    public static Path backup(Path input) {
        if (input == null) {
            return null;
        }
        try {
            Path directory = input.getParent();
            Path fileName = input.getFileName();
            if (directory == null || fileName == null) {
                return null;
            }
            String name = fileName.toString();
            int dot = name.lastIndexOf('.');
            String base = dot > 0 ? name.substring(0, dot) : name;
            String extension = dot > 0 ? name.substring(dot) : "";
            Path target = directory.resolve(base + ".pre-split-backup" + extension);
            if (Files.exists(target)) {
                String stamp = new SimpleDateFormat("yyyyMMdd-HHmmss").format(new Date());
                target = directory.resolve(base + ".pre-split-backup-" + stamp + extension);
            }
            Files.copy(input, target, StandardCopyOption.COPY_ATTRIBUTES);
            return target;
        } catch (IOException e) {
            System.out.println("[replaycompat] split backup failed: " + e);
            return null;
        }
    }

    // Also read by ReplayGuiPolicy at replay creation. Preserve unrelated keys on save.
    static Properties load() {
        Properties properties = new Properties();
        File file = configFile();
        if (file != null && file.isFile()) {
            try (FileInputStream in = new FileInputStream(file)) {
                properties.load(in);
            } catch (IOException e) {
                System.out.println("[replaycompat] cannot read " + file + ": " + e);
            }
        }
        return properties;
    }

    private static String clientLanguage() {
        resolveMinecraft();
        if (gameSettings == null || language == null) {
            return null;
        }
        try {
            Object mc = getMinecraft == null ? null : getMinecraft.invoke(null);
            Object settings = mc == null ? null : gameSettings.get(mc);
            Object value = settings == null ? null : language.get(settings);
            return value instanceof String ? (String) value : null;
        } catch (Throwable t) {
            return null;
        }
    }

    private static File configFile() {
        resolveMinecraft();
        try {
            Object mc = getMinecraft == null ? null : getMinecraft.invoke(null);
            Object dir = mc == null || mcDataDir == null ? null : mcDataDir.get(mc);
            if (!(dir instanceof File)) {
                return null;
            }
            return new File(new File((File) dir, "config"), CONFIG_NAME);
        } catch (Throwable t) {
            return null;
        }
    }

    /**
     * Resolves Minecraft / getMinecraft / mcDataDir / gameSettings / language once. Missing members
     * only disable the language and config features; the warning itself still works.
     */
    private static void resolveMinecraft() {
        if (minecraftResolved) {
            return;
        }
        minecraftResolved = true;
        try {
            Class<?> mcClass = Class.forName("net.minecraft.client.Minecraft");
            for (String name : new String[] { "getMinecraft", "func_71410_x" }) {
                try {
                    Method candidate = mcClass.getMethod(name);
                    if (candidate.getReturnType() == mcClass) {
                        candidate.setAccessible(true);
                        getMinecraft = candidate;
                        break;
                    }
                } catch (Throwable ignored) {
                    // try the next spelling
                }
            }
            mcDataDir = findField(mcClass, "mcDataDir", "field_71412_D");
            gameSettings = findField(mcClass, "gameSettings", "field_71474_y");
            if (gameSettings != null) {
                language = findField(gameSettings.getType(), "language", "field_74363_ab");
            }
        } catch (Throwable t) {
            System.out.println("[replaycompat] split warning reflection unavailable: " + t);
        }
    }

    private static Field findField(Class<?> owner, String mcpName, String srgName) {
        for (String name : new String[] { mcpName, srgName }) {
            try {
                Field field = owner.getField(name);
                field.setAccessible(true);
                return field;
            } catch (Throwable ignored) {
                // try the next spelling
            }
        }
        return null;
    }
}
