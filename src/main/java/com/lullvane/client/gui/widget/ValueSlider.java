package com.lullvane.client.gui.widget;

import com.lullvane.client.gui.Glide;
import com.lullvane.client.gui.Palette;
import com.lullvane.client.gui.TextStyle;
import com.lullvane.client.gui.WindowPixels;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import java.util.function.IntSupplier;

/** A whole number on a thin track, with its name on the left and its value on the right. */
public final class ValueSlider extends AbstractWidget {
    private static final int TRACK_BAND = 36;
    private static final int LABEL_GAP = 4;
    private static final int HANDLE_WIDTH = 6;
    private static final int HANDLE_HEIGHT = 18;
    private static final float SPEED = 20;

    private final Range range;
    private final IntFunction<Component> names;
    private final IntSupplier getter;
    private final IntConsumer setter;
    private final Highlight highlight = new Highlight(this);
    private final Glide handle = new Glide(SPEED);
    /** What the handle shows; the setting itself follows when the mouse lets go. */
    private int dragged;
    private boolean dragging;

    public ValueSlider(int x, int y, int width, Component label, Range range, IntFunction<Component> names,
                       IntSupplier getter, IntConsumer setter) {
        super(x, y, width, rowHeight(), label);
        this.range = range;
        this.names = names;
        this.getter = getter;
        this.setter = setter;
    }

    public static int rowHeight() {
        return TextStyle.LABEL.capitalHeight() + WindowPixels.px(LABEL_GAP + TRACK_BAND);
    }

    private int value() {
        return dragging ? dragged : getter.getAsInt();
    }

    private int bandTop() {
        return getBottom() - WindowPixels.px(TRACK_BAND);
    }

    /** Only the track takes clicks: nobody wants to change a setting by clicking on its name. */
    @Override
    protected boolean clicked(double mouseX, double mouseY) {
        return super.clicked(mouseX, mouseY) && mouseY >= bandTop();
    }

    @Override
    public void onClick(double mouseX, double mouseY) {
        dragging = true;
        dragTo(mouseX);
    }

    @Override
    protected void onDrag(double mouseX, double mouseY, double dragX, double dragY) {
        if (dragging) {
            dragTo(mouseX);
        }
    }

    @Override
    public void onRelease(double mouseX, double mouseY) {
        if (dragging) {
            dragging = false;
            setter.accept(dragged);
            super.playDownSound(Minecraft.getInstance().getSoundManager());
        }
    }

    /** The sound comes when the mouse lets go. */
    @Override
    public void playDownSound(SoundManager sounds) {
    }

    private void dragTo(double mouseX) {
        dragged = range.at((mouseX - getX()) / width);
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        int steps = key == InputConstants.KEY_RIGHT ? 1 : key == InputConstants.KEY_LEFT ? -1 : 0;
        if (steps == 0) {
            return false;
        }
        setter.accept(Mth.clamp(getter.getAsInt() + steps * range.step, range.min, range.max));
        return true;
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        float lit = dragging ? 1 : highlight.next(partialTick);
        Component value = names.apply(value());
        int valueWidth = TextStyle.LABEL.width(value);
        TextStyle.LABEL.draw(graphics, TextStyle.LABEL.fit(getMessage(), width - valueWidth), getX(), getY(), Palette.TEXT);
        TextStyle.LABEL.draw(graphics, value, getRight() - valueWidth, getY(), Palette.mix(lit, Palette.TEXT_DIM, Palette.TEXT));

        int line = WindowPixels.px(2);
        int centerY = (bandTop() + getBottom()) / 2;
        int handleX = getX() + Math.round(width * handle.to(range.position(value()), partialTick));
        graphics.fill(getX(), centerY - line / 2, getRight(), centerY - line / 2 + line, Palette.TRACK);
        graphics.fill(getX(), centerY - line / 2, handleX, centerY - line / 2 + line, Palette.BRASS);

        int halfWidth = WindowPixels.px(HANDLE_WIDTH / 2F);
        int halfHeight = WindowPixels.px(HANDLE_HEIGHT / 2F);
        graphics.fill(handleX - halfWidth, centerY - halfHeight, handleX + halfWidth, centerY + halfHeight,
            Palette.mix(lit, Palette.TEXT, Palette.BRASS_LIGHT));
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        output.add(NarratedElementType.TITLE,
            Component.translatable("gui.narrate.slider", CommonComponents.optionNameValue(getMessage(), names.apply(value()))));
        output.add(NarratedElementType.USAGE, Component.translatable("narration.slider.usage.focused"));
    }

    public record Range(int min, int max, int step) {
        /** The value at a position between 0 and 1. */
        int at(double position) {
            int steps = (int) Math.round(Mth.clamp(position, 0, 1) * (max - min) / step);
            return Math.min(max, min + steps * step);
        }

        float position(int value) {
            return Mth.clamp((value - min) / (float) (max - min), 0, 1);
        }
    }
}
