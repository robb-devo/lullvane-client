package com.lullvane.client.network;

import com.google.gson.JsonParseException;
import com.lullvane.client.LullvaneClient;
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
import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.ClickType;
import org.jetbrains.annotations.Nullable;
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
    private static final int HOTSPOT_FILL = 0x4CFFF4DC;
    private static final int HOTSPOT_EDGE = 0xB4D9AE52;
    /** Above the items and their counts, below tooltips and the item on the mouse. */
    private static final int GLOW_Z = 450;
    /** Lifts a tooltip of our own above the glow. */
    private static final int TOOLTIP_Z = 100;

    private static List<Spot> hotspots = List.of();
    private static int hotspotContainer = NO_CONTAINER;
    private static long pendingUntil;

    private static List<Spot> areas = List.of();
    private static int areaContainer = NO_CONTAINER;

    /** The button of a click that was ours, so its release is too. */
    private static int pressed = NO_BUTTON;

    private MenuAreas() {
    }

    public static void register() {
        PayloadTypeRegistry.playS2C().register(HotspotsPayload.TYPE, HotspotsPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(AreasPayload.TYPE, AreasPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(AreaClickPayload.TYPE, AreaClickPayload.CODEC);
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
            .map(hotspot -> new Spot(true, hotspot.slot(), hotspot.area(), hotspot.glow(), HOTSPOT_FILL, HOTSPOT_EDGE, null)).toList();
        if (minecraft.screen instanceof AbstractContainerScreen<?> menu) {
            hotspotContainer = menu.getMenu().containerId;
        } else {
            hotspotContainer = NO_CONTAINER;
            pendingUntil = Util.getMillis() + PENDING_MILLIS;
        }
    }

    private static void receive(AreasPayload payload, HolderLookup.Provider registries) {
        areas = payload.areas().stream()
            .map(area -> new Spot(false, area.id(), area.area(), area.glow(), area.fill(), area.edge(), tooltip(area.tooltip(), registries)))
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
            Spot spot = find(menu, mouseX, mouseY);
            if (spot != null) {
                render(graphics, menu, spot, mouseX, mouseY);
            }
        });
        ScreenMouseEvents.allowMouseClick(menu).register((screen, mouseX, mouseY, button) -> !click(menu, mouseX, mouseY, button));
        ScreenMouseEvents.allowMouseRelease(menu).register((screen, mouseX, mouseY, button) -> !release(button));
    }

    @Nullable
    private static Spot find(AbstractContainerScreen<?> menu, double mouseX, double mouseY) {
        int id = menu.getMenu().containerId;
        int x = (int) Math.floor(mouseX) - menu.leftPos;
        int y = (int) Math.floor(mouseY) - menu.topPos;
        if (id == areaContainer) {
            for (Spot area : areas) {
                if (area.area().containsPoint(x, y)) {
                    return area;
                }
            }
        }
        if (id == hotspotContainer) {
            for (Spot hotspot : hotspots) {
                if (hotspot.area().containsPoint(x, y) && hotspot.id() >= 0 && hotspot.id() < menu.getMenu().slots.size()) {
                    return hotspot;
                }
            }
        }
        return null;
    }

    private static boolean click(AbstractContainerScreen<?> menu, double mouseX, double mouseY, int button) {
        Spot spot = button == GLFW.GLFW_MOUSE_BUTTON_LEFT || button == GLFW.GLFW_MOUSE_BUTTON_RIGHT ? find(menu, mouseX, mouseY) : null;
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

    private static void render(GuiGraphics graphics, AbstractContainerScreen<?> menu, Spot spot, int mouseX, int mouseY) {
        int left = menu.leftPos + spot.glow().left();
        int top = menu.topPos + spot.glow().top();
        int right = left + spot.glow().width();
        int bottom = top + spot.glow().height();
        graphics.fill(left, top, right, bottom, GLOW_Z, spot.fill());
        graphics.fill(left, top, right, top + 1, GLOW_Z, spot.edge());
        graphics.fill(left, bottom - 1, right, bottom, GLOW_Z, spot.edge());
        if (spot.tooltip() != null && menu.getMenu().getCarried().isEmpty()) {
            graphics.pose().pushPose();
            graphics.pose().translate(0, 0, TOOLTIP_Z);
            graphics.renderTooltip(Minecraft.getInstance().font, spot.tooltip(), mouseX, mouseY);
            graphics.pose().popPose();
        }
    }

    /**
     * @param isSlot whether a click on it is one on a slot
     * @param id     the slot, or the server's number for the area
     */
    private record Spot(boolean isSlot, int id, ScreenRectangle area, ScreenRectangle glow, int fill, int edge,
                        @Nullable Component tooltip) {
    }
}
