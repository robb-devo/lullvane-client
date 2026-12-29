package com.lullvane.client.gui;

import com.mojang.blaze3d.platform.cursor.CursorType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Optional;

/** Draws into the same picture as {@code screen}, but measures everything in {@link WindowPixels}. */
final class WindowGraphics extends GuiGraphicsExtractor {
    /** What Minecraft says when the mouse is not to be seen. */
    private static final int NO_MOUSE = -1;

    private final GuiGraphicsExtractor screen;

    WindowGraphics(GuiGraphicsExtractor screen) {
        super(Minecraft.getInstance(), Minecraft.getInstance().gameRenderer.gameRenderState().guiRenderState, NO_MOUSE, NO_MOUSE);
        this.screen = screen;
        pose().set(screen.pose()).scale(WindowPixels.guiUnitsPerPixel());
    }

    @Override
    public int mouseX() {
        return screen.mouseX() == NO_MOUSE ? NO_MOUSE : WindowPixels.mouseX();
    }

    @Override
    public int mouseY() {
        return screen.mouseY() == NO_MOUSE ? NO_MOUSE : WindowPixels.mouseY();
    }

    /** Minecraft keeps the visible part in GUI units. */
    @Override
    public boolean containsPointInScissor(int x, int y) {
        float unit = WindowPixels.guiUnitsPerPixel();
        return super.containsPointInScissor((int) (x * unit), (int) (y * unit));
    }

    @Override
    public void requestCursor(CursorType cursor) {
        screen.requestCursor(cursor);
    }

    /** Tooltips are drawn in GUI units after the screen, so they go to the mouse and not to a widget's edge. */
    @Override
    public void setTooltipForNextFrame(Font font, List<FormattedCharSequence> tooltip, Optional<TooltipComponent> component,
                                       ClientTooltipPositioner positioner, int x, int y, boolean replaceExisting,
                                       @Nullable Identifier style, int linesBeforeExtraSpace) {
        screen.setTooltipForNextFrame(font, tooltip, component, DefaultTooltipPositioner.INSTANCE, screen.mouseX(), screen.mouseY(),
            replaceExisting, style, linesBeforeExtraSpace);
    }
}
