package com.gtnh.replaycompat.util;

import com.google.common.util.concurrent.ListenableFuture;
import com.replaymod.core.ReplayMod;
import com.replaymod.lib.de.johni0702.minecraft.gui.element.GuiButton;
import com.replaymod.lib.de.johni0702.minecraft.gui.element.GuiLabel;
import com.replaymod.lib.de.johni0702.minecraft.gui.layout.VerticalLayout;
import com.replaymod.lib.de.johni0702.minecraft.gui.popup.GuiYesNoPopup;
import com.replaymod.render.RenderSettings;
import com.replaymod.render.gui.GuiRenderSettings;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;

/** Bound to one render settings window. Only the result of a successful probe is shared. */
public final class HardwareControl {
    private final GuiRenderSettings gui;
    private final boolean chinese = SplitWarning.isChinese();
    private final GuiButton toggle = new GuiButton().setSize(280, 20);
    private Thread worker;
    private String preview;
    private boolean open;

    public HardwareControl(GuiRenderSettings gui) {
        this.gui = gui;
        toggle.onClick(this::click);
        gui.commandlinePanel.addElements(new VerticalLayout.Data(0.5), toggle);
        // In 2.5.2 this dropdown has no change handler of its own.
        gui.antiAliasingDropdown.onSelection(old -> refresh());
    }

    public void opened() {
        open = true;
        refresh();
        if (HardwareExport.verified() == null && worker == null) {
            Properties properties = SplitWarning.load();
            if (Boolean.parseBoolean(properties.getProperty(HardwareExport.KEY))) {
                start(false);
            } else if (!properties.containsKey(HardwareExport.KEY)
                    && Boolean.parseBoolean(properties.getProperty(HardwareExport.LEGACY_KEY))) {
                // Older versions only asked for NVIDIA consent. Require a fresh opt-in for other GPUs.
                start(true);
            }
        }
    }

    public void closed() {
        open = false;
        cancel();
        restore();
    }

    private void cancel() {
        if (worker != null) {
            worker.interrupt();
            worker = null;
        }
    }

    private void label(String zh, String en) {
        toggle.setLabel(chinese ? zh : en);
    }

    private void click() {
        try {
            if (worker != null || HardwareExport.verified() != null) {
                cancel();
                HardwareExport.activate(null);
                refresh();
                remember(false);
                return;
            }
            GuiLabel question = new GuiLabel().setText(chinese
                    ? "本功能为实验性功能，稳定性仍在测试中，是否启用？"
                    : "This feature is experimental. Stability is still being tested. Enable it?");
            GuiYesNoPopup popup = GuiYesNoPopup.open(gui, question)
                    .setYesLabel(chinese ? "启用" : "Enable").setNoLabel(chinese ? "取消" : "Cancel");
            ListenableFuture<Boolean> answer = popup.getFuture();
            answer.addListener(() -> {
                try {
                    if (open && Boolean.TRUE.equals(answer.get())) {
                        start(false);
                    }
                } catch (Exception | LinkageError error) {
                    failed(error);
                }
            }, Runnable::run);
        } catch (RuntimeException | LinkageError error) {
            failed(error);
        }
    }

    private void start(boolean nvidiaOnly) {
        if (!gui.exportCommand.getText().isEmpty()) {
            label("硬件加速已关 · 请先恢复默认命令", "Hardware export off - restore default command first");
            return;
        }
        RenderSettings settings = gui.save(false);
        label("正在检测硬件编码 · 点击取消", "Checking encoders - click to cancel");
        worker = new Thread(() -> {
            Thread current = Thread.currentThread();
            try {
                File file = HardwareProbe.resolve(settings.getExportCommandOrDefault());
                HardwareProbe result = HardwareProbe.check(file, nvidiaOnly);
                ReplayMod.instance.runLater(() -> finish(current, result, null, nvidiaOnly));
            } catch (InterruptedException cancelled) {
                current.interrupt();
            } catch (Exception | LinkageError error) {
                ReplayMod.instance.runLater(() -> finish(current, null, error, nvidiaOnly));
            }
        }, "ReplayCompat hardware encoder probe");
        worker.setDaemon(true);
        worker.start();
    }

