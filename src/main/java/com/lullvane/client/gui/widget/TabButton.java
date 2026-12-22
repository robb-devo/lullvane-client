package com.lullvane.client.gui.widget;

import com.lullvane.client.gui.Glide;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.function.BooleanSupplier;

/** An entry of a side menu that stays lit while its page is open. */
public final class TabButton extends StyledButton {
    private static final float SPEED = 16;

    private final BooleanSupplier open;
    private final Glide mark = new Glide(SPEED);
    private float partialTick;

    public TabButton(int x, int y, int width, int height, Component label, BooleanSupplier open, Runnable action) {
        super(ButtonStyle.ENTRY, x, y, width, height, label, action);
        this.open = open;
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.partialTick = partialTick;
        super.renderWidget(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    protected void renderButton(GuiGraphics graphics, int x, float highlight) {
        super.renderButton(graphics, x, Math.max(highlight, mark.to(open.getAsBoolean() ? 1 : 0, partialTick)));
    }

    @Override
    protected MutableComponent createNarrationMessage() {
        return open.getAsBoolean() ? Component.translatable("narrator.select", getMessage()) : super.createNarrationMessage();
    }
}
