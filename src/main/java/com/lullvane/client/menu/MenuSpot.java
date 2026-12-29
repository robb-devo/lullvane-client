package com.lullvane.client.menu;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/**
 * A place in or beside a menu that takes clicks. Positions are GUI units from the top left corner of the menu.
 *
 * @param isSlot  whether a click on it is one on a slot
 * @param id      the slot, or the server's number for the area
 * @param area    where it takes the mouse
 * @param glow    what lights up under the mouse
 * @param fill    the colour of that light, ARGB
 * @param edge    the colour of the line above and below it, ARGB
 * @param tooltip what it says under the mouse, if anything
 */
record MenuSpot(boolean isSlot, int id, ScreenRectangle area, ScreenRectangle glow, int fill, int edge, @Nullable Component tooltip) {
    /** A hotspot has no colours of its own: warm paper between two lines of brass. */
    private static final int SLOT_FILL = 0x4CFFF4DC;
    private static final int SLOT_EDGE = 0xB4D9AE52;

    static MenuSpot onSlot(int slot, ScreenRectangle area, ScreenRectangle glow) {
        return new MenuSpot(true, slot, area, glow, SLOT_FILL, SLOT_EDGE, null);
    }

    /** Lights it up, for the mouse is on it. Above the items and their counts, below tooltips and the item on the mouse. */
    void render(GuiGraphicsExtractor graphics, AbstractContainerScreen<?> menu) {
        int left = menu.leftPos + glow.left();
        int top = menu.topPos + glow.top();
        int right = left + glow.width();
        int bottom = top + glow.height();
        graphics.nextStratum();
        graphics.fill(left, top, right, bottom, fill);
        graphics.fill(left, top, right, top + 1, edge);
        graphics.fill(left, bottom - 1, right, bottom, edge);
        if (tooltip != null && menu.getMenu().getCarried().isEmpty()) {
            graphics.setTooltipForNextFrame(Minecraft.getInstance().font, tooltip, graphics.mouseX(), graphics.mouseY());
        }
    }
}
