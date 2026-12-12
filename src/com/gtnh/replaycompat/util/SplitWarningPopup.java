package com.gtnh.replaycompat.util;

import java.util.function.Consumer;

import com.replaymod.lib.de.johni0702.minecraft.gui.container.GuiContainer;
import com.replaymod.lib.de.johni0702.minecraft.gui.container.GuiPanel;
import com.replaymod.lib.de.johni0702.minecraft.gui.element.GuiButton;
import com.replaymod.lib.de.johni0702.minecraft.gui.element.GuiCheckbox;
import com.replaymod.lib.de.johni0702.minecraft.gui.element.GuiLabel;
import com.replaymod.lib.de.johni0702.minecraft.gui.layout.HorizontalLayout;
import com.replaymod.lib.de.johni0702.minecraft.gui.layout.VerticalLayout;
import com.replaymod.lib.de.johni0702.minecraft.gui.popup.AbstractGuiPopup;
import com.replaymod.lib.de.johni0702.minecraft.gui.utils.Colors;

/**
 * Three-button confirmation shown by the replay editor before it splits a recording
 * (added 2026-12-12, release1.5).
 *
 * <p>ReplayMod's own {@code GuiYesNoPopup} has only yes/no; this dialog also offers "back up
 * first", so it is a popup subclass instead. Compiled directly against the shaded jgui classes
 * that ship inside the ReplayMod jar (the compatibility layer is compiled with that jar on its
 * classpath), which is safe because those classes are plain Java and never go through the
 * Minecraft remapper.
 *
 * <p>Calling {@link #close()} before the callback matters: the editor's apply() immediately opens
 * its own progress popup on the same container.
 */
public class SplitWarningPopup extends AbstractGuiPopup<SplitWarningPopup> {

    private static final int BUTTON_WIDTH = 112;
    private static final int BUTTON_HEIGHT = 20;

    private final Consumer<Boolean> onContinue;
    private boolean finished;

    /**
     * @param container  the editor gui the popup is shown on
     * @param onContinue called with {@code true} when the user picked "backup and continue"
     */
    public SplitWarningPopup(GuiContainer container, Consumer<Boolean> onContinue) {
        super(container);
        this.onContinue = onContinue;

        popup.setBackgroundColor(Colors.DARK_TRANSPARENT);
        popup.setLayout(new VerticalLayout(VerticalLayout.Alignment.TOP).setSpacing(5));
        for (String line : SplitWarning.lines()) {
            popup.addElements(null, new GuiLabel().setText(line).setColor(Colors.WHITE));
        }

        GuiCheckbox dontShow = new GuiCheckbox().setLabel(SplitWarning.labelDontShow());

        GuiButton keep = new GuiButton()
                .setLabel(SplitWarning.labelContinue())
                .setSize(BUTTON_WIDTH, BUTTON_HEIGHT)
                .onClick(() -> finish(true, false, dontShow));
        GuiButton cancel = new GuiButton()
                .setLabel(SplitWarning.labelCancel())
                .setSize(BUTTON_WIDTH, BUTTON_HEIGHT)
                .onClick(this::cancel);
        GuiButton backup = new GuiButton()
                .setLabel(SplitWarning.labelBackup())
                .setSize(BUTTON_WIDTH, BUTTON_HEIGHT)
                .onClick(() -> finish(true, true, dontShow));

        GuiPanel buttons = new GuiPanel().setLayout(new HorizontalLayout().setSpacing(4));
        buttons.addElements(null, keep, cancel, backup);

        popup.addElements(null, dontShow, buttons);
        open();
    }

    @Override
    protected SplitWarningPopup getThis() {
        return this;
    }

    private void finish(boolean confirm, boolean backup, GuiCheckbox dontShow) {
        if (finished) {
            return;
        }
        finished = true;
        if (confirm && dontShow.isChecked()) {
            SplitWarning.setSuppressed(true);
        }
        close();
        if (confirm) {
            onContinue.accept(backup);
        }
    }

    private void cancel() {
        if (finished) {
            return;
        }
        finished = true;
        close();
    }
}
