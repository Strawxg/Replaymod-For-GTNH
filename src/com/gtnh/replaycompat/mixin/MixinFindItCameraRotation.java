package com.gtnh.replaycompat.mixin;

import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.replaymod.replay.camera.CameraEntity;

import net.minecraft.client.entity.EntityClientPlayerMP;

/**
 * FindIt 1.4.8 replays recorded container locations against the current local player.
 * Skip only the view rotation, not response handling or highlighting. FindIt is optional.
 */
@Pseudo
@Mixin(targets = "com.gtnh.findit.util.ClientFinderHelperUtils", remap = false)
public abstract class MixinFindItCameraRotation {

    @Unique
    private static boolean replaycompat$findItLogged;

    @Inject(method = "rotateViewHelper(Lnet/minecraft/client/entity/EntityClientPlayerMP;Ljava/util/List;)V",
            at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void replaycompat$preserveCameraView(EntityClientPlayerMP player, List<?> positions,
            CallbackInfo ci) {
        try {
            if (player instanceof CameraEntity) {
                ci.cancel();
                if (!replaycompat$findItLogged) {
                    replaycompat$findItLogged = true;
                    System.out.println("[replaycompat] skipped FindIt rotation for Replay camera");
                }
            }
        } catch (Throwable ignored) {
            // An optional integration must never disrupt normal FindIt response handling.
        }
    }
}
