package com.gtnh.replaycompat.util;

import java.lang.reflect.Field;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.ModContainer;
import cpw.mods.fml.common.registry.GameData;

import com.replaymod.core.ReplayMod;
import com.replaymod.lib.de.johni0702.minecraft.gui.element.GuiButton;
import com.replaymod.lib.de.johni0702.minecraft.gui.element.GuiLabel;
import com.replaymod.lib.de.johni0702.minecraft.gui.layout.VerticalLayout;
import com.replaymod.lib.de.johni0702.minecraft.gui.popup.AbstractGuiPopup;
import com.replaymod.lib.de.johni0702.minecraft.gui.utils.Colors;
import com.replaymod.replay.gui.screen.GuiReplayViewer;

public final class MigrationPopup extends AbstractGuiPopup<MigrationPopup> {
    private static volatile Field screenField;
    private final GuiLabel status = new GuiLabel().setColor(Colors.WHITE);
    private final GuiButton proceed = new GuiButton().setSize(220, 20);
    private final GuiButton cancel = new GuiButton().setSize(110, 20);
    private boolean busy;

    private static String text(String zh, String en) {
        return SplitWarning.isChinese() ? zh : en;
    }

    /** Called before the original viewer latches its loading flag. */
    public static boolean intercept(GuiReplayViewer viewer) {
        List<GuiReplayViewer.GuiReplayEntry> selected = viewer.list.getSelected();
        if (selected.isEmpty()) return false;
        try {
            Map<String, String> local = new HashMap<>();
            for (ModContainer mod : Loader.instance().getActiveModList()) {
                local.put(mod.getModId(), mod.getVersion());
            }
            Set<String> registry = null;
            for (GuiReplayViewer.GuiReplayEntry entry : selected) {
                Path path = entry.file.toPath();
                MigrationPlan plan = MigrationPlan.inspect(path);
                if (plan == null) continue;
                if (registry == null) registry = GameData.buildItemDataList().idMap.keySet();
                String missing = plan.missingBlock(registry);
                if (missing != null) {
                    System.err.println("[replaycompat] alpha: " + path.getFileName() + " missing block " + missing);
                    error(viewer, text("缺少方块，已停止加载：", "Loading stopped. Missing block: ") + missing);
                    return true;
                }
                if (plan.unknownMachines(local)) {
                    error(viewer, text("无法确认跨版本 GT 机器型号，已停止加载。",
                            "Cannot verify GT machine variants across these versions."));
                    return true;
                }
                if (!plan.needsMigration(local)) continue;
                if (selected.size() > 1) {
                    new MigrationPopup(viewer, text("跨版本回放请单独打开后导出。",
                            "Open migrated replays individually to export."), path.getFileName().toString());
                    return true;
                }
                MigrationPlan.ensureClean(path);
                plan.prepare(local, registry, Loader.instance().getConfigDir().toPath());
                new MigrationPopup(viewer, path, plan);
                return true;
            }
            return false;
        } catch (Exception | LinkageError failure) {
            System.err.println("[replaycompat] alpha: preflight failed: " + failure);
            error(viewer, text("无法安全加载，详情见日志。", "Unsafe to open. See log for details."));
            return true;
        }
    }

    static void error(GuiReplayViewer viewer, String message) {
        new MigrationPopup(viewer, message, text("请使用录制时的整合包及模组版本。",
                "Use the original pack and mod versions."));
    }

    private MigrationPopup(GuiReplayViewer viewer, String message, String detail) {
        super(viewer);
        popup.setBackgroundColor(Colors.DARK_TRANSPARENT);
        popup.setLayout(new VerticalLayout(VerticalLayout.Alignment.TOP).setSpacing(6));
        status.setText(message);
        cancel.setLabel(text("返回", "Back")).onClick(this::close);
        popup.addElements(new VerticalLayout.Data(0.5), status,
                new GuiLabel().setText(detail).setColor(Colors.WHITE), cancel);
        open();
    }

