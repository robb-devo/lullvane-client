package com.lullvane.client.gui.widget;

import com.lullvane.client.gui.Palette;
import com.lullvane.client.gui.Shapes;
import com.lullvane.client.gui.WindowPixels;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** The little box that choices and switches share. */
final class TickBox {
    private TickBox() {
    }

    /** @param ticked from 0 to 1 */
    static void render(GuiGraphicsExtractor graphics, int x, int y, int size, float ticked) {
        Shapes.outline(graphics, x, y, size, size, WindowPixels.hairline(), Palette.mix(ticked, Palette.BOX, Palette.BRASS));
        int inset = size / 4;
        graphics.fill(x + inset, y + inset, x + size - inset, y + size - inset, Palette.fade(Palette.BRASS, ticked));
    }
}
