package com.lullvane.client.gui.widget;

import com.lullvane.client.gui.Glide;
import com.lullvane.client.gui.Palette;
import com.lullvane.client.gui.Shapes;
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
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

/** One of several choices below each other: a box to tick, a name, a remark next to it and a few lines underneath. */
public final class ChoiceRow extends AbstractButton {
    private static final int PADDING = 16;
    private static final int BOX_SIZE = 16;
    private static final int TEXT_LEFT = 38;
    private static final int REMARK_GAP = 14;
    private static final float SELECTION_SPEED = 14;
    private static final float SELECTED_HIGHLIGHT = 0.6F;

    @Nullable
    private final Component remark;
    private final List<Line> lines = new ArrayList<>();
    private final BooleanSupplier selected;
    private final Runnable action;
    private final Highlight highlight = new Highlight(this);
    private final Glide selection = new Glide(SELECTION_SPEED);

    public ChoiceRow(int x, int y, int width, Component name, @Nullable Component remark, BooleanSupplier selected, Runnable action) {
        super(x, y, width, 0, name);
        this.remark = remark;
        this.selected = selected;
        this.action = action;
        updateHeight();
    }

    /** Adds a paragraph under the name. */
    public ChoiceRow with(Component text, int color) {
        int room = width - WindowPixels.px(TEXT_LEFT);
        TextStyle.BODY.wrap(text, room).forEach(line -> lines.add(new Line(line, color)));
        updateHeight();
        return this;
    }

    private void updateHeight() {
        height = 2 * WindowPixels.px(PADDING) + TextStyle.LABEL.capitalHeight() + lines.size() * TextStyle.BODY.lineHeight();
    }

    @Override
    public void onPress(InputWithModifiers input) {
        action.run();
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor graphics) {
        float partialTick = graphics.partialTicks();
        float ticked = selection.to(selected.getAsBoolean() ? 1 : 0, partialTick);
        float lit = Math.max(highlight.next(partialTick), ticked * SELECTED_HIGHLIGHT);
        int line = WindowPixels.hairline();
        int padding = WindowPixels.px(PADDING);
        graphics.fill(getX() - padding, getY(), getRight() + padding, getBottom(), Palette.fade(Palette.HIGHLIGHT, lit));
        graphics.fill(getX(), getBottom() - line, getRight(), getBottom(), Palette.LINE);

        int size = WindowPixels.px(BOX_SIZE);
        TickBox.render(graphics, getX(), getY() + (height - size) / 2, size, ticked);

        int left = getX() + WindowPixels.px(TEXT_LEFT);
        int top = getY() + padding;
        TextStyle.LABEL.draw(graphics, getMessage(), left, top, Palette.mix(ticked, Palette.TEXT, Palette.WHITE));
        if (remark != null) {
            int remarkLeft = left + TextStyle.LABEL.width(getMessage()) + WindowPixels.px(REMARK_GAP);
            TextStyle.BODY.draw(graphics, remark, remarkLeft, top, Palette.BRASS);
        }
        for (Line paragraph : lines) {
            top += TextStyle.BODY.lineHeight();
            TextStyle.BODY.draw(graphics, paragraph.text, left, top, paragraph.color);
        }
    }

    @Override
    protected MutableComponent createNarrationMessage() {
        Component name = remark == null ? getMessage() : CommonComponents.joinForNarration(getMessage(), remark);
        return selected.getAsBoolean() ? Component.translatable("narrator.select", name) : wrapDefaultNarrationMessage(name);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }

    private record Line(FormattedCharSequence text, int color) {
    }
}
