package com.lullvane.client.gui.widget;

import com.lullvane.client.gui.Glide;
import com.lullvane.client.gui.Palette;
import com.lullvane.client.gui.TextStyle;
import com.lullvane.client.gui.WindowPixels;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;
import java.util.function.BooleanSupplier;

/** Something that is on or off, with an explanation and a box on the right. */
public final class SwitchRow extends AbstractButton {
    private static final int PADDING = 14;
    private static final int BOX_SIZE = 20;
    private static final float SPEED = 18;

    private final List<FormattedCharSequence> explanation;
    private final BooleanSupplier getter;
    private final Setter setter;
    private final Highlight highlight = new Highlight(this);
    private final Glide ticked = new Glide(SPEED);

    public SwitchRow(int x, int y, int width, Component name, Component explanation, BooleanSupplier getter, Setter setter) {
        super(x, y, width, 0, name);
        this.explanation = explanation.getString().isEmpty() ? List.of()
            : TextStyle.BODY.wrap(explanation, width - WindowPixels.px(PADDING + BOX_SIZE));
        this.getter = getter;
        this.setter = setter;
        this.height = 2 * WindowPixels.px(PADDING) + TextStyle.LABEL.capitalHeight()
            + this.explanation.size() * TextStyle.BODY.lineHeight();
    }

    @Override
    public void onPress(InputWithModifiers input) {
        setter.set(!getter.getAsBoolean());
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor graphics) {
        float partialTick = graphics.partialTicks();
        int padding = WindowPixels.px(PADDING);
        graphics.fill(getX() - padding, getY(), getRight() + padding, getBottom(),
            Palette.fade(Palette.HIGHLIGHT, highlight.next(partialTick)));

        int top = getY() + padding;
        TextStyle.LABEL.draw(graphics, getMessage(), getX(), top, Palette.TEXT);
        for (FormattedCharSequence line : explanation) {
            top += TextStyle.BODY.lineHeight();
            TextStyle.BODY.draw(graphics, line, getX(), top, Palette.TEXT_DIM);
        }

        int size = WindowPixels.px(BOX_SIZE);
        TickBox.render(graphics, getRight() - size, getY() + (height - size) / 2, size,
            ticked.to(getter.getAsBoolean() ? 1 : 0, partialTick));
    }

    @Override
    protected MutableComponent createNarrationMessage() {
        return CommonComponents.optionStatus(getMessage(), getter.getAsBoolean());
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }

    @FunctionalInterface
    public interface Setter {
        void set(boolean value);
    }
}
