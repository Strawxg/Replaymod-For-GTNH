package com.gtnh.replaycompat.mixin;

import com.gtnh.replaycompat.util.HardwareControl;

import com.replaymod.lib.de.johni0702.minecraft.gui.element.GuiTextField;
import com.replaymod.render.gui.GuiRenderSettings;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 2026-12-21, section 105: "libx264 -preset ultrafast" is the only default MP4 path.
 * Attach to the optional ReplayMod popup by name. Keep the arguments editable when off
 * and keep the preview out of save(true) and save(false), including the render queue.
 */
@Mixin(targets = "com.replaymod.render.gui.GuiRenderSettings", remap = false)
public abstract class MixinGuiRenderAcceleration {
    @Unique
    private HardwareControl replaycompat$hardware;

    @Inject(method = "open", at = @At("RETURN"), require = 0, remap = false)
    private void replaycompat$openAcceleration(CallbackInfo ci) {
        try {
            if (replaycompat$hardware == null) {
                replaycompat$hardware = new HardwareControl((GuiRenderSettings) (Object) this);
            }
            replaycompat$hardware.opened();
        } catch (Throwable error) {
            System.out.println("[replaycompat] alpha: hardware export settings unavailable " + error);
        }
    }

    @Inject(method = {"updateInputs", "load"}, at = @At("RETURN"), require = 0, remap = false)
    private void replaycompat$refreshAcceleration(CallbackInfo ci) {
        try {
            if (replaycompat$hardware != null) {
                replaycompat$hardware.refresh();
            }
        } catch (Throwable ignored) {
            // Partial UI initialization must not prevent opening the original settings.
        }
    }

    @Redirect(method = "save", at = @At(value = "INVOKE", ordinal = 1,
            target = "Lcom/replaymod/lib/de/johni0702/minecraft/gui/element/GuiTextField;getText()Ljava/lang/String;"),
            require = 0, remap = false)
    private String replaycompat$saveOriginalArguments(GuiTextField field) {
        String text = field.getText();
        try {
            return replaycompat$hardware == null ? text : replaycompat$hardware.original(text);
        } catch (Throwable ignored) {
            return text;
        }
    }

    @Inject(method = "close", at = @At("HEAD"), require = 0, remap = false)
    private void replaycompat$closeAcceleration(CallbackInfo ci) {
        try {
            if (replaycompat$hardware != null) {
                replaycompat$hardware.closed();
            }
        } catch (Throwable ignored) {
            // Let ReplayMod close normally.
        }
    }
}
