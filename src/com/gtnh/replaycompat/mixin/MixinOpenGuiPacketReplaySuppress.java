package com.gtnh.replaycompat.mixin;

import com.gtnh.replaycompat.util.ReplayGuiPolicy;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 2026-12-14: "Tried to open the toolbox radial UI without equipping a toolbox" disconnects
 * replay playback before displayGuiScreen. Skip the factory, returning the original null reply.
 * MUI2 2.3.97 is optional and absent from the compile classpath; only the client method is targeted.
 */
@Pseudo
@Mixin(targets = "com.cleanroommc.modularui.network.packets.OpenGuiPacket", remap = false)
public abstract class MixinOpenGuiPacketReplaySuppress {
    @Inject(method = "executeClient(Lnet/minecraft/client/network/NetHandlerPlayClient;)"
            + "Lcom/cleanroommc/modularui/network/IPacket;", at = @At("HEAD"),
            cancellable = true, remap = false, require = 0)
    private void replaycompat$suppressMuiOpen(CallbackInfoReturnable<Object> cir) {
        try {
            if (ReplayGuiPolicy.shouldSuppress("OpenGuiPacket")) {
                cir.setReturnValue(null);
            }
        } catch (Throwable ignored) {
            // Never break packet dispatch if the optional policy cannot load.
        }
    }
}
