package com.gtnh.replaycompat.mixin;

import com.gtnh.replaycompat.util.JumpScreenCloser;
import com.gtnh.replaycompat.util.ReplayGuiPolicy;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Alpha0.5: whenever the replay jumps (timeline click, marker jump, key binding), close a foreign GUI that
 * the jump re-opens, so the timeline is visible again.
 *
 * <p>Hooked at {@code ReplayHandler#doJump(int, boolean)} - the single method every jump goes through
 * ({@code GuiReplayOverlay} calls it from its timeline {@code onClick}).
 *
 * <h3>Why two injection points (Alpha0.5)</h3>
 *
 * <p>A big jump spends ~3 s <b>inside</b> this method (the "please wait" burst: {@code sendPacketsTill} plus
 * a synchronous render/swap loop), and the GUI the jump lands in is opened <b>after</b> it returns - the
 * 2026-11-29 log shows the container arriving ~2 s after the first tick that could run again. A window
 * armed only at HEAD therefore starts too early; the RETURN hook re-arms it at the point where the real
 * work is over. See {@link JumpScreenCloser} for the full evidence chain.
 *
 * <p>{@code remap = false}: ReplayMod's own class, nothing to remap. {@code require = 0}: a soft patch -
 * if upstream renames the method this mixin silently does nothing.
 */
@Mixin(targets = "com.replaymod.replay.ReplayHandler", remap = false)
public abstract class MixinReplayHandlerCloseGuiOnJump {

    // Load settings once per new replay, never on a packet, tick or timeline jump.
    @Inject(method = "<init>", at = @At("RETURN"), remap = false, require = 0)
    private void replaycompat$prepareMuiPolicy(CallbackInfo ci) {
        try {
            ReplayGuiPolicy.prepare(this);
        } catch (Throwable ignored) {
            // A missing policy must not prevent opening a replay.
        }
    }

    @Inject(method = "doJump", at = @At("HEAD"), remap = false, require = 0)
    private void replaycompat$closeGuiOnJump(int targetTime, boolean retainCameraPosition, CallbackInfo ci) {
        try {
            JumpScreenCloser.onJump(targetTime);
        } catch (Throwable ignored) {
            // never break a jump
        }
    }

    /**
     * Re-arms the close window once {@code doJump} has finished. This is the injection that makes the
     * feature work: at HEAD the jump has not happened yet, and by the time the GUI appears the tick-based
     * 60-tick window of Alpha0.4 had already burned down during the post-stall tick catch-up.
     */
    @Inject(method = "doJump", at = @At("RETURN"), remap = false, require = 0)
    private void replaycompat$rearmGuiCloseAfterJump(int targetTime, boolean retainCameraPosition,
            CallbackInfo ci) {
        try {
            JumpScreenCloser.onJumpReturned(targetTime);
        } catch (Throwable ignored) {
            // never break a jump
        }
    }
}