    private void finish(Thread source, HardwareProbe result, Throwable error, boolean nvidiaOnly) {
        if (!open || worker != source) {
            return;
        }
        worker = null;
        if (error != null) {
            failed(error);
            return;
        }
        HardwareExport.activate(result);
        System.out.println(HardwareExport.TAG + result.encoder + " verified, CUDA scaling=" + result.cuda);
        refresh();
        if (!nvidiaOnly) {
            remember(true);
        }
    }

    private void failed(Throwable error) {
        cancel();
        HardwareExport.activate(null);
        restore();
        System.out.println(HardwareExport.TAG + "hardware export unavailable " + error);
        label("硬件加速已关 · 检查 FFmpeg 和驱动后重试", "Hardware export off - check FFmpeg and driver, retry");
    }

    // Generated arguments are a read-only preview. Queues and render settings store the original.
    public String original(String text) {
        return preview != null && preview.equals(text)
                ? RenderSettings.EncodingPreset.MP4_DEFAULT.getValue() : text;
    }

    private void restore() {
        if (preview != null) {
            String text = gui.exportArguments.getText();
            if (preview.equals(text)) {
                gui.exportArguments.setText(original(text));
                gui.exportArguments.setEnabled(gui.exportCommand.isEnabled());
            }
            preview = null;
        }
    }

    public void refresh() {
        if (!open || worker != null) {
            return;
        }
        try {
            HardwareProbe result = HardwareExport.verified();
            if (result == null) {
                restore();
                label("硬件导出加速（实验性）· 关", "Hardware export (experimental) - off");
                return;
            }
            RenderSettings settings = gui.save(false);
            if (!HardwareExport.accepts(settings)) {
                restore();
                label("硬件加速已开 · 当前设置沿用原参数", "Hardware export on - original arguments for this job");
                return;
            }
            preview = result.route.template(settings, result.cuda);
            gui.exportArguments.setText(preview).setDisabled();
            if (result.encoder != HardwareEncoder.NVENC) {
                String name = result.encoder.label;
                boolean scaled = settings.getAntiAliasing() == RenderSettings.AntiAliasing.X2;
                if (scaled && result.route.uploadsFrames()) {
                    label("VA-API 编码 · CPU 缩放", "VA-API on - CPU scaling");
                    return;
                }
                label(name + (scaled ? " 编码 · 保留原缩放" : " 硬件编码已开"),
                        name + (scaled ? " on - original scaling" : " encoding on"));
            } else if (preview.contains("scale_cuda")) {
                label("NVIDIA 实验加速 · NVENC + CUDA 缩放", "NVIDIA experimental - NVENC + CUDA scale");
            } else if (settings.getAntiAliasing() == RenderSettings.AntiAliasing.X2) {
                label("NVENC 已开 · CUDA 不可用，保留原缩放", "NVENC on - CUDA unavailable, original scale");
            } else {
                label("NVIDIA 实验加速 · NVENC 编码", "NVIDIA experimental - NVENC");
            }
        } catch (RuntimeException | LinkageError error) {
            restore();
            label("硬件加速 · 请检查渲染设置", "Hardware export - check render settings");
        }
    }

    private void remember(boolean enabled) {
        try {
            File config = SplitWarning.configFile();
            if (config == null) {
                throw new IOException("config directory unavailable");
            }
            Path path = config.toPath();
            Properties properties = new Properties();
            if (Files.exists(path)) {
                try (InputStream input = Files.newInputStream(path)) {
                    properties.load(input);
                }
            }
            properties.setProperty(HardwareExport.KEY, Boolean.toString(enabled));
            HardwareProbe verified = HardwareExport.verified();
            boolean nvenc = enabled && verified != null && verified.encoder == HardwareEncoder.NVENC;
            properties.setProperty(HardwareExport.LEGACY_KEY, Boolean.toString(nvenc));
            Files.createDirectories(path.getParent());
            Path temp = Files.createTempFile(path.getParent(), "replaycompat", ".tmp");
            try {
                try (OutputStream output = Files.newOutputStream(temp)) {
                    properties.store(output, "ReplayMod GTNH compatibility");
                }
                Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING);
            } finally {
                Files.deleteIfExists(temp);
            }
        } catch (IOException | RuntimeException error) {
            System.out.println(HardwareExport.TAG + "could not save hardware export preference " + error);
            label(enabled ? "硬件加速已开 · 仅本次生效" : "硬件加速已关 · 仅本次生效",
                    enabled ? "Hardware export on - session only" : "Hardware export off - session only");
        }
    }
}
