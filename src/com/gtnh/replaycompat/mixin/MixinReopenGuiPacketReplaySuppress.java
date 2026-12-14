package com.gtnh.replaycompat.mixin;

import com.gtnh.replaycompat.util.ReplayGuiPolicy;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 2026-12-14: MUI2 2.3.97 ModularNetworkSide.reopen dereferences getContainer() even for an
 * unknown network id. A suppressed open never registered that id. Mirror the original null reply
 * only during replay. Use a string target because MUI2 is not a build dependency.
 */
@Pseudo
@Mixin(targets = "com.cleanroommc.modularui.network.packets.ReopenGuiPacket", remap = false)
public abstract class MixinReopenGuiPacketReplaySuppress {
    @Inject(method = "executeClient(Lnet/minecraft/client/network/NetHandlerPlayClient;)"
            + "Lcom/cleanroommc/modularui/network/IPacket;", at = @At("HEAD"),
            cancellable = true, remap = false, require = 0)
    private void replaycompat$suppressMuiReopen(CallbackInfoReturnable<Object> cir) {
        try {
            if (ReplayGuiPolicy.shouldSuppress("ReopenGuiPacket")) {
                cir.setReturnValue(null);
            }
        } catch (Throwable ignored) {
            // Never break packet dispatch if the optional policy cannot load.
        }
    }
}
