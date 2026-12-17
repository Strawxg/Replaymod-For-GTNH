# Offline test only: real hooks and Mixin callbacks, stub Minecraft and replay lifecycle.
$ErrorActionPreference = 'Stop'
$repo = Split-Path $PSScriptRoot
$root = Split-Path $repo
$jdk = Join-Path $root 'jdk-8\jdk1.8.0_513\bin'
$jar = Join-Path $root 'replaymod-1.7.10-2.5.2.jar'
$src = Join-Path $repo 'src\com\gtnh\replaycompat'
$out = Join-Path $root ('__tmp\mui-policy-' + [guid]::NewGuid().ToString('N'))
New-Item -Type Directory -Path "$out\config" -Force | Out-Null
Write-Host "Isolated test output: $out"
$names = (Get-Content -Raw "$repo\overlay\mixins.replaycompat.json" | ConvertFrom-Json).client
foreach ($name in 'MixinReplayHandlerCloseGuiOnJump','MixinOpenGuiPacketReplaySuppress','MixinReopenGuiPacketReplaySuppress','MixinOpenGuiHandlerConnectingGuard') {
    if (@($names | Where-Object { $_ -ceq $name }).Count -ne 1) { throw "Registration: $name" }
}
@'
package net.minecraft.client;
public class Minecraft {
    public Object field_71441_e = new Object(), field_71462_r;
    public void func_147108_a(net.minecraft.client.gui.GuiScreen screen) { field_71462_r = screen; }
    public java.io.File field_71412_D = new java.io.File(System.getProperty("test.dir"));
    private static final Minecraft INSTANCE = new Minecraft();
    public static Minecraft func_71410_x() { return INSTANCE; }
}
'@ | Set-Content -Encoding ascii "$out\Minecraft.java"
@'
package net.minecraft.client.gui;
public class GuiScreen {}
'@ | Set-Content -Encoding ascii "$out\GuiScreen.java"
@'
package net.minecraft.client.gui.inventory;
public class GuiContainer extends net.minecraft.client.gui.GuiScreen {}
'@ | Set-Content -Encoding ascii "$out\GuiContainer.java"
@'
package com.replaymod.replay;
public class ReplayHandler {
    public final com.replaymod.lib.de.johni0702.minecraft.gui.container.AbstractGuiOverlay gui = new com.replaymod.lib.de.johni0702.minecraft.gui.container.AbstractGuiOverlay();
    public Object getOverlay() { return gui; }
    public static class Editor extends net.minecraft.client.gui.inventory.GuiContainer {}
}
'@ | Set-Content -Encoding ascii "$out\ReplayHandler.java"
@'
package com.replaymod.lib.de.johni0702.minecraft.gui.element;
public interface ComposedGuiElement<T> { java.util.Collection<Object> getChildren(); }
'@ | Set-Content -Encoding ascii "$out\ComposedGuiElement.java"
@'
package com.replaymod.lib.de.johni0702.minecraft.gui.container;
public class AbstractGuiOverlay implements com.replaymod.lib.de.johni0702.minecraft.gui.element.ComposedGuiElement<Object> {
    public Object userInputGuiScreen = new Object();
    public boolean visible = true;
    public boolean isVisible() { return visible; }
    public java.util.Collection<Object> nodes = new java.util.ArrayList<>();
    public java.util.Collection<Object> getChildren() { return nodes; }
}
'@ | Set-Content -Encoding ascii "$out\AbstractGuiOverlay.java"
@'
package net.minecraft.client.settings;
public class KeyBinding {
    public static int downs, ups, ticks;
    public static void func_74510_a(int key, boolean down) { if (down) downs++; else ups++; }
    public static void func_74507_a(int key) { ticks++; }
    public int field_151474_i;
    public boolean func_151468_f() { if(field_151474_i<=0) return false; field_151474_i--; return true; }
}
'@ | Set-Content -Encoding ascii "$out\KeyBinding.java"
@'
package me.eigenraven.lwjgl3ify.api;
public class InputEvents {
    public interface KeyboardListener { void onKeyEvent(InputEvents event); }
    public static KeyboardListener listener;
    public static void addKeyboardListener(KeyboardListener l) { listener = l; }
    public int lwjgl2KeyCode = 72;
    public String action;
    public InputEvents(String action) { this.action = action; }
}
'@ | Set-Content -Encoding ascii "$out\InputEvents.java"
@'
package com.gtnh.replaycompat.util;
public class ReplayMouseState { public static boolean lockedVisible = true; }
'@ | Set-Content -Encoding ascii "$out\ReplayMouseState.java"
@'
package com.replaymod.lib.de.johni0702.minecraft.gui.popup;
public class AbstractGuiPopup {}
'@ | Set-Content -Encoding ascii "$out\AbstractGuiPopup.java"
@'
package com.replaymod.core;
public class KeyBindingRegistry {
    public static class Binding { public net.minecraft.client.settings.KeyBinding keyBinding = new net.minecraft.client.settings.KeyBinding(); }
    public Binding b = new Binding();
    public java.util.Map<String,Binding> getBindings() { return java.util.Collections.singletonMap("test",b); }
}
'@ | Set-Content -Encoding ascii "$out\KeyBindingRegistry.java"
@'
package com.replaymod.core;
public class ReplayMod {
    public static ReplayMod instance = new ReplayMod();
    public KeyBindingRegistry registry = new KeyBindingRegistry();
    public KeyBindingRegistry getKeyBindingRegistry() { return registry; }
}
'@ | Set-Content -Encoding ascii "$out\ReplayMod.java"
@'
package com.gtnh.replaycompat.util;
import com.replaymod.replay.*;
import com.replaymod.core.events.KeyBindingEventCallback;
import com.replaymod.lib.de.johni0702.minecraft.gui.function.Focusable;
import com.replaymod.lib.de.johni0702.minecraft.gui.utils.EventRegistration;
import me.eigenraven.lwjgl3ify.api.InputEvents;
import net.minecraft.client.settings.KeyBinding;
import java.nio.file.*;
import java.util.*;
public class InputProbe {
    static int calls, actions;
    static void expect(boolean ok) { if (!ok) throw new AssertionError("calls="+calls+" actions="+actions); }
    static void bridge(boolean allowed) {
        expect(ReplayKeyEventPoller.allowBridgePress()==allowed);
        int downs=KeyBinding.downs, ticks=KeyBinding.ticks, ups=KeyBinding.ups;
        InputEvents.listener.onKeyEvent(new InputEvents("PRESSED"));
        InputEvents.listener.onKeyEvent(new InputEvents("RELEASED"));
        int n=allowed ? 1 : 0;
        expect(KeyBinding.downs==downs+n && KeyBinding.ticks==ticks+n && KeyBinding.ups==ups+1);
    }
    static void matrix(Path file, ReplayModReplay r) throws Exception {
        ReplayKeyBridge.ensureInstalled();
        expect(InputEvents.listener!=null);
        com.replaymod.core.ReplayMod core=com.replaymod.core.ReplayMod.instance;
        com.replaymod.core.KeyBindingRegistry registry=core.registry;
        Object focus=java.lang.reflect.Proxy.newProxyInstance(Focusable.class.getClassLoader(),new Class[]{Focusable.class},(p,m,a)->true);
        for(int mask=0;mask<8;mask++) {
            Files.write(file,Arrays.asList("enableReplayKeyEventFallback="+((mask&1)!=0),
                "suppressReplayContainerGuis="+((mask&2)!=0),"suppressModularUiGuis="+((mask&4)!=0)));
            ReplayHandler h=new ReplayHandler();
            net.minecraft.client.Minecraft mc=new net.minecraft.client.Minecraft();
            mc.field_71462_r=h.gui.userInputGuiScreen;
            ReplayGuiPolicy.prepare(h); r.current=h; bridge(false);
            ReplayKeyEventPoller.tick(mc); bridge(true);
            h.gui.nodes.add(focus); bridge(false); h.gui.nodes.clear();
            h.gui.nodes.add(new com.replaymod.lib.de.johni0702.minecraft.gui.popup.AbstractGuiPopup());
            bridge(false); h.gui.nodes.clear();
            mc.field_71462_r=new Object(); bridge(false); mc.field_71462_r=null; bridge(false);
            mc.field_71462_r=h.gui.userInputGuiScreen;
            h.gui.visible=false; bridge(false); h.gui.visible=true;
            r.current=new ReplayHandler(); bridge(false); r.current=null; bridge(false);
            // Registry unavailable: the bridge must still check focus independently.
            core.registry=null; ReplayGuiPolicy.prepare(h); r.current=h; ReplayKeyEventPoller.tick(mc);
            bridge(true); h.gui.nodes.add(focus); bridge(false); h.gui.nodes.clear(); core.registry=registry;
            h.gui.nodes.add(java.lang.reflect.Proxy.newProxyInstance(Focusable.class.getClassLoader(),new Class[]{Focusable.class},
                (p,m,a)->{throw new IllegalStateException("expected focus failure");}));
            bridge(false); h.gui.nodes.clear(); bridge(false);
            ReplayGuiPolicy.prepare(h); ReplayKeyEventPoller.tick(mc); bridge(true);
            r.current=null; bridge(false);
        }
        System.out.println("PASS: R2 8 configurations, listener -> forward, focus, popup, release, failure isolation and recovery");
    }
    public static void run(Path file, ReplayModReplay r) throws Exception {
        ReplayHandler h = new ReplayHandler();
        Object chest = new net.minecraft.client.gui.inventory.GuiContainer();
        net.minecraft.client.Minecraft mc = new net.minecraft.client.Minecraft();
        Files.write(file, Arrays.asList("suppressModularUiGuis=false"));
        ReplayGuiPolicy.prepare(h);
        expect(!JumpScreenCloser.shouldBlockOpen(chest));
        r.current = h;
        expect(JumpScreenCloser.shouldBlockOpen(chest) && !ReplayGuiPolicy.shouldSuppress("Open"));
        expect(!JumpScreenCloser.shouldBlockOpen(null) && !JumpScreenCloser.shouldBlockOpen(new ReplayHandler.Editor()));
        expect(!JumpScreenCloser.shouldBlockOpen(new net.minecraft.client.gui.GuiScreen()));
        net.minecraft.client.settings.KeyBinding k = com.replaymod.core.ReplayMod.instance.registry.b.keyBinding;
        EventRegistration<?> reg = EventRegistration.register(KeyBindingEventCallback.EVENT, () -> { calls++; while(k.func_151468_f()) actions++; });
        k.field_151474_i=3; ReplayKeyEventPoller.tick(mc);
        expect(k.field_151474_i==0 && calls==0 && !ReplayKeyEventPoller.allowBridgePress());
        k.field_151474_i++; ReplayKeyEventPoller.tick(mc);
        expect(mc.field_71462_r==null && k.field_151474_i==0 && calls==1 && actions==1);
        for(int i=0;i<1000;i++) ReplayKeyEventPoller.tick(mc);
        expect(calls==1 && actions==1);
        mc.field_71462_r=h.gui.userInputGuiScreen;
        expect(ReplayKeyEventPoller.allowBridgePress());
        h.gui.nodes.add(java.lang.reflect.Proxy.newProxyInstance(Focusable.class.getClassLoader(),new Class[]{Focusable.class},(p,m,a)->true));
        expect(!ReplayKeyEventPoller.allowBridgePress());
        k.field_151474_i++; ReplayKeyEventPoller.tick(mc); h.gui.nodes.clear();
        mc.field_71462_r=new Object(); k.field_151474_i++; ReplayKeyEventPoller.tick(mc);
        mc.field_71462_r=null; ReplayKeyEventPoller.tick(mc); expect(calls==1 && k.field_151474_i==0);
        k.field_151474_i++; KeyBindingEventCallback.EVENT.invoker().onKeybindingEvent(); ReplayKeyEventPoller.tick(mc);
        expect(calls==2 && actions==2);
        Files.write(file, Arrays.asList("suppressReplayContainerGuis=false"));
        ReplayGuiPolicy.prepare(h); ReplayKeyEventPoller.tick(mc);
        expect(!JumpScreenCloser.shouldBlockOpen(chest));
        mc.field_71462_r=h.gui.userInputGuiScreen;
        k.field_151474_i++; ReplayKeyEventPoller.tick(mc); expect(calls==3 && actions==3);
        h.gui.visible=false; k.field_151474_i++; ReplayKeyEventPoller.tick(mc);
        h.gui.visible=true; mc.field_71441_e=null; k.field_151474_i++; ReplayKeyEventPoller.tick(mc);
        mc.field_71441_e=new Object(); ReplayKeyEventPoller.tick(mc); expect(calls==3 && k.field_151474_i==0);
        Files.write(file, Arrays.asList("enableReplayKeyEventFallback=false"));
        ReplayGuiPolicy.prepare(h); expect(JumpScreenCloser.shouldBlockOpen(chest));
        k.field_151474_i++; ReplayKeyEventPoller.tick(mc); expect(calls==3 && k.field_151474_i==1);
        Files.write(file, Arrays.asList("suppressReplayContainerGuis=false","enableReplayKeyEventFallback=false"));
        ReplayGuiPolicy.prepare(h); expect(!JumpScreenCloser.shouldBlockOpen(chest) && ReplayGuiPolicy.shouldSuppress("Open"));
        ReplayKeyEventPoller.tick(mc); expect(calls==3 && k.field_151474_i==1);
        JumpScreenCloser.onJump(500); expect(JumpScreenCloser.shouldBlockOpen(chest));
        r.current=null; expect(!JumpScreenCloser.shouldBlockOpen(chest));
        reg.unregister();
        matrix(file,r);
        System.out.println("PASS: continuous before jump, exclusions, session exit, toggles, focused/foreign screens, real event, no duplicate");
    }
}
'@ | Set-Content -Encoding ascii "$out\InputProbe.java"
@'
package com.replaymod.replay;
public class ReplayModReplay {
    public static ReplayModReplay instance;
    public Object current;
    public boolean fail;
    public Object getReplayHandler() {
        if (fail) throw new IllegalStateException("test");
        return current;
    }
}
'@ | Set-Content -Encoding ascii "$out\ReplayModReplay.java"
@'
import com.gtnh.replaycompat.mixin.*;
import com.gtnh.replaycompat.util.SplitWarning;
import com.replaymod.replay.ReplayModReplay;
import org.spongepowered.asm.mixin.injection.callback.*;
import java.lang.reflect.Method;
import java.nio.file.*;
import java.util.*;
public class Probe {
    static final Object guard = new MixinOpenGuiHandlerConnectingGuard() {};
    static void fml(boolean expected) throws Exception {
        Method m = MixinOpenGuiHandlerConnectingGuard.class.getDeclaredMethod("replaycompat$guardOpenGui",
            io.netty.channel.ChannelHandlerContext.class, cpw.mods.fml.common.network.internal.FMLMessage.OpenGui.class,
            CallbackInfo.class);
        m.setAccessible(true);
        CallbackInfo cb = new CallbackInfo("channelRead0", true);
        m.invoke(guard, null, null, cb);
        if (cb.isCancelled()!=expected) throw new AssertionError("FML OpenGui cancellation="+expected);
    }
    static void fmlLifecycle(Path file, ReplayModReplay r) throws Exception {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.func_71410_x();
        mc.field_71441_e=null; fml(true);
        mc.field_71441_e=new Object(); fml(false);
        for (int mask=0;mask<8;mask++) {
            Files.write(file,Arrays.asList("enableReplayKeyEventFallback="+((mask&1)!=0),
                "suppressReplayContainerGuis="+((mask&2)!=0),"suppressModularUiGuis="+((mask&4)!=0)));
            Object session=prepare(); fml(false);
            r.current=session; fml(true); fml(true);
            r.current=new Object(); fml(false);
            r.current=null; fml(false);
        }
        r.current=prepare(); r.fail=true; fml(false);
        r.fail=false; fml(false);
        r.current=prepare(); fml(true);
        r.current=null; fml(false);
        System.out.println("PASS: FML OpenGui connect, normal world, 8 configurations, identity, exit, lookup failure and recovery");
    }
    static final Object open = new MixinOpenGuiPacketReplaySuppress() {};
    static final Object reopen = new MixinReopenGuiPacketReplaySuppress() {};
    static final Object[] packets = {open, reopen};
    static final String[] methods = {"replaycompat$suppressMuiOpen", "replaycompat$suppressMuiReopen"};
    static void call(Object target, String name, Class<?> type, Object info) throws Exception {
        Method m = target.getClass().getSuperclass().getDeclaredMethod(name, type);
        m.setAccessible(true);
        m.invoke(target, info);
    }
    static Object prepare() throws Exception {
        Object session = new MixinReplayHandlerCloseGuiOnJump() {};
        call(session, "replaycompat$prepareMuiPolicy", CallbackInfo.class, new CallbackInfo("init", false));
        return session;
    }
    static void check(boolean expected) throws Exception {
        for (int i=0;i<2;i++) {
            Object sentinel = new Object();
            CallbackInfoReturnable<Object> cb = new CallbackInfoReturnable<Object>("executeClient", true, sentinel);
            call(packets[i], methods[i], CallbackInfoReturnable.class, cb);
            if (cb.isCancelled()!=expected || cb.getReturnValue()!=(expected ? null : sentinel))
                throw new AssertionError(methods[i] + " expected cancellation=" + expected);
        }
    }
    public static void main(String[] args) throws Exception {
        Path file = Paths.get(System.getProperty("test.dir"), "config", "replaycompat.cfg");
        fml(false);
        check(false);
        Object first = prepare();
        check(false);
        ReplayModReplay r = ReplayModReplay.instance = new ReplayModReplay();
        check(false);
        r.current = first;
        for (int i=0;i<1000;i++) check(true);
        r.current = null; check(false);
        r.current = new Object(); check(false);
        Files.write(file, Arrays.asList("suppressModularUiGuis=false", "splitWarning.dontShowAgain=true"));
        r.current = prepare(); check(false);
        SplitWarning.setSuppressed(false);
        if (!Files.readAllLines(file).contains("suppressModularUiGuis=false")) throw new AssertionError("lost setting");
        Files.write(file, Arrays.asList("suppressModularUiGuis=true"));
        check(false);
        r.current = prepare(); check(true);
        r.fail = true; check(false);
        r.fail = false; check(false);
        r.current = prepare(); check(true);
        r.current = null; check(false);
        com.gtnh.replaycompat.util.InputProbe.run(file,r);
        fmlLifecycle(file,r);
        System.out.println("PASS: both hooks, null reply, lifecycle, config preservation, fail-open, recovery");
    }
}
'@ | Set-Content -Encoding ascii "$out\Probe.java"
$files = @("$src\util\NullWorldGuard.java", "$src\util\SplitWarning.java", "$src\util\ReplayGuiPolicy.java", "$src\util\JumpScreenCloser.java",
    "$src\mixin\MixinOpenGuiHandlerConnectingGuard.java",
    "$src\mixin\MixinReplayHandlerCloseGuiOnJump.java", "$src\mixin\MixinOpenGuiPacketReplaySuppress.java",
    "$src\mixin\MixinReopenGuiPacketReplaySuppress.java", "$src\util\ReplayKeyEventPoller.java",
    "$src\util\ReplayKeyBridge.java") + (Get-ChildItem "$out\*.java").FullName
$cp = "$jar;$root\rfg-devjar\build\rfg\recompiled_minecraft-1.7.10.jar;$repo\libs\netty-all-4.0.10.Final.jar"
& "$jdk\javac.exe" -proc:none -encoding UTF-8 -cp $cp -d $out @files
if ($LASTEXITCODE) { throw 'Probe compilation failed' }
& "$jdk\java.exe" "-Dtest.dir=$out" -cp "$out;$cp" Probe
if ($LASTEXITCODE) { throw 'Probe failed' }
