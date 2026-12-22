package com.lullvane.client.server;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerList;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.Set;

/** The network's address and the way onto it. */
public final class LullvaneServer {
    public static final String ADDRESS = "play.lullvane.com";
    public static final String WEBSITE = "https://lullvane.com";
    public static final String DISCORD = "https://discord.gg/7BWHJaZChb";

    /** Every address that leads to the network. Whole names only, or {@code lullvane.com.example.org} would pass for us. */
    private static final Set<String> HOSTS = Set.of(ADDRESS, "lullvane.com");

    /** Where Minecraft connected last. */
    @Nullable
    private static ServerAddress destination;

    private LullvaneServer() {
    }

    public static void onConnecting(ServerAddress address) {
        destination = address;
    }

    /** Whether the player is on the network or on the way there, and not on another server or in a world of their own. */
    public static boolean isDestination() {
        return destination != null && isLullvane(destination) && !Minecraft.getInstance().hasSingleplayerServer();
    }

    static boolean isLullvane(ServerAddress address) {
        return HOSTS.contains(address.getHost().toLowerCase(Locale.ROOT));
    }

    public static void join(Screen parent) {
        ServerData server = savedEntry(Minecraft.getInstance());
        if (server == null) {
            server = newEntry();
            server.setResourcePackStatus(ServerData.ServerPackStatus.ENABLED);
        }
        ConnectScreen.startConnecting(parent, Minecraft.getInstance(), ServerAddress.parseString(server.ip), server, false, null);
    }

    static ServerData newEntry() {
        return new ServerData("Lullvane", ADDRESS, ServerData.Type.OTHER);
    }

    /** The player's own entry in the server list, which remembers what they chose about the resource pack. */
    @Nullable
    private static ServerData savedEntry(Minecraft minecraft) {
        ServerList servers = new ServerList(minecraft);
        servers.load();
        for (int i = 0; i < servers.size(); i++) {
            ServerData server = servers.get(i);
            if (isLullvane(ServerAddress.parseString(server.ip))) {
                return server;
            }
        }
        return null;
    }
}
