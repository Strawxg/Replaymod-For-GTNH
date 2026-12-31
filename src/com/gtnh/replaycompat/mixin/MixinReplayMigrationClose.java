package com.gtnh.replaycompat.mixin;

import java.io.IOException;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import com.gtnh.replaycompat.util.MigrationSession;
import com.replaymod.replaystudio.replay.ReplayFile;

/**
 * §123, 2026-12-31: a rejected opening handshake must not commit partial editor state.
 * Keep the original close callbacks and save every ordinary replay and successful copy normally.
 */
@Mixin(targets = "com.replaymod.replay.ReplayHandler", remap = false)
public abstract class MixinReplayMigrationClose {
    @Redirect(method = "endReplay", at = @At(value = "INVOKE",
            target = "Lcom/replaymod/replaystudio/replay/ReplayFile;save()V"), remap = false, require = 0)
    private void replaycompat$saveUnlessRejected(ReplayFile file) throws IOException {
        MigrationSession session = MigrationSession.forFile(file);
        if (session == null || !session.discardOpeningState()) file.save();
    }
}