    private MigrationPopup(GuiReplayViewer viewer, Path source, MigrationPlan plan) {
        super(viewer);
        boolean copy = plan.isCopy(source);
        popup.setBackgroundColor(Colors.DARK_TRANSPARENT);
        popup.setLayout(new VerticalLayout(VerticalLayout.Alignment.TOP).setSpacing(6));
        status.setText(text("跨版本回放（Alpha）：部分机器显示可能异常。",
                "Cross-version replay (Alpha): some machines may look wrong."));
        proceed.setLabel(copy ? text("继续编辑兼容副本", "Edit compatible copy")
                : text("创建兼容副本并编辑", "Create and edit a copy"));
        proceed.onClick(() -> begin(viewer, source, plan));
        cancel.setLabel(text("取消", "Cancel")).onClick(this::close);
        popup.addElements(new VerticalLayout.Data(0.5), status,
                new GuiLabel().setColor(Colors.WHITE).setText(copy
                        ? text("修改将保存至当前副本。", "Changes will be saved to this copy.")
                        : text("原录像将保留，修改仅保存至新副本。", "Only the new copy will be edited.")));
        if (!copy) {
            popup.addElements(new VerticalLayout.Data(0.5), new GuiLabel().setColor(Colors.WHITE).setText(
                    text("确认副本可正常使用后，可手动删除原录像。",
                            "Once the copy works, you can delete the original manually.")));
        }
        popup.addElements(new VerticalLayout.Data(0.5), proceed, cancel);
        open();
    }

    private static Object currentScreen() throws ReflectiveOperationException {
        Object mc = ReplayMod.instance.getMinecraft();
        if (screenField == null) {
            try {
                screenField = mc.getClass().getField("currentScreen");
            } catch (NoSuchFieldException e) {
                screenField = mc.getClass().getField("field_71462_r");
            }
        }
        return screenField.get(mc);
    }

    private void begin(GuiReplayViewer viewer, Path source, MigrationPlan plan) {
        if (busy) return;
        busy = true;
        proceed.setEnabled(false);
        cancel.setEnabled(false);
        status.setText(text("正在准备兼容副本…", "Preparing copy..."));
        try {
            Object screen = currentScreen();
            if (plan.isCopy(source)) {
                finish(viewer, source, plan, screen);
                return;
            }
            Thread worker = new Thread(() -> {
                try {
                    Path result = plan.createCopy(source);
                    ReplayMod.instance.runLater(() -> finish(viewer, result, plan, screen));
                } catch (Exception | LinkageError e) {
                    ReplayMod.instance.runLater(() -> failed(e));
                }
            }, "ReplayCompat migration");
            worker.setDaemon(true);
            worker.start();
        } catch (Exception | LinkageError e) {
            failed(e);
        }
    }

    private void finish(GuiReplayViewer viewer, Path copy, MigrationPlan plan, Object screen) {
        try {
            if (currentScreen() != screen || viewer.getMod().getReplayHandler() != null) return;
            MigrationPlan.ensureClean(copy);
            close();
            MigrationSession.open(viewer.getMod(), copy, plan);
        } catch (Exception | LinkageError e) {
            System.err.println("[replaycompat] alpha: failed to open copy: " + e);
            if (viewer.getMod().getReplayHandler() == null) {
                GuiReplayViewer fresh = new GuiReplayViewer(viewer.getMod());
                fresh.display();
                error(fresh, text("打开兼容副本失败。", "Could not open the copy."));
            }
        }
    }

    private void failed(Throwable failure) {
        System.err.println("[replaycompat] alpha: copy failed: " + failure);
        status.setText(failure instanceof FileAlreadyExistsException
                ? text("副本已存在，请打开对应的 -compat 副本。", "Open the existing -compat copy instead.")
                : text("复制失败，请检查磁盘和日志。", "Copy failed. Check disk and log."));
        cancel.setLabel(text("返回", "Back")).setEnabled(true);
    }

    @Override
    protected MigrationPopup getThis() {
        return this;
    }
}
