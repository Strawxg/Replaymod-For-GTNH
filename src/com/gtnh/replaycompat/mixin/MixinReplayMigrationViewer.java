package com.gtnh.replaycompat.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.gtnh.replaycompat.util.MigrationPopup;
import com.replaymod.replay.gui.screen.GuiReplayViewer;

/**
 * §123, 2026-12-31: "Rejecting connection SERVER" leaves the opening screen active.
 * Intercept single-file playback before loading is latched. The anonymous action has no Java source name.
 */
@Mixin(targets = "com.replaymod.replay.gui.screen.GuiReplayViewer$1", remap = false)
public abstract class MixinReplayMigrationViewer {
    @Shadow @Final private GuiReplayViewer this$0;
    @Shadow private boolean loading;

    @Inject(method = "run", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void replaycompat$checkMigration(CallbackInfo ci) {
        try {
            if (!loading && MigrationPopup.intercept(this$0)) ci.cancel();
        } catch (Exception | LinkageError failure) {
            System.err.println("[replaycompat] alpha: could not check replay: " + failure);
            ci.cancel();
        }
    }
}
