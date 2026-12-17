package com.gtnh.replaycompat.util;

import com.replaymod.core.ReplayMod;
import com.replaymod.editor.gui.GuiEditReplay;
import com.replaymod.lib.de.johni0702.minecraft.gui.container.GuiPanel;
import com.replaymod.lib.de.johni0702.minecraft.gui.element.GuiButton;
import com.replaymod.lib.de.johni0702.minecraft.gui.element.GuiLabel;
import com.replaymod.lib.de.johni0702.minecraft.gui.layout.VerticalLayout;
import com.replaymod.lib.de.johni0702.minecraft.gui.popup.AbstractGuiPopup;
import com.replaymod.lib.de.johni0702.minecraft.gui.utils.Colors;

import java.lang.reflect.Field;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Path;

/** Explicit opt-in. No disk scans on opening the replay list or the editor. */
public final class RecoveryPopup extends AbstractGuiPopup<RecoveryPopup> {
    private final boolean zh = SplitWarning.isChinese();
    private final GuiLabel status = new GuiLabel().setColor(Colors.WHITE);
    private final GuiButton done = new GuiButton().setSize(100,20);

    public static void attach(GuiEditReplay editor, Path path) {
        try {
            if (!path.getFileName().toString().matches(".+_[1-9][0-9]*\\.mcpr")) return;
            Field field = AbstractGuiPopup.class.getDeclaredField("popup");
            field.setAccessible(true);
            GuiPanel panel = (GuiPanel) field.get(editor);
            GuiButton recover = new GuiButton().setSize(260,20)
                    .setLabel(SplitWarning.isChinese() ? "从 raw 恢复旧分段地形（另存副本）" : "Restore terrain from raw (save a copy)")
                    .onClick(() -> new RecoveryPopup(editor,path));
            panel.addElements(new VerticalLayout.Data(0.5),recover);
        } catch (Exception | LinkageError e) {
            System.err.println("[replaycompat] recovery button unavailable: " + e);
        }
    }

    private RecoveryPopup(GuiEditReplay editor, Path path) {
        super(editor);
        popup.setBackgroundColor(Colors.DARK_TRANSPARENT);
        popup.setLayout(new VerticalLayout(VerticalLayout.Alignment.TOP).setSpacing(6));
        status.setText(zh ? "正在匹配 raw 并恢复，请稍候…" : "Matching raw and restoring terrain...");
        done.setLabel(zh ? "关闭" : "Close").onClick(this::close).setEnabled(false);
        popup.addElements(new VerticalLayout.Data(0.5),status,done);
        open();
        new Thread(() -> {
            String message;
            try {
                Path result = ReplayRecovery.recover(path);
                if (result == null) message = zh ? "地形已完整，无需恢复。" : "Terrain already matches raw.";
                else message = zh ? "已另存为 -recovered，重开回放中心查看。" : "Saved -recovered. Reopen the replay list.";
            } catch (FileAlreadyExistsException exists) {
                message = zh ? "恢复副本已存在，未覆盖。" : "Recovery copy exists. Not overwritten.";
            } catch (Exception | LinkageError error) {
                System.err.println("[replaycompat] recovery failed: " + error);
                message = zh ? "恢复失败，请检查 raw、磁盘和日志。原件未改。" : "Check raw, disk and log. Originals unchanged.";
            }
            String result = message;
            ReplayMod.instance.runLater(() -> { status.setText(result); done.setEnabled(true); });
        }, "ReplayCompat recovery").start();
    }

    @Override protected RecoveryPopup getThis() { return this; }
}
