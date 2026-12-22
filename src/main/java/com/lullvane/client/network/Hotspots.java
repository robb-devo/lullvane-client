package com.lullvane.client.network;

import com.lullvane.client.network.HotspotsPayload.Hotspot;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.ClickType;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.List;

/**
 * Makes parts of a server's menu clickable that Minecraft itself has no slot for, such as the bookmarks beside the
 * Lullvane journal: they light up under the mouse, and a click on one is a click on its slot.
 *
 * <p>Hotspots belong to the menu that is open when they arrive, or else to the next one opened within a second. A server
 * may send the same menu again to redraw it; the hotspots stay for as long as the container id does.
 */
public final class Hotspots {
    private static final long PENDING_MILLIS = 1000;
    private static final int NO_CONTAINER = -1;
    private static final int GLOW_FILL = 0x4CFFF4DC;
    private static final int GLOW_EDGE = 0xB4D9AE52;
    /** Above the items and their counts, below tooltips and the item on the mouse. */
    private static final int GLOW_Z = 450;

    private static List<Hotspot> hotspots = List.of();
    private static int containerId = NO_CONTAINER;
    private static long pendingUntil;
    /** The click was ours, so its release is too. */
    private static boolean pressed;

    private Hotspots() {
    }

    public static void register() {
        PayloadTypeRegistry.playS2C().register(HotspotsPayload.TYPE, HotspotsPayload.CODEC);
        ClientPlayNetworking.registerGlobalReceiver(HotspotsPayload.TYPE, (payload, context) -> receive(payload, context.client()));
        ScreenEvents.AFTER_INIT.register((minecraft, screen, width, height) -> {
            if (screen instanceof AbstractContainerScreen<?> menu) {
                attach(menu);
            }
        });
    }

    private static void receive(HotspotsPayload payload, Minecraft minecraft) {
        hotspots = payload.hotspots();
        if (minecraft.screen instanceof AbstractContainerScreen<?> menu) {
            containerId = menu.getMenu().containerId;
        } else {
            containerId = NO_CONTAINER;
            pendingUntil = Util.getMillis() + PENDING_MILLIS;
        }
    }

    private static void attach(AbstractContainerScreen<?> menu) {
        int id = menu.getMenu().containerId;
        if (id != containerId) {
            boolean pending = containerId == NO_CONTAINER && Util.getMillis() <= pendingUntil;
            if (!pending) {
                hotspots = List.of();
            }
            containerId = id;
        }
        pressed = false;
        ScreenEvents.afterRender(menu).register((screen, graphics, mouseX, mouseY, partialTick) -> {
            Hotspot hotspot = find(screen, mouseX, mouseY);
            if (hotspot != null) {
                renderGlow(graphics, menu, hotspot.glow());
            }
        });
        ScreenMouseEvents.allowMouseClick(menu).register((screen, mouseX, mouseY, button) -> !click(menu, mouseX, mouseY, button));
        ScreenMouseEvents.allowMouseRelease(menu).register((screen, mouseX, mouseY, button) -> !release(button));
    }

    @Nullable
    private static Hotspot find(Screen screen, double mouseX, double mouseY) {
        if (screen instanceof AbstractContainerScreen<?> menu && menu.getMenu().containerId == containerId) {
            int x = (int) Math.floor(mouseX) - menu.leftPos;
            int y = (int) Math.floor(mouseY) - menu.topPos;
            for (Hotspot hotspot : hotspots) {
                if (hotspot.area().containsPoint(x, y) && hotspot.slot() >= 0 && hotspot.slot() < menu.getMenu().slots.size()) {
                    return hotspot;
                }
            }
        }
        return null;
    }

    private static boolean click(AbstractContainerScreen<?> menu, double mouseX, double mouseY, int button) {
        Hotspot hotspot = button == GLFW.GLFW_MOUSE_BUTTON_LEFT ? find(menu, mouseX, mouseY) : null;
        if (hotspot == null) {
            return false;
        }
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.gameMode.handleInventoryMouseClick(containerId, hotspot.slot(), button, ClickType.PICKUP, minecraft.player);
        pressed = true;
        return true;
    }

    private static boolean release(int button) {
        boolean ours = pressed && button == GLFW.GLFW_MOUSE_BUTTON_LEFT;
        if (ours) {
            pressed = false;
        }
        return ours;
    }

    private static void renderGlow(GuiGraphics graphics, AbstractContainerScreen<?> menu, ScreenRectangle glow) {
        int left = menu.leftPos + glow.left();
        int top = menu.topPos + glow.top();
        int right = left + glow.width();
        int bottom = top + glow.height();
        graphics.fill(left, top, right, bottom, GLOW_Z, GLOW_FILL);
        graphics.fill(left, top, right, top + 1, GLOW_Z, GLOW_EDGE);
        graphics.fill(left, bottom - 1, right, bottom, GLOW_Z, GLOW_EDGE);
    }
}
