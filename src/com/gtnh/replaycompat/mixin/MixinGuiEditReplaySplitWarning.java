package com.gtnh.replaycompat.mixin;

import java.lang.reflect.Method;
import java.nio.file.Path;
import java.util.Set;

import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

import com.gtnh.replaycompat.util.SplitWarning;
import com.gtnh.replaycompat.util.SplitWarningPopup;
import com.gtnh.replaycompat.util.RecoveryPopup;
import com.replaymod.editor.gui.GuiEditReplay;

/**
 * Warns before the replay editor applies a marker-based split (added 2026-12-12, release1.5).
 *
 * <p>New snapshots preserve GTNH terrain. Older segments may still need the original recording
 * for recovery. The warning offers: continue, cancel, or make a
 * pre-split backup copy first, and remembers "don't show again".
 *
 * <p>Hook choice: {@code apply()} HEAD, but the dialog only appears when the marker list actually
 * contains a split marker, i.e. the user picked "insert split" earlier and is now applying. At
 * that moment no marker has been written, no worker thread started and the recording is
 * untouched -- cancelling is a pure no-op. Continuing simply re-enters {@code apply()} once with
 * the bypass flag set.
 *
 * <p>This class must not link Minecraft members by name (plain classes are not remapped); the
 * shared state lives in {@link SplitWarning}, which resolves Minecraft reflectively.
 */
@Mixin(targets = "com.replaymod.editor.gui.GuiEditReplay", remap = false)
public abstract class MixinGuiEditReplaySplitWarning {

    @Shadow
    private Set markers;

    @Shadow
    private Path inputPath;

    private static Method replaycompat$applyMethod;
    private static boolean replaycompat$applyUnavailable;

    private boolean replaycompat$bypass;
    private boolean replaycompat$waiting;

    @Inject(method = "<init>", at = @At("RETURN"), remap = false)
    private void replaycompat$offerRecovery(CallbackInfo ci) {
        RecoveryPopup.attach((GuiEditReplay) (Object) this, inputPath);
    }

    @Inject(method = "apply", at = @At("HEAD"), cancellable = true, remap = false)
    private void replaycompat$warnOnSplit(CallbackInfo ci) {
        if (replaycompat$bypass) {
            replaycompat$bypass = false;
            return;
        }
        if (replaycompat$waiting) {
            return;
        }

        final Set markers;
        final Path input;
        try {
            markers = this.markers;
            input = this.inputPath;
        } catch (Throwable t) {
            return;
        }
        if (!SplitWarning.hasSplit(markers)) {
            return;
        }
        if (SplitWarning.isSuppressed()) {
            return;
        }

        final Method apply = replaycompat$findApply();
        if (apply == null) {
            return;
        }

        ci.cancel();
        replaycompat$waiting = true;

        final GuiEditReplay editor = (GuiEditReplay) (Object) this;
        new SplitWarningPopup(editor, choice -> {
            replaycompat$waiting = false;
            if ("cancel".equals(choice)) {
                return;
            }
            replaycompat$bypass = true;
            if ("backup".equals(choice)) {
                Path saved = SplitWarning.backup(input);
                if (saved != null) {
                    System.out.println("[replaycompat] split backup written: " + saved);
                } else {
                    System.out.println("[replaycompat] split backup failed, continuing without one");
                }
            }
            try {
                apply.invoke(editor);
            } catch (Throwable t) {
                replaycompat$bypass = false;
                System.out.println("[replaycompat] replay editor apply could not be re-entered: " + t);
            }
        });
    }

    /**
     * {@code apply()} is private, so it is looked up reflectively once instead of shadowing a
     * private method and calling it from a lambda (the call site inside the lambda is the part
     * mixin handles least predictably). Failure to find it means "do not cancel", i.e. the editor
     * keeps its unpatched behaviour.
     */
    private static Method replaycompat$findApply() {
        if (replaycompat$applyUnavailable) {
            return null;
        }
        if (replaycompat$applyMethod == null) {
            try {
                Method method = GuiEditReplay.class.getDeclaredMethod("apply");
                method.setAccessible(true);
                replaycompat$applyMethod = method;
            } catch (Throwable t) {
                replaycompat$applyUnavailable = true;
                System.out.println("[replaycompat] GuiEditReplay.apply unavailable, split warning disabled: " + t);
            }
        }
        return replaycompat$applyMethod;
    }
}
