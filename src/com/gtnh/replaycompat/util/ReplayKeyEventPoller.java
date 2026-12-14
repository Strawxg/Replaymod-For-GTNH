package com.gtnh.replaycompat.util;

import com.replaymod.core.events.KeyBindingEventCallback;
import com.replaymod.lib.de.johni0702.minecraft.gui.element.ComposedGuiElement;
import com.replaymod.lib.de.johni0702.minecraft.gui.function.Focusable;
import com.replaymod.lib.de.johni0702.minecraft.gui.popup.AbstractGuiPopup;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;

/** Render thread only. Repair a missed RETURN notification, never synthesize a key press. */
final class ReplayKeyEventPoller {
    private static final String TAG = "[replaycompat] beta: replay key fallback ";
    private static Field screen, world, input, binding, count;
    private static Method overlay, visible, consume;
    private static Map<?, ?> bindings;
    private static boolean focusReady, focusFailed, fallbackFailed, logged, dispatching, firstTick;
    private static Object client;

    private ReplayKeyEventPoller() {}

    static void reset() {
        focusFailed = fallbackFailed = logged = false;
        bindings = null;
        firstTick = true;
        client = null;
    }

    private static Field field(Class<?> owner, String name, String srg) throws Exception {
        Field result;
        try {
            result = owner.getDeclaredField(name);
        } catch (NoSuchFieldException e) {
            result = owner.getDeclaredField(srg);
        }
        result.setAccessible(true);
        return result;
    }

    private static void resolveFocus() throws Exception {
        if (focusReady) return;
        Class<?> mc = Class.forName("net.minecraft.client.Minecraft");
        screen = field(mc, "currentScreen", "field_71462_r");
        world = field(mc, "theWorld", "field_71441_e");
        overlay = Class.forName("com.replaymod.replay.ReplayHandler").getMethod("getOverlay");
        Class<?> gui = Class.forName("com.replaymod.lib.de.johni0702.minecraft.gui.container.AbstractGuiOverlay");
        visible = gui.getMethod("isVisible");
        input = gui.getDeclaredField("userInputGuiScreen");
        input.setAccessible(true);
        focusReady = true;
    }

    private static void resolveBindings() throws Exception {
        if (bindings != null) return;
        Class<?> key = Class.forName("net.minecraft.client.settings.KeyBinding");
        count = field(key, "pressTime", "field_151474_i");
        try {
            consume = key.getMethod("isPressed");
        } catch (NoSuchMethodException e) {
            consume = key.getMethod("func_151468_f");
        }
        Class<?> core = Class.forName("com.replaymod.core.ReplayMod");
        Object registry = core.getMethod("getKeyBindingRegistry").invoke(core.getField("instance").get(null));
        binding = Class.forName("com.replaymod.core.KeyBindingRegistry$Binding").getField("keyBinding");
        bindings = (Map<?, ?>) registry.getClass().getMethod("getBindings").invoke(registry);
    }

    private static boolean editing(Object node, int depth) {
        if (depth > 48 || node instanceof AbstractGuiPopup) return true;
        if (node instanceof Focusable && ((Focusable<?>) node).isFocused()) return true;
        if (node instanceof ComposedGuiElement) {
            for (Object child : ((ComposedGuiElement<?>) node).getChildren()) {
                if (editing(child, depth + 1)) return true;
            }
        }
        return false;
    }

    private static boolean accepts(Object handler, boolean bridge) {
        if (handler == null || client == null || focusFailed) return false;
        try {
            resolveFocus();
            if (world.get(client) == null) return false;
            Object gui = overlay.invoke(handler);
            if (gui == null || !Boolean.TRUE.equals(visible.invoke(gui))) return false;
            Object current = screen.get(client);
            // Vanilla feeds onTick without a screen; only the fallback may consume it.
            if (current == null ? bridge : current != input.get(gui)) return false;
            return !editing(gui, 0);
        } catch (Throwable t) {
            focusFailed = true;
            System.out.println("[replaycompat] beta: replay input focus unavailable; blocking extra input: " + t);
            return false;
        }
    }

    static boolean allowBridgePress() {
        return accepts(ReplayGuiPolicy.bridgeSession(), true);
    }

    static void tick(Object minecraft) {
        // The bridge needs the client even with no registry or fallback disabled.
        client = minecraft;
        if (fallbackFailed || dispatching || focusFailed) return;
        Object handler = ReplayGuiPolicy.fallbackSession();
        if (handler == null) return;
        try {
            resolveBindings();
            boolean entering = firstTick;
            firstTick = false;
            boolean blocked = entering;
            for (Object entry : bindings.values()) {
                Object key = binding.get(entry);
                int queued = count.getInt(key);
                if (queued <= 0) continue;
                if (!blocked && accepts(handler, false)) {
                    dispatching = true;
                    KeyBindingEventCallback.EVENT.invoker().onKeybindingEvent();
                    if (!logged) {
                        logged = true;
                        System.out.println(TAG + "dispatched pending input");
                    }
                    return;
                }
                if (focusFailed) return;
                blocked = true;
                // Drop only ReplayMod's own stale clicks on entry or in a modal context.
                // Use normal consumption, never write pressTime or reset global bindings.
                while (queued-- > 0 && Boolean.TRUE.equals(consume.invoke(key))) { }
            }
        } catch (Throwable t) {
            fallbackFailed = true;
            System.out.println(TAG + "unavailable for this replay: " + t);
        } finally {
            dispatching = false;
        }
    }

}
