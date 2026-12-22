package com.lullvane.client.gui.widget;

import com.lullvane.client.gui.TextStyle;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

/** Text that only wants to be read. */
public final class Paragraph extends AbstractWidget {
    private final TextStyle style;
    private final int color;
    private final List<FormattedCharSequence> lines;

    public Paragraph(int x, int y, int width, Component text, TextStyle style, int color) {
        super(x, y, width, 0, text);
        this.style = style;
        this.color = color;
        this.lines = style.wrap(text, width);
        this.height = lines.size() * style.lineHeight();
        this.active = false;
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        int y = getY();
        for (FormattedCharSequence line : lines) {
            style.draw(graphics, line, getX(), y, color);
            y += style.lineHeight();
        }
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        output.add(NarratedElementType.TITLE, getMessage());
    }
}
