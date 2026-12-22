package com.lullvane.client.gui.loading;

import com.lullvane.client.config.LullvaneConfig;
import com.lullvane.client.server.LullvaneServer;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.ServerReconfigScreen;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * The screens between "Join" and standing on Lullvane, and the one after a lost connection. They stay Minecraft's own
 * screens and keep doing their work; a {@link JoinLayer} on top gives them their look.
 */
public final class JoinScreens {
    private static final Component TO_SERVER_LIST = Component.translatable("gui.toMenu");
    private static final Component TO_TITLE = Component.translatable("gui.toTitle");

    private JoinScreens() {
    }

    public static void register() {
        ScreenEvents.AFTER_INIT.register((minecraft, screen, width, height) -> {
            if (LullvaneConfig.get().loadingScreen && LullvaneServer.isDestination() && isOnTheWay(screen)) {
                addLayer(screen);
            }
        });
    }

    private static boolean isOnTheWay(Screen screen) {
        return screen instanceof ConnectScreen
            || screen instanceof ServerReconfigScreen
            || screen instanceof ReceivingLevelScreen receiving && receiving.reason == ReceivingLevelScreen.Reason.OTHER
            || screen instanceof DisconnectedScreen;
    }

    /** Some of these screens keep their widgets when the window changes its size, and with them our layer. */
    private static void addLayer(Screen screen) {
        List<AbstractWidget> widgets = Screens.getButtons(screen);
        JoinLayer layer = layerOf(screen);
        if (layer == null) {
            if (screen instanceof DisconnectedScreen lost && !(lost.parent instanceof JoinMultiplayerScreen)) {
                nameWayToTitle(widgets);
            }
            layer = new JoinLayer(widgets);
            widgets.clear();
            widgets.add(layer);
        }
        layer.fitTo(screen);
    }

    /** Minecraft writes "Back to Server List" even where the button leads to the title screen, as it does after our own. */
    private static void nameWayToTitle(List<AbstractWidget> widgets) {
        for (AbstractWidget widget : widgets) {
            if (widget.getMessage().equals(TO_SERVER_LIST)) {
                widget.setMessage(TO_TITLE);
            }
        }
    }

    /** The layer on top of this screen, if it has one. */
    @Nullable
    public static JoinLayer layerOf(@Nullable Screen screen) {
        if (screen != null) {
            for (var child : screen.children()) {
                if (child instanceof JoinLayer layer) {
                    return layer;
                }
            }
        }
        return null;
    }
}
