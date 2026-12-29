package com.lullvane.client.gui.widget;

import com.lullvane.client.gui.WindowPixels;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;

/** A button in window pixels. While it fades in, it also slides in from the left. */
public class StyledButton extends AbstractButton {
    private static final float INACTIVE_OPACITY = 0.45F;
    private static final int SLIDE = 34;

    private final ButtonStyle style;
    private final Runnable action;
    private final Highlight highlight = new Highlight(this);

    public StyledButton(ButtonStyle style, int x, int y, int width, int height, Component label, Runnable action) {
        super(x, y, width, height, label);
        this.style = style;
        this.action = action;
    }

    @Override
    public void onPress(InputWithModifiers input) {
        action.run();
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor graphics) {
        int x = getX() - WindowPixels.px(SLIDE * (1 - alpha));
        renderButton(graphics, x, highlight.next(graphics.partialTicks()), active ? alpha : alpha * INACTIVE_OPACITY);
    }

    protected void renderButton(GuiGraphicsExtractor graphics, int x, float highlight, float opacity) {
        style.render(graphics, getMessage(), x, getY(), width, height, highlight, opacity);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
