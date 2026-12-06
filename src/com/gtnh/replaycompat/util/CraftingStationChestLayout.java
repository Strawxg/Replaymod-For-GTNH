package com.gtnh.replaycompat.util;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Reflection bridge to the two pieces of TConstruct's {@code CraftingStationGui} that the
 * 2026-12-06 crash needs: the private {@code chestLayout} field and the public
 * {@code hasChest()}/{@code updateChest()} methods.
 *
 * <p>Everything is done reflectively on purpose. The compatibility layer is compiled without
 * Tinkers' Construct on its classpath (like every other mod it patches), so it cannot name the
 * inner class {@code CraftingStationGui$ChestLayout} in a field descriptor. Reflection also lets
 * a missing member degrade to "do nothing" instead of failing the whole mixin class.
 *
 * <p>The crash this supports (crash-2026-12-06_09.31.20, GTNH 2.9.2, TConstruct 1.14.124) is a
 * {@link NullPointerException} in {@code CraftingStationGui.drawChest} because the gui's
 * {@code chestLayout} is null while {@code hasChest()} is true. In a replay the screen can be
 * created before the chest reference is attached, and {@code func_73866_w_()} (initGui) is the
 * only caller of {@code updateChest()} -- when the chest arrives later, nothing recomputes the
 * layout. Calling {@code updateChest()} once on first draw restores the state initGui would have
 * produced; if that still fails, the caller cancels the background draw so the gui degrades
 * instead of killing the game.
 */
public final class CraftingStationChestLayout {

    private static Class<?> cachedClass;
    private static Field layoutField;
    private static Method hasChest;
    private static Method updateChest;
    private static boolean failed;
    private static boolean warned;

    private CraftingStationChestLayout() {
    }

    private static boolean resolve(Class<?> clazz) {
        if (clazz == cachedClass) {
            return !failed;
        }
        cachedClass = clazz;
        layoutField = null;
        hasChest = null;
        updateChest = null;
        failed = false;
        try {
            Field field = clazz.getDeclaredField("chestLayout");
            field.setAccessible(true);
            layoutField = field;
            Method has = clazz.getDeclaredMethod("hasChest");
            has.setAccessible(true);
            hasChest = has;
            Method update = clazz.getDeclaredMethod("updateChest");
            update.setAccessible(true);
            updateChest = update;
        } catch (Throwable t) {
            failed = true;
            warn("resolve", t);
        }
        return !failed;
    }

    /**
     * @return true when the field exists and currently holds null. Returns false when the field
     *         cannot be resolved, so callers fall back to the unpatched behaviour.
     */
    public static boolean isNull(Object gui) {
        if (gui == null || !resolve(gui.getClass())) {
            return false;
        }
        try {
            return layoutField.get(gui) == null;
        } catch (Throwable t) {
            warn("read", t);
            return false;
        }
    }

    /**
     * Runs the gui's own {@code updateChest()} to rebuild the layout (exactly what initGui does
     * when the chest is known at that point).
     *
     * @return true when there is nothing to repair (no chest attached) or the layout is non-null
     *         afterwards; false when the repair could not be performed.
     */
    public static boolean tryUpdateChest(Object gui) {
        if (gui == null || !resolve(gui.getClass())) {
            return false;
        }
        try {
            if (hasChest != null && !Boolean.TRUE.equals(hasChest.invoke(gui))) {
                return true;
            }
            updateChest.invoke(gui);
            return layoutField.get(gui) != null;
        } catch (Throwable t) {
            warn("updateChest", t);
            return false;
        }
    }

    private static void warn(String stage, Throwable t) {
        if (warned) {
            return;
        }
        warned = true;
        System.out.println("[replaycompat] CraftingStationGui layout " + stage + " unavailable: "
                + t.getClass().getSimpleName() + ": " + t.getMessage());
    }
}
