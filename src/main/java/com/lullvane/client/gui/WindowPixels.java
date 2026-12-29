package com.lullvane.client.gui;

import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.util.Mth;

/**
 * Lullvane's screens are laid out in pixels of the window, not in GUI units: they look the same at every GUI scale and
 * grow with the window instead. Sizes in the code are meant for a window of 1920 x 1080.
 */
public final class WindowPixels {
    private static final float DESIGN_WIDTH = 1700;
    private static final float DESIGN_HEIGHT = 1080;

    private WindowPixels() {
    }

    private static Window window() {
        return Minecraft.getInstance().getWindow();
    }

    public static int windowWidth() {
        return window().getWidth();
    }

    public static int windowHeight() {
        return window().getHeight();
    }

    /** How much larger than the design everything is drawn in this window. */
    static float scale() {
        return scale(windowWidth(), windowHeight());
    }

    static float scale(int width, int height) {
        return Math.clamp(Math.min(width / DESIGN_WIDTH, height / DESIGN_HEIGHT), 0.55F, 4);
    }

    /** A design length in pixels of this window. */
    public static int px(float length) {
        return Math.round(length * scale());
    }

    /** The thickness of a thin line. */
    public static int hairline() {
        return Math.max(1, px(1));
    }

    /** The same graphics with one unit for one pixel, for the mouse as well. */
    public static GuiGraphicsExtractor of(GuiGraphicsExtractor graphics) {
        return new WindowGraphics(graphics);
    }

    static float guiUnitsPerPixel() {
        return 1F / window().getGuiScale();
    }

    public static double fromGuiX(double x) {
        return x * window().getWidth() / window().getGuiScaledWidth();
    }

    public static double fromGuiY(double y) {
        return y * window().getHeight() / window().getGuiScaledHeight();
    }

    /** A click in window pixels. */
    public static MouseButtonEvent fromGui(MouseButtonEvent event) {
        return new MouseButtonEvent(fromGuiX(event.x()), fromGuiY(event.y()), event.buttonInfo());
    }

    /** The mouse, exact to the pixel. What Minecraft hands to a screen is rounded to GUI units. */
    public static int mouseX() {
        MouseHandler mouse = Minecraft.getInstance().mouseHandler;
        return Mth.floor(mouse.xpos() * window().getWidth() / window().getScreenWidth());
    }

    public static int mouseY() {
        MouseHandler mouse = Minecraft.getInstance().mouseHandler;
        return Mth.floor(mouse.ypos() * window().getHeight() / window().getScreenHeight());
    }
}
