package com.lullvane.client.gui.widget;

import com.lullvane.client.gui.Glide;
import com.lullvane.client.gui.Palette;
import com.lullvane.client.gui.Shapes;
import com.lullvane.client.gui.TextStyle;
import com.lullvane.client.gui.WindowPixels;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.IntStream;

/** A few choices next to each other; a brass line slides under the current one. */
public final class SegmentedChoice<T> extends AbstractWidget {
    private static final int LABEL_GAP = 12;
    private static final int SEGMENT_HEIGHT = 40;
    private static final float SPEED = 16;

    private final List<T> values;
    private final Function<T, Component> names;
    private final Supplier<T> getter;
    private final Consumer<T> setter;
    /** Where the segments start, as distances from the left; the last one is where they end. */
    private final int[] edges;
    private final Glide mark = new Glide(SPEED);

    public SegmentedChoice(int x, int y, int width, Component label, List<T> values, Function<T, Component> names,
                           Supplier<T> getter, Consumer<T> setter) {
        super(x, y, width, rowHeight(), label);
        this.values = values;
        this.names = names;
        this.getter = getter;
        this.setter = setter;
        this.edges = edges();
    }

    /** Every name has the same room around it. */
    private int[] edges() {
        int[] nameWidths = values.stream().map(names).mapToInt(TextStyle.LABEL::width).toArray();
        int room = width - IntStream.of(nameWidths).sum();
        int[] edges = new int[values.size() + 1];
        int used = 0;
        for (int i = 0; i < nameWidths.length; i++) {
            used += nameWidths[i];
            edges[i + 1] = used + room * (i + 1) / nameWidths.length;
        }
        return edges;
    }

    public static int rowHeight() {
        return TextStyle.LABEL.capitalHeight() + WindowPixels.px(LABEL_GAP + SEGMENT_HEIGHT);
    }

    private int segmentsTop() {
        return getBottom() - WindowPixels.px(SEGMENT_HEIGHT);
    }

    /** @param index on the way from one choice to the next, also a fraction */
    private int segmentLeft(float index) {
        int whole = Math.min((int) index, values.size() - 1);
        return getX() + Math.round(Mth.lerp(index - whole, edges[whole], edges[whole + 1]));
    }

    /** The choice at this position, or -1. */
    private int indexAt(double mouseX, double mouseY) {
        if (mouseY >= segmentsTop() && mouseY < getBottom()) {
            for (int i = 0; i < values.size(); i++) {
                if (mouseX >= segmentLeft(i) && mouseX < segmentLeft(i + 1)) {
                    return i;
                }
            }
        }
        return -1;
    }

    private void choose(int index) {
        if (index != values.indexOf(getter.get())) {
            setter.accept(values.get(index));
        }
    }

    @Override
    public boolean isMouseOver(double mouseX, double mouseY) {
        return super.isMouseOver(mouseX, mouseY) && indexAt(mouseX, mouseY) >= 0;
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        choose(indexAt(event.x(), event.y()));
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int index = values.indexOf(getter.get()) + (event.isRight() ? 1 : event.isLeft() ? -1 : 0);
        boolean moved = event.isLeft() || event.isRight();
        if (moved && index >= 0 && index < values.size()) {
            playDownSound(Minecraft.getInstance().getSoundManager());
            choose(index);
            return true;
        }
        return false;
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
        TextStyle.LABEL.draw(graphics, getMessage(), getX(), getY(), Palette.TEXT);

        int top = segmentsTop();
        int current = values.indexOf(getter.get());
        int hovered = isHovered() ? indexAt(graphics.mouseX(), graphics.mouseY()) : -1;
        graphics.fill(getX(), getBottom() - WindowPixels.hairline(), getRight(), getBottom(), Palette.LINE);
        if (hovered >= 0 && hovered != current) {
            graphics.fill(segmentLeft(hovered), top, segmentLeft(hovered + 1), getBottom(), Palette.HIGHLIGHT);
        }
        if (current >= 0) {
            float position = mark.to(current, graphics.partialTicks());
            graphics.fill(segmentLeft(position), getBottom() - WindowPixels.px(2), segmentLeft(position + 1), getBottom(), Palette.BRASS);
        }
        for (int i = 0; i < values.size(); i++) {
            int left = segmentLeft(i);
            int segmentWidth = segmentLeft(i + 1) - left;
            FormattedCharSequence name = TextStyle.LABEL.fit(names.apply(values.get(i)), segmentWidth);
            TextStyle.LABEL.draw(graphics, name, left + (segmentWidth - TextStyle.LABEL.width(name)) / 2,
                top + (getBottom() - top - TextStyle.LABEL.capitalHeight()) / 2,
                i == current ? Palette.WHITE : i == hovered ? Palette.TEXT : Palette.TEXT_DIM);
        }
        if (Highlight.hasKeyboardFocus(this)) {
            Shapes.outline(graphics, getX(), top, width, getBottom() - top, WindowPixels.hairline(), Palette.BRASS);
        }
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        T current = getter.get();
        Component value = values.contains(current) ? names.apply(current) : CommonComponents.EMPTY;
        output.add(NarratedElementType.TITLE, CommonComponents.optionNameValue(getMessage(), value));
        output.add(NarratedElementType.USAGE, Component.translatable("narration.slider.usage.focused"));
    }
}
