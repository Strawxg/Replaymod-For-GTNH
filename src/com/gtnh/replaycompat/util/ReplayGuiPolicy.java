package com.gtnh.replaycompat.util;

import java.lang.ref.WeakReference;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Properties;

/** Shared session identity, independent feature switches. Never retain the replay world. */
public final class ReplayGuiPolicy {
    private static final String KEY = "suppressModularUiGuis";
    private static final String TAG = "[replaycompat] beta: replay GUI suppression ";
    private static volatile Field instance;
    private static volatile Method getHandler;
    private static WeakReference<Object> prepared;
    private static boolean logged, fmlOpenLogged;
    private static boolean mui, containers, keys, containerLogged;

    private ReplayGuiPolicy() {
    }

    /** The module publishes its handler only AFTER the constructor returns. Bind by identity here. */
    public static synchronized void prepare(Object handler) {
        prepared = null;
        logged = false;
        fmlOpenLogged = false;
        containerLogged = false;
        Properties config = new Properties();
        try {
            config = SplitWarning.load();
        } catch (RuntimeException e) {
            System.out.println(TAG + "config unavailable; using true: " + e);
        }
        mui = enabled(config, KEY);
        containers = enabled(config, "suppressReplayContainerGuis");
        keys = enabled(config, "enableReplayKeyEventFallback");
        ReplayKeyEventPoller.reset();
        System.out.println("[replaycompat] beta: replay containers=" + containers + " key fallback=" + keys);
        if (!mui) {
            System.out.println(TAG + "disabled by config");
        }
        try {
            if (getHandler == null) {
                Class<?> module = Class.forName("com.replaymod.replay.ReplayModReplay");
                instance = module.getField("instance");
                getHandler = module.getMethod("getReplayHandler");
            }
            prepared = new WeakReference<Object>(handler);
        } catch (Throwable t) {
            System.out.println(TAG + "unavailable; passing packets through: " + t);
        }
    }

    private static boolean enabled(Properties config, String key) {
        return !"false".equalsIgnoreCase(config.getProperty(key, "true").trim());
    }

    public static synchronized boolean shouldSuppress(String packet) {
        if (!mui || current() == null) return false;
        if (!logged) {
            logged = true;
            System.out.println(TAG + "active (first=" + packet + ")");
        }
        return true;
    }

    /** A stale tile can crash the GUI constructor before screen suppression runs. Not a display option. */
    public static synchronized boolean shouldBlockFmlOpenGui() {
        if (current() == null) return false;
        if (!fmlOpenLogged) {
            fmlOpenLogged = true;
            System.out.println("[replaycompat] blocked replay FML OpenGui before container construction");
        }
        return true;
    }

    static synchronized Object bridgeSession() {
        return current();
    }

    static synchronized Object fallbackSession() {
        return keys ? current() : null;
    }

    static synchronized boolean containerSession() {
        return containers && current() != null;
    }

    static synchronized void blocked(Object screen) {
        if (!containerLogged) {
            containerLogged = true;
            System.out.println("[replaycompat] beta: blocked replay container " + screen.getClass().getName());
        }
    }

    /** Fail open: neither a previous session nor an unknown handler authorizes cancellation. */
    private static Object current() {
        Object expected = prepared == null ? null : prepared.get();
        if (expected == null) {
            return null;
        }
        try {
            Object module = instance.get(null);
            return module != null && getHandler.invoke(module) == expected ? expected : null;
        } catch (Throwable t) {
            prepared = null;
            System.out.println(TAG + "lookup failed; passing packets through: " + t);
            return null;
        }
    }
}
