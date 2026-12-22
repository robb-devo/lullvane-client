package com.lullvane.client.gui.widget;

import com.lullvane.client.gui.WindowPixels;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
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
    public void onPress() {
        action.run();
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        int x = getX() - WindowPixels.px(SLIDE * (1 - alpha));
        graphics.setColor(1, 1, 1, active ? alpha : alpha * INACTIVE_OPACITY);
        renderButton(graphics, x, highlight.next(partialTick));
        graphics.setColor(1, 1, 1, 1);
    }

    protected void renderButton(GuiGraphics graphics, int x, float highlight) {
        style.render(graphics, getMessage(), x, getY(), width, height, highlight);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
