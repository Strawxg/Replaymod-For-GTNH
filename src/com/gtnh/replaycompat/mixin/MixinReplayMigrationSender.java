package com.gtnh.replaycompat.mixin;

import io.netty.channel.ChannelHandlerContext;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.gtnh.replaycompat.util.MigrationPlan;
import com.gtnh.replaycompat.util.MigrationSession;
import com.replaymod.replaystudio.replay.ReplayFile;

/**
 * §123, 2026-12-31: "Unexpected packet during modded negotiation" after a rejected replay.
 * Both seek and async playback enter the same sender. Only its opted-in file gets a new ModList;
 * recorded mappings, restrictions, ordinary network connections and the archive remain untouched.
 */
@Mixin(targets = "com.replaymod.replay.FullReplaySender", remap = false)
public abstract class MixinReplayMigrationSender {
    @Shadow protected ReplayFile replayFile;

    @ModifyVariable(method = "deserializePacket", at = @At("HEAD"), argsOnly = true, index = 1,
            remap = false, require = 0)
    private byte[] replaycompat$adaptModList(byte[] bytes) {
        MigrationSession session = MigrationSession.forFile(replayFile);
        return session == null ? bytes : session.adapt(bytes);
    }

    @Inject(method = "channelRead", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void replaycompat$filterPackets(ChannelHandlerContext context, Object packet, CallbackInfo ci) {
        MigrationSession session = MigrationSession.forFile(replayFile);
        if (session == null) return;
        if (session.failed() || (packet instanceof byte[] && session.skipLegacyConfig((byte[]) packet))) ci.cancel();
    }

    @Inject(method = "channelRead", at = @At("RETURN"), remap = false, require = 0)
    private void replaycompat$checkChannel(ChannelHandlerContext context, Object packet, CallbackInfo ci) {
        MigrationSession session = MigrationSession.forFile(replayFile);
        if (session == null || !(packet instanceof byte[]) || context == null) return;
        byte[] raw = (byte[]) packet;
        if (raw.length > 0 && raw[0] == 1 && context.channel().isOpen()) {
            session.joined();
        } else if (MigrationPlan.handshakeType(raw) >= 0 && !context.channel().isOpen()) {
            session.reject("FML closed the replay channel");
        }
    }
}
