package com.gtnh.replaycompat.mixin;

import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.Mixin;

import com.replaymod.replay.camera.CameraEntity;

import net.minecraft.entity.Entity;

/**
 * Angelica dispatches both player-only and full entity shadows here without
 * checking CameraEntity.shouldRenderInPass. Skip the synthetic body before
 * lightmap/model setup, never the recorded player or the spectated entity.
 */
@Mixin(targets = "net.minecraft.client.renderer.entity.RenderManager", remap = false)
public abstract class MixinReplayCameraNoRender {

    private static boolean replaycompat$cameraSkipLogged;

    @Inject(method = { "func_147937_a(Lnet/minecraft/entity/Entity;F)Z",
            "renderEntitySimple(Lnet/minecraft/entity/Entity;F)Z" },
            at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void replaycompat$skipCameraRender(Entity entity, float partialTicks, CallbackInfoReturnable<Boolean> cir) {
        if (!(entity instanceof CameraEntity)) {
            return;
        }
        cir.setReturnValue(false);
        if (!replaycompat$cameraSkipLogged) {
            replaycompat$cameraSkipLogged = true;
            // Alpha diagnostic only: identify the first caller without a per-frame stack walk.
            StackTraceElement[] stack = new Throwable().getStackTrace();
            System.out.println("[replaycompat] A3-M skipped CameraEntity before RenderManager dispatch; caller="
                    + (stack.length > 2 ? stack[2].toString() : "unknown"));
        }
    }
}
