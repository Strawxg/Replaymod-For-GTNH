package com.gtnh.replaycompat.util;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Jump-GUI cleanup (validated as Alpha0.9 on 2026-11-29, shipped as beta1.4): close the container GUIs a replay jump leaves behind.
 *
 * <h3>Scope, as specified by the tester (2026-11-29 18:35)</h3>
 *
 * <ul>
 *   <li><b>Do not fight the GUI that is being opened right now.</b> The container the replay re-opens at
 *       the jump target may stay on screen - the player closes that one with ESC. (Alpha0.7 blocked those
 *       at {@code displayGuiScreen}; that is reverted, see {@code ALPHA-HANDOVER.md} §5c.)</li>
 *   <li><b>Do remove all older residue.</b> That is the original complaint: a machine GUI opened
 *       <i>before</i> the jump is still drawn afterwards, and it cannot be closed by touching
 *       {@code Minecraft.currentScreen} because it is not the current screen at all.</li>
 * </ul>
 *
 * <h3>Why the residue is a jGui wrapper, not a screen</h3>
 *
 * <p>Measured 2026-11-29: after a jump the console shows a freshly constructed container GUI
 * ({@code SmelteryGui}, {@code GUIChest}, ...) while {@code Minecraft.currentScreen} is {@code null} and the
 * GUI is clearly visible, and ESC clears it. The only thing in this stack that keeps drawing a screen that
 * is no longer current is jGui: our own input bridge ({@code MixinGuiScreenJGuiInputBridge}) wraps native
 * screens via {@code VanillaGuiScreen.wrap()}, and such a wrapper registers a
 * {@code GuiScreenEvent.DrawScreenEvent$Post} handler that keeps rendering after the screen stopped being
 * current. {@code VanillaGuiScreen.WRAPPERS} is the cache of exactly those wrappers.
 *
 * <h3>What this version does</h3>
 *
 * <p>A jump arms a guard (from {@code doJump} HEAD and again at RETURN, i.e. after the blocking "please
 * wait" burst). While armed, every jGui wrapper whose screen is a foreign {@code GuiContainer} and
 * <b>no longer the current screen</b> is unregistered and dropped from {@code WRAPPERS}; if a foreign
 * container from before the jump is still the current screen it is closed as well. The guard ends when the
 * replay moves past the jump target by {@link #GUARD_AFTER_TARGET_MS} (replay time, not wall clock) or after
 * {@link #HARD_CAP_MS}, whichever comes first - a "playback resumed" test is deliberately <b>not</b> used:
 * on 2026-11-29 18:28 it disarmed 7 s after the jump while the landing GUI was still arriving.
 *
 * <p>Nothing is ever closed or dropped outside the guard, and chat / ReplayMod's own screens / every
 * non-container dialog are never touched.
 */
public final class JumpScreenCloser {

    private static final String TAG = "[replaycompat] ";
    private static final String GUI_CHAT = "net.minecraft.client.gui.GuiChat";

    /** Only container screens are considered - ESC's menu, chat and dialogs are never touched. */
    private static final String GUI_CONTAINER = "net.minecraft.client.gui.inventory.GuiContainer";

    /** Keep watching until the replay time is this far past the jump target (replay time, not wall clock). */
    private static final int GUARD_AFTER_TARGET_MS = 5000;

    /** Safety net when the replay timestamp cannot be read. */
    private static final long HARD_CAP_MS = 60000L;

    /** Log at most this many purge/close lines per jump. */
    private static final int MAX_LOGGED = 10;

    private static volatile boolean armed;
    private static volatile long armedUntilMs;
    private static volatile long armedAtMs;
    private static volatile int jumpTargetMs = -1;

    private static int purged;
    private static int closed;
    private static int blocked;
    private static int logged;
    private static String lastTickScreen;
    private static String armedAt = "?";

    private static boolean resolved;
    private static Method getMinecraft;
    private static Field currentScreen;
    private static Method displayGuiScreen;
    private static Class<?> guiContainerClass;

    private static Field fReplayModInstance;
    private static Method mGetReplayHandler;
    private static Method mGetReplaySender;
    private static Method mGetReplaySpeed;
    private static Method mCurrentTimeStamp;
    private static Method mGetOverlay;
    private static Method mIsMouseVisible;
    private static Method mIsVisible;
    private static Field fWrappers;
    private static Field fEventHandler;
    private static Method mUnregister;

    private JumpScreenCloser() {
    }

    /** Called from the {@code doJump} hook (HEAD). */
    public static void onJump(int targetTime) {
        arm(targetTime, "doJump");
    }

    /** Called from the {@code doJump} hook (RETURN): the blocking burst is over, the landing screen comes now. */
    public static void onJumpReturned(int targetTime) {
        arm(targetTime, "doJump returned");
    }

    private static void arm(int targetTime, String source) {
        try {
            long now = System.currentTimeMillis();
            boolean rearm = armed;
            armed = true;
            armedAt = source;
            armedAtMs = now;
            armedUntilMs = now + HARD_CAP_MS;
            jumpTargetMs = targetTime;
            purged = 0;
            closed = 0;
            blocked = 0;
            logged = 0;
            lastTickScreen = null;
            if (!rearm) {
                System.out.println(TAG + "beta: jump guard armed at " + source + " (target " + targetTime
                        + " ms, closes what the jump left behind)");
            }
            // Drop the wrappers of whatever was open before the jump right away: those are exactly the
            // "still drawn but not the current screen" ghosts the player reports.
            purgeForeignWrappers(null, "left over from before the jump");
        } catch (Throwable ignored) {
            // never break a jump
        }
    }

    /**
     * Called from the {@code Minecraft#displayGuiScreen} ({@code func_147108_a}) hook while the guard is
     * armed: refuse to put a foreign container on screen at all.
     *
     * <p>Alpha0.9 (tester decision 2026-11-29 18:40, option A): a jump should leave the screen <b>clean</b>,
     * so the container the replay re-opens at the landing point is refused too - the player does not have to
     * press ESC after every jump. Closing it later would not be enough: on 2026-11-29 18:15 the whole
     * lifetime of that screen fell between two {@code runTick} calls (the client thread spent ~8 s in one
     * frame), so a tick-based close never sees it. {@code displayGuiScreen} is the one call that is always
     * executed, no matter how long the frame is.
     *
     * @param screen the screen about to be displayed (may be null when closing)
     * @return true when the call must be cancelled
     */
    public static boolean shouldBlockOpen(Object screen) {
        try {
            if (screen == null || (!armed && !ReplayGuiPolicy.containerSession())) return false;
            // Continuous playback may never have armed the jump guard or run its resolver.
            if (!resolve() || replayHandler() == null || !isForeignContainer(screen)) {
                return false;
            }
            if (!armed) {
                purgeWrapper(screen, "continuous playback");
                purgeForeignWrappers(screen, "stale during playback");
                ReplayGuiPolicy.blocked(screen);
                return true;
            }
            long dt = System.currentTimeMillis() - armedAtMs;
            String name = screen.getClass().getName();
            blocked++;
            if (logged++ < MAX_LOGGED) {
                System.out.println(TAG + "beta: blocked opening " + name + " after a replay jump (t+"
                        + dt + " ms, #" + blocked + ")");
            }
            purgeWrapper(screen, "blocked before it appeared");
            purgeForeignWrappers(screen, "stale while blocking");
            return true;
        } catch (Throwable ignored) {
            return false; // never break a normal GUI open
        }
    }

    /** Called once per client tick, from the existing replay-mouse tick hook in {@code Minecraft.runTick}. */
    public static void tick() {
        if (!armed) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now > armedUntilMs) {
            disarm("hard cap reached");
            return;
        }
        try {
            if (!resolve() || replayHandler() == null) {
                disarm("reflection unavailable");
                return;
            }
            int replayNow = replayTime();
            if (jumpTargetMs >= 0 && replayNow >= 0 && replayNow > jumpTargetMs + GUARD_AFTER_TARGET_MS) {
                purgeForeignWrappers(null, "final pass");
                disarm("replay moved past the jump target (" + replayNow + " > "
                        + (jumpTargetMs + GUARD_AFTER_TARGET_MS) + ")");
                return;
            }
            Object mc = getMinecraft.invoke(null);
            if (mc == null) {
                return;
            }
            Object screen = currentScreen.get(mc);
            purgeForeignWrappers(screen, "stale wrapper");
            if (isForeignContainer(screen)) {
                // A container from before the jump can still be the current screen when the overlay did not
                // take it over; close it. Screens that appear *after* the jump are left alone on purpose.
                displayGuiScreen.invoke(mc, new Object[]{null});
                closed++;
                if (logged++ < MAX_LOGGED) {
                    System.out.println(TAG + "beta: closed " + screen.getClass().getName()
                            + " (was on screen before the jump)");
                }
            }
            if (logged < MAX_LOGGED && replayNow >= 0) {
                String state = (screen == null ? "null" : screen.getClass().getName());
                if (!state.equals(lastTickScreen)) { // log state changes only: one line per jump, not one per tick
                    lastTickScreen = state;
                    logged++;
                    System.out.println(TAG + "beta: t+" + (now - armedAtMs) + " ms replay=" + replayNow
                            + " currentScreen=" + state + " wrappers{" + describeWrappers(screen) + "}");
                }
            }
        } catch (Throwable t) {
            disarm("error " + t);
        }
    }

    private static void disarm(String why) {
        if (!armed) {
            return;
        }
        armed = false;
        armedUntilMs = 0;
        try {
            System.out.println(TAG + "beta: jump guard disarmed (" + why + ", purged " + purged
                    + ", closed " + closed + ")");
        } catch (Throwable ignored) {
            // logging must never escape
        }
    }

    // ------------------------------------------------------------------------ replay state

    private static Object replayHandler() {
        try {
            if (fReplayModInstance == null || mGetReplayHandler == null) {
                return null;
            }
            Object mod = fReplayModInstance.get(null);
            return mod == null ? null : mGetReplayHandler.invoke(mod);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static Object replaySender() {
        try {
            Object handler = replayHandler();
            return handler == null || mGetReplaySender == null ? null : mGetReplaySender.invoke(handler);
        } catch (Throwable ignored) {
            return null;
        }
    }

    /** Replay speed, or 0 when unknown. */
    private static double playbackSpeed() {
        try {
            Object sender = replaySender();
            if (sender == null || mGetReplaySpeed == null) {
                return 0;
            }
            Object speed = mGetReplaySpeed.invoke(sender);
            return speed instanceof Number ? ((Number) speed).doubleValue() : 0;
        } catch (Throwable ignored) {
            return 0;
        }
    }

    /** Current replay timestamp, or -1 when unknown. */
    private static int replayTime() {
        try {
            Object sender = replaySender();
            if (sender == null || mCurrentTimeStamp == null) {
                return -1;
            }
            Object ts = mCurrentTimeStamp.invoke(sender);
            return ts instanceof Number ? ((Number) ts).intValue() : -1;
        } catch (Throwable ignored) {
            return -1;
        }
    }

    // ------------------------------------------------------------------------ wrappers

    /** A container screen that is neither ReplayMod's own nor the chat screen. */
    private static boolean isForeignContainer(Object screen) {
        if (screen == null) {
            return false;
        }
        String name = screen.getClass().getName();
        if (name.startsWith("com.replaymod.") || GUI_CHAT.equals(name)) {
            return false;
        }
        return guiContainerClass != null && guiContainerClass.isInstance(screen);
    }

    @SuppressWarnings("unchecked")
    private static Map<Object, Object> wrapperMap() {
        try {
            Object map = fWrappers == null ? null : fWrappers.get(null);
            return map instanceof Map ? (Map<Object, Object>) map : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    /** Drops every wrapper of a foreign container that is not {@code current}. */
    private static void purgeForeignWrappers(Object current, String why) {
        Map<Object, Object> map = wrapperMap();
        if (map == null || map.isEmpty()) {
            return;
        }
        List<Object> keys = new ArrayList<Object>(map.keySet());
        for (Object key : keys) {
            if (key != current && isForeignContainer(key)) {
                purgeWrapper(key, why);
            }
        }
    }

    private static boolean purgeWrapper(Object screen, String why) {
        Map<Object, Object> map = wrapperMap();
        if (map == null || screen == null) {
            return false;
        }
        Object wrapper;
        try {
            wrapper = map.get(screen);
            if (wrapper == null) {
                return false;
            }
            Object handler = fEventHandler == null ? null : fEventHandler.get(wrapper);
            if (handler != null && mUnregister != null) {
                mUnregister.invoke(handler); // stop the DrawScreenEvent handler that keeps painting it
            }
            map.remove(screen);
        } catch (Throwable ignored) {
            return false;
        }
        if (!armed) return true;
        purged++;
        if (logged++ < MAX_LOGGED) {
            System.out.println(TAG + "beta: purged the jGui wrapper of " + screen.getClass().getName()
                    + " (" + why + ", t+" + (System.currentTimeMillis() - armedAtMs) + " ms)");
        }
        return true;
    }

    private static String describeWrappers(Object current) {
        Map<Object, Object> map = wrapperMap();
        if (map == null) {
            return "unavailable";
        }
        StringBuilder sb = new StringBuilder("size=" + map.size() + " [");
        int n = 0;
        for (Object key : map.keySet()) {
            if (n++ >= 5) {
                sb.append(", ...");
                break;
            }
            if (sb.charAt(sb.length() - 1) != '[') {
                sb.append(", ");
            }
            sb.append(key == null ? "null" : key.getClass().getName());
        }
        sb.append("] containsCurrent=").append(current != null && map.containsKey(current));
        return sb.toString();
    }

    // ------------------------------------------------------------------------ reflection

    private static boolean resolve() {
        if (resolved) {
            return getMinecraft != null && currentScreen != null && displayGuiScreen != null;
        }
        resolved = true;
        try {
            Class<?> mcClass = Class.forName("net.minecraft.client.Minecraft");
            Class<?> guiScreen = Class.forName("net.minecraft.client.gui.GuiScreen");
            try {
                guiContainerClass = Class.forName(GUI_CONTAINER);
            } catch (Throwable ignored) {
                guiContainerClass = null;
            }

            // NOTE: the runtime (SRG) name of Minecraft#displayGuiScreen in 1.7.10 is func_147108_a.
            for (String n : new String[]{"getMinecraft", "func_71410_x"}) {
                try {
                    getMinecraft = mcClass.getMethod(n);
                    break;
                } catch (NoSuchMethodException ignored) {
                    // next spelling
                }
            }
            if (getMinecraft == null) {
                for (Method m : mcClass.getDeclaredMethods()) {
                    if (java.lang.reflect.Modifier.isStatic(m.getModifiers())
                            && m.getParameterTypes().length == 0 && m.getReturnType() == mcClass) {
                        m.setAccessible(true);
                        getMinecraft = m;
                        break;
                    }
                }
            }

            try {
                currentScreen = NullWorldGuard.findField(mcClass, "currentScreen", "field_71462_r");
            } catch (NoSuchFieldException ignored) {
                currentScreen = null;
            }
            if (currentScreen == null) {
                for (Class<?> c = mcClass; c != null && currentScreen == null; c = c.getSuperclass()) {
                    for (Field f : c.getDeclaredFields()) {
                        if (f.getType() == guiScreen) {
                            f.setAccessible(true);
                            currentScreen = f;
                            break;
                        }
                    }
                }
            }

            for (String n : new String[]{"displayGuiScreen", "func_147108_a", "func_71403_a"}) {
                try {
                    displayGuiScreen = mcClass.getMethod(n, guiScreen);
                    break;
                } catch (NoSuchMethodException ignored) {
                    // next spelling
                }
            }
            if (displayGuiScreen == null) {
                for (Method m : mcClass.getDeclaredMethods()) {
                    Class<?>[] p = m.getParameterTypes();
                    if (p.length == 1 && m.getReturnType() == void.class && p[0].isAssignableFrom(guiScreen)) {
                        m.setAccessible(true);
                        displayGuiScreen = m;
                        break;
                    }
                }
            }

            try {
                Class<?> replayModReplay = Class.forName("com.replaymod.replay.ReplayModReplay");
                fReplayModInstance = replayModReplay.getField("instance");
                mGetReplayHandler = replayModReplay.getMethod("getReplayHandler");
                Class<?> handler = Class.forName("com.replaymod.replay.ReplayHandler");
                mGetReplaySender = handler.getMethod("getReplaySender");
                mGetOverlay = handler.getMethod("getOverlay");
                Class<?> sender = Class.forName("com.replaymod.replay.ReplaySender");
                // ReplaySender#paused() reports the *game timer*, not the replay speed - never use it here.
                mGetReplaySpeed = sender.getMethod("getReplaySpeed");
                mCurrentTimeStamp = sender.getMethod("currentTimeStamp");
                Class<?> overlay = Class.forName(
                        "com.replaymod.lib.de.johni0702.minecraft.gui.container.AbstractGuiOverlay");
                mIsMouseVisible = overlay.getMethod("isMouseVisible");
                mIsVisible = overlay.getMethod("isVisible");
            } catch (Throwable ignored) {
                // replay state stays unknown: the hard cap takes over
            }
            try {
                Class<?> vanilla = Class.forName(
                        "com.replaymod.lib.de.johni0702.minecraft.gui.container.VanillaGuiScreen");
                fWrappers = vanilla.getDeclaredField("WRAPPERS");
                fWrappers.setAccessible(true);
                fEventHandler = vanilla.getDeclaredField("eventHandler");
                fEventHandler.setAccessible(true);
                mUnregister = Class.forName(
                        "com.replaymod.lib.de.johni0702.minecraft.gui.utils.EventRegistrations")
                        .getMethod("unregister");
            } catch (Throwable ignored) {
                fWrappers = null;
                fEventHandler = null;
                mUnregister = null;
            }
        } catch (Throwable t) {
            getMinecraft = null;
            currentScreen = null;
            displayGuiScreen = null;
            try {
                System.out.println(TAG + "beta: jump close unavailable: " + t);
            } catch (Throwable ignored) {
                // logging must never escape
            }
        }
        try {
            System.out.println(TAG + "beta: resolved getMinecraft=" + nameOf(getMinecraft)
                    + " currentScreen=" + nameOf(currentScreen)
                    + " displayGuiScreen=" + nameOf(displayGuiScreen)
                    + " replayTime=" + (mCurrentTimeStamp != null)
                    + " wrappers=" + (fWrappers != null));
        } catch (Throwable ignored) {
            // diagnostics must never escape
        }
        return getMinecraft != null && currentScreen != null && displayGuiScreen != null;
    }

    private static String nameOf(Method m) {
        return m == null ? "null" : m.getName();
    }

    private static String nameOf(Field f) {
        return f == null ? "null" : f.getName();
    }
}
