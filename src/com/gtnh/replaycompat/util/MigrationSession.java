package com.gtnh.replaycompat.util;

import java.io.IOException;
import java.lang.ref.WeakReference;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicBoolean;

import com.replaymod.core.ReplayMod;
import com.replaymod.replay.ReplayHandler;
import com.replaymod.replay.ReplayModReplay;
import com.replaymod.replay.gui.screen.GuiReplayViewer;
import com.replaymod.replaystudio.replay.ReplayFile;

/** Only the explicitly opened copy can use packet adaptations. Never change Forge's network registry. */
public final class MigrationSession {
    private static volatile MigrationSession active;
    private final WeakReference<ReplayFile> file;
    private final MigrationPlan plan;
    private final AtomicBoolean failed = new AtomicBoolean();
    private volatile boolean joined;

    private MigrationSession(ReplayFile copy, MigrationPlan plan) {
        this.file = new WeakReference<>(copy);
        this.plan = plan;
    }

    static void open(ReplayModReplay mod, Path copy, MigrationPlan plan) throws IOException {
        if (!plan.isCopy(copy) || mod.getReplayHandler() != null) throw new IOException("invalid migration target");
        ReplayFile file = ReplayMod.instance.openReplay(copy);
        MigrationSession session = new MigrationSession(file, plan);
        // The sender can start before startReplay publishes the new handler.
        active = session;
        try {
            System.out.println("[replaycompat] alpha: opening " + copy.getFileName() + ", version pairs=" + plan.changes());
            mod.startReplay(file, false, true);
        } catch (IOException | RuntimeException | LinkageError e) {
            active = null;
            file.close();
            throw e;
        }
    }

    public static MigrationSession forFile(ReplayFile file) {
        MigrationSession session = active;
        return session != null && file != null && session.file.get() == file ? session : null;
    }

    public byte[] adapt(byte[] packet) {
        if (MigrationPlan.handshakeType(packet) != 2) return packet;
        byte[] replacement = plan.adapt(packet);
        if (replacement == packet) {
            reject("unexpected mod list");
        } else {
            System.out.println("[replaycompat] alpha: using compatible replay mod list");
        }
        return replacement;
    }

    public boolean failed() {
        return failed.get();
    }

    public boolean skipLegacyConfig(byte[] packet) {
        if (!plan.skipLegacyConfig(packet)) return false;
        System.out.println("[replaycompat] alpha: skipped legacy WAILAPlugins config; using local tooltips");
        return true;
    }

    public void joined() {
        joined = true;
    }

    public boolean discardOpeningState() {
        // A later seek can restart the handshake after the user has made edits.
        return failed() && !joined;
    }

    public void reject(String reason) {
        if (!failed.compareAndSet(false, true)) return;
        System.err.println("[replaycompat] alpha: replay handshake stopped: " + reason);
        ReplayMod.instance.runLater(() -> {
            ReplayModReplay mod = ReplayModReplay.instance;
            ReplayHandler handler = mod.getReplayHandler();
            if (active != this || handler == null || handler.getReplayFile() != file.get()) return;
            try {
                handler.endReplay();
                GuiReplayViewer viewer = new GuiReplayViewer(mod);
                viewer.display();
                MigrationPopup.error(viewer, SplitWarning.isChinese()
                        ? "兼容副本握手失败，已停止加载。"
                        : "The compatible copy failed to connect.");
            } catch (Exception | LinkageError e) {
                System.err.println("[replaycompat] alpha: failed to close replay: " + e);
            }
        });
    }
}
