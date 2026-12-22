package com.lullvane.client.gui.screen;

import com.lullvane.client.gui.Palette;
import com.lullvane.client.gui.Shapes;
import com.lullvane.client.gui.WindowPixels;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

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
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        WindowPixels.begin(graphics);
        super.render(graphics, WindowPixels.mouseX(), WindowPixels.mouseY(), partialTick);
        WindowPixels.end(graphics);
    }

    /** A panel in front of the blurred panorama, or of the world. */
    protected void renderPanel(GuiGraphics graphics, int x, int y, int panelWidth, int panelHeight, float partialTick) {
        if (minecraft.level == null) {
            renderPanorama(graphics, partialTick);
        }
        renderBlurredBackground(partialTick);
        graphics.fill(0, 0, width, height, Palette.fade(Palette.INK, SHADE));
        graphics.fill(x, y, x + panelWidth, y + panelHeight, Palette.SHEET);
        Shapes.outline(graphics, x, y, panelWidth, panelHeight, WindowPixels.hairline(), Palette.LINE);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        return super.mouseClicked(WindowPixels.fromGuiX(mouseX), WindowPixels.fromGuiY(mouseY), button);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        return super.mouseReleased(WindowPixels.fromGuiX(mouseX), WindowPixels.fromGuiY(mouseY), button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        return super.mouseDragged(WindowPixels.fromGuiX(mouseX), WindowPixels.fromGuiY(mouseY), button,
            WindowPixels.fromGuiX(dragX), WindowPixels.fromGuiY(dragY));
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        return super.mouseScrolled(WindowPixels.fromGuiX(mouseX), WindowPixels.fromGuiY(mouseY), scrollX, scrollY);
    }

    /** Tooltips are drawn in GUI units after the screen, so they go to the mouse and not to a widget's edge. */
    @Override
    public void setTooltipForNextRenderPass(Tooltip tooltip, ClientTooltipPositioner positioner, boolean override) {
        setTooltipForNextRenderPass(tooltip.toCharSequence(Minecraft.getInstance()), DefaultTooltipPositioner.INSTANCE, override);
    }
}
