package com.lullvane.client.menu;

import com.google.gson.JsonParseException;
import com.lullvane.client.LullvaneClient;
import com.lullvane.client.network.AreaClickPayload;
import com.lullvane.client.network.AreasPayload;
import com.lullvane.client.network.HotspotsPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.util.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.ClickType;
import org.jspecify.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.List;

/**
 * Makes parts of a server's menu clickable that Minecraft itself has no slot for, such as the bookmarks beside the
 * Lullvane journal: they light up under the mouse, and the server hears of a click.
 *
 * <p>There are two kinds. Hotspots ({@link HotspotsPayload}) stand for a slot, and a click on one is a click on that slot.
 * They belong to the menu that is open when they arrive, or else to the next one opened within a second. Areas
 * ({@link AreasPayload}) name their menu, and the server decides what a click does. Both stay for as long as the container id
 * does: a server may send the same menu again to redraw it.
 */
public final class MenuAreas {
    private static final long PENDING_MILLIS = 1000;
    private static final int NO_CONTAINER = -1;
    private static final int NO_BUTTON = -1;

    private static List<MenuSpot> hotspots = List.of();
    private static int hotspotContainer = NO_CONTAINER;
    private static long pendingUntil;

    private static List<MenuSpot> areas = List.of();
    private static int areaContainer = NO_CONTAINER;

    /** The button of a click that was ours, so its release is too. */
    private static int pressed = NO_BUTTON;

    private MenuAreas() {
    }

    public static void register() {
        PayloadTypeRegistry.clientboundPlay().register(HotspotsPayload.TYPE, HotspotsPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(AreasPayload.TYPE, AreasPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(AreaClickPayload.TYPE, AreaClickPayload.CODEC);
        ClientPlayNetworking.registerGlobalReceiver(HotspotsPayload.TYPE, (payload, context) -> receive(payload, context.client()));
        ClientPlayNetworking.registerGlobalReceiver(AreasPayload.TYPE,
            (payload, context) -> receive(payload, context.player().registryAccess()));
        ScreenEvents.AFTER_INIT.register((minecraft, screen, width, height) -> {
            if (screen instanceof AbstractContainerScreen<?> menu) {
                attach(menu);
            }
        });
    }

    private static void receive(HotspotsPayload payload, Minecraft minecraft) {
        hotspots = payload.hotspots().stream()
            .map(hotspot -> MenuSpot.onSlot(hotspot.slot(), hotspot.area(), hotspot.glow()))
            .toList();
        if (minecraft.screen instanceof AbstractContainerScreen<?> menu) {
            hotspotContainer = menu.getMenu().containerId;
        } else {
            hotspotContainer = NO_CONTAINER;
            pendingUntil = Util.getMillis() + PENDING_MILLIS;
        }
    }

    private static void receive(AreasPayload payload, HolderLookup.Provider registries) {
        areas = payload.areas().stream()
            .map(area -> new MenuSpot(false, area.id(), area.area(), area.glow(), area.fill(), area.edge(),
                tooltip(area.tooltip(), registries)))
            .toList();
        areaContainer = payload.containerId();
    }

    @Nullable
    private static Component tooltip(String json, HolderLookup.Provider registries) {
        if (json.isEmpty()) {
            return null;
        }
        try {
            return Component.Serializer.fromJson(json, registries);
        } catch (JsonParseException e) {
            LullvaneClient.LOGGER.debug("The server sent a tooltip that is none: {}", json, e);
            return null;
        }
    }

    private static void attach(AbstractContainerScreen<?> menu) {
        int id = menu.getMenu().containerId;
        if (id != hotspotContainer) {
            boolean pending = hotspotContainer == NO_CONTAINER && Util.getMillis() <= pendingUntil;
            if (!pending) {
                hotspots = List.of();
            }
            hotspotContainer = id;
        }
        if (id != areaContainer) {
            // Container ids start over after a hundred menus
            areas = List.of();
            areaContainer = NO_CONTAINER;
        }
        pressed = NO_BUTTON;
        ScreenEvents.afterRender(menu).register((screen, graphics, mouseX, mouseY, partialTick) -> {
            MenuSpot spot = find(menu, mouseX, mouseY);
            if (spot != null) {
                spot.render(graphics, menu, mouseX, mouseY);
            }
        });
        ScreenMouseEvents.allowMouseClick(menu).register((screen, mouseX, mouseY, button) -> !click(menu, mouseX, mouseY, button));
        ScreenMouseEvents.allowMouseRelease(menu).register((screen, mouseX, mouseY, button) -> !release(button));
    }

    @Nullable
    private static MenuSpot find(AbstractContainerScreen<?> menu, double mouseX, double mouseY) {
        int id = menu.getMenu().containerId;
        int x = (int) Math.floor(mouseX) - menu.leftPos;
        int y = (int) Math.floor(mouseY) - menu.topPos;
        if (id == areaContainer) {
            for (MenuSpot area : areas) {
                if (area.area().containsPoint(x, y)) {
                    return area;
                }
            }
        }
        if (id == hotspotContainer) {
            for (MenuSpot hotspot : hotspots) {
                if (hotspot.area().containsPoint(x, y) && hotspot.id() >= 0 && hotspot.id() < menu.getMenu().slots.size()) {
                    return hotspot;
                }
            }
        }
        return null;
    }

    private static boolean click(AbstractContainerScreen<?> menu, double mouseX, double mouseY, int button) {
        MenuSpot spot = button == GLFW.GLFW_MOUSE_BUTTON_LEFT || button == GLFW.GLFW_MOUSE_BUTTON_RIGHT ? find(menu, mouseX, mouseY) : null;
        if (spot == null || spot.isSlot() && button != GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            return false;
        }
        Minecraft minecraft = Minecraft.getInstance();
        int containerId = menu.getMenu().containerId;
        if (spot.isSlot()) {
            minecraft.gameMode.handleInventoryMouseClick(containerId, spot.id(), button, ClickType.PICKUP, minecraft.player);
        } else if (menu.getMenu().getCarried().isEmpty() && ClientPlayNetworking.canSend(AreaClickPayload.TYPE)) {
            ClientPlayNetworking.send(new AreaClickPayload(containerId, spot.id(), button, Screen.hasShiftDown()));
        }
        pressed = button;
        return true;
    }

    private static boolean release(int button) {
        boolean ours = pressed == button;
        if (ours) {
            pressed = NO_BUTTON;
        }
        return ours;
    }
}
