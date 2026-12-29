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
    /** Above the items and their counts, below tooltips and the item on the mouse. */
    private static final int GLOW_Z = 450;
    /** Lifts a tooltip of our own above the glow. */
    private static final int TOOLTIP_Z = 100;

    static MenuSpot onSlot(int slot, ScreenRectangle area, ScreenRectangle glow) {
        return new MenuSpot(true, slot, area, glow, SLOT_FILL, SLOT_EDGE, null);
    }

    /** Lights it up, for the mouse is on it. */
    void render(GuiGraphicsExtractor graphics, AbstractContainerScreen<?> menu, int mouseX, int mouseY) {
        int left = menu.leftPos + glow.left();
        int top = menu.topPos + glow.top();
        int right = left + glow.width();
        int bottom = top + glow.height();
        graphics.fill(left, top, right, bottom, GLOW_Z, fill);
        graphics.fill(left, top, right, top + 1, GLOW_Z, edge);
        graphics.fill(left, bottom - 1, right, bottom, GLOW_Z, edge);
        if (tooltip != null && menu.getMenu().getCarried().isEmpty()) {
            graphics.pose().pushPose();
            graphics.pose().translate(0, 0, TOOLTIP_Z);
            graphics.renderTooltip(Minecraft.getInstance().font, tooltip, mouseX, mouseY);
            graphics.pose().popPose();
        }
    }
}
