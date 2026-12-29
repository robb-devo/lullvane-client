package com.lullvane.client.gui.screen;

import com.lullvane.client.gui.Palette;
import com.lullvane.client.gui.Shapes;
import com.lullvane.client.gui.WindowPixels;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/**
 * A screen that measures in {@link WindowPixels}: its size, its widgets and the mouse. Everything else is an ordinary
 * Minecraft screen with ordinary widgets.
 */
abstract class PixelScreen extends Screen {
    private static final float SHADE = 0.55F;

    @Nullable
    protected final Screen parent;

    PixelScreen(Component title, @Nullable Screen parent) {
        super(title);
        this.parent = parent;
    }

    @Override
    protected final void init() {
        width = WindowPixels.windowWidth();
        height = WindowPixels.windowHeight();
        addWidgets();
    }

    protected abstract void addWidgets();

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        super.extractRenderState(WindowPixels.of(graphics));
    }

    @Override
    public final void extractBackground(GuiGraphicsExtractor graphics) {
        renderBackground(WindowPixels.of(graphics));
    }

    /** Draws what lies below the widgets, in window pixels. */
    protected abstract void renderBackground(GuiGraphicsExtractor graphics);

    /** A panel in front of the blurred panorama, or of the world. */
    protected void renderPanel(GuiGraphicsExtractor graphics, int x, int y, int panelWidth, int panelHeight) {
        if (minecraft.level == null) {
            extractPanorama(graphics);
        }
        extractBlurredBackground(graphics);
        graphics.fill(0, 0, width, height, Palette.fade(Palette.INK, SHADE));
        graphics.fill(x, y, x + panelWidth, y + panelHeight, Palette.SHEET);
        Shapes.outline(graphics, x, y, panelWidth, panelHeight, WindowPixels.hairline(), Palette.LINE);
    }

    @Override
    public void onClose() {
        minecraft.gui.setScreen(parent);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        return super.mouseClicked(WindowPixels.fromGui(event), doubleClick);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        return super.mouseReleased(WindowPixels.fromGui(event));
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        return super.mouseDragged(WindowPixels.fromGui(event), WindowPixels.fromGuiX(dragX), WindowPixels.fromGuiY(dragY));
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        return super.mouseScrolled(WindowPixels.fromGuiX(mouseX), WindowPixels.fromGuiY(mouseY), scrollX, scrollY);
    }
}
