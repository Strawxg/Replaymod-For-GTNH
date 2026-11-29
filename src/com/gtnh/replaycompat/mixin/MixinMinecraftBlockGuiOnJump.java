package com.gtnh.replaycompat.mixin;

import com.gtnh.replaycompat.util.JumpScreenCloser;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Alpha0.9: refuses to <b>display</b> a foreign container GUI while a replay jump is being cleaned up.
 *
 * <h3>Why hooking here instead of closing later</h3>
 *
 * <p>The 2026-11-29 18:15 test showed that a tick-based close can never be reliable: after the jump the
 * client thread spent ~8 s inside a single frame (terrain reload), and the re-opened IronChest screen lived
 * entirely <b>between two ticks</b> - displayed at 18:15:38, closed again at 18:15:40, while the next
 * {@code runTick} HEAD only ran at 18:15:46. {@code Minecraft#displayGuiScreen} ({@code func_147108_a}) is the
 * one call every GUI has to pass through, no matter how long the frame is, so the guard lives there.
 *
 * <p>Blocking also prevents the jGui wrapper that otherwise stays behind: our own input bridge wraps screens
 * via {@code VanillaGuiScreen.wrap()}, and such a wrapper keeps rendering its screen tree after the screen
 * stopped being {@code currentScreen} (measured: GUI visible while {@code currentScreen=null}).
 *
 * <p>Tester decision 2026-11-29 18:40 (option A): the screen should be clean right after a jump, so the
 * landing container is refused as well; the guard still ends as soon as the replay time moves past the jump
 * target (see {@link JumpScreenCloser}), so recorded GUIs later in the replay are shown normally.
 *
 * <p>{@code remap = false} (this project has no refmap; the runtime name is the SRG one), {@code require = 0}
 * (a soft patch - if upstream changes the signature this mixin silently does nothing).
 */
@Mixin(Minecraft.class)
public abstract class MixinMinecraftBlockGuiOnJump {

    @Inject(method = "func_147108_a", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void replaycompat$blockForeignGuiAfterJump(GuiScreen screen, CallbackInfo ci) {
        try {
            if (JumpScreenCloser.shouldBlockOpen(screen)) {
                ci.cancel();
            }
        } catch (Throwable ignored) {
            // never break a normal GUI open
        }
    }
}
