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
 *
 * <p>A station without a chest legitimately has {@code chestLayout == null} for its whole life.
 * That case must not be "repaired" or cancelled: the gui simply draws without the chest section,
 * and cancelling its background makes the whole gui transparent. {@link #hasChest(Object)} exists
 * so callers can distinguish "no chest" (leave alone) from "chest present but layout missing"
 * (repair / degrade).
 */
public final class CraftingStationChestLayout {

    private static Class<?> cachedClass;
    private static Field layoutField;
    private static Method hasChestMethod;
    private static Method updateChestMethod;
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
        hasChestMethod = null;
        updateChestMethod = null;
        failed = false;
        try {
            Field field = clazz.getDeclaredField("chestLayout");
            field.setAccessible(true);
            layoutField = field;
            Method has = clazz.getDeclaredMethod("hasChest");
            has.setAccessible(true);
            hasChestMethod = has;
            Method update = clazz.getDeclaredMethod("updateChest");
            update.setAccessible(true);
            updateChestMethod = update;
        } catch (Throwable t) {
            failed = true;
            warn("resolve", t);
        }
        return !failed;
    }

    /**
     * @return true when the gui currently has a chest attached ({@code hasChest()}).
     *         Returns false when the method cannot be resolved, so callers treat the gui as a
     *         plain, chest-less station and leave it alone.
     */
    public static boolean hasChest(Object gui) {
        if (gui == null || !resolve(gui.getClass())) {
            return false;
        }
        try {
            return Boolean.TRUE.equals(hasChestMethod.invoke(gui));
        } catch (Throwable t) {
            warn("hasChest", t);
            return false;
        }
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
     * when the chest is known at that point). Callers must only reach this when
     * {@link #hasChest(Object)} is true: a chest-less station is supposed to keep a null layout.
     *
     * @return true when the layout is non-null afterwards; false when the repair could not be
     *         performed.
     */
    public static boolean tryUpdateChest(Object gui) {
        if (gui == null || !resolve(gui.getClass())) {
            return false;
        }
        try {
            if (hasChestMethod != null && !Boolean.TRUE.equals(hasChestMethod.invoke(gui))) {
                return true;
            }
            updateChestMethod.invoke(gui);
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
