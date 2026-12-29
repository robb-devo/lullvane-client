package com.lullvane.client.gui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Mth;

/** The few shapes {@link GuiGraphicsExtractor} does not have. */
public final class Shapes {
    private Shapes() {
    }

    /** Four lines just inside the rectangle. */
    public static void outline(GuiGraphicsExtractor graphics, int x, int y, int width, int height, int thickness, int color) {
        graphics.fill(x, y, x + width, y + thickness, color);
        graphics.fill(x, y + height - thickness, x + width, y + height, color);
        graphics.fill(x, y + thickness, x + thickness, y + height - thickness, color);
        graphics.fill(x + width - thickness, y + thickness, x + width, y + height - thickness, color);
    }

    /** Like {@link GuiGraphicsExtractor#fillGradient}, but from left to right. */
    public static void fillGradientAcross(GuiGraphicsExtractor graphics, int left, int top, int right, int bottom, int from, int to) {
        // The same gradient lying on its side: down is right, and right is up
        graphics.pose().pushMatrix();
        graphics.pose().translate(left, bottom);
        graphics.pose().rotate(-Mth.HALF_PI);
        graphics.fillGradient(0, 0, bottom - top, right - left, from, to);
        graphics.pose().popMatrix();
    }
}
