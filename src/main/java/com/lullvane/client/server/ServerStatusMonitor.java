package com.lullvane.client.server;

import com.lullvane.client.LullvaneClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerStatusPinger;
import net.minecraft.server.network.EventLoopGroupHolder;
import net.minecraft.util.Util;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/** Asks the network for its status every half minute, the way Minecraft's server list does. */
public final class ServerStatusMonitor {
    private static final long INTERVAL_MILLIS = 30_000;
    private static final long TIMEOUT_MILLIS = 10_000;

    private final ServerStatusPinger pinger = new ServerStatusPinger();
    /** The last answer; it stays while the next one is on its way. */
    private ServerStatus status = ServerStatus.CHECKING;
    private long nextRequest;

    public ServerStatus status() {
        return status;
    }

    /** Call every tick while the status is on screen. */
    public void tick() {
        pinger.tick();
        if (Util.getMillis() >= nextRequest) {
            nextRequest = Util.getMillis() + INTERVAL_MILLIS;
            request();
        }
    }

    /** Drops open connections when nobody is looking any more. */
    public void stop() {
        pinger.removeAll();
    }

    private void request() {
        CompletableFuture<ServerStatus> answer = new CompletableFuture<>();
        ServerData server = LullvaneServer.newEntry();
        Util.ioPool().execute(() -> {
            try {
                pinger.pingServer(server, () -> { }, () -> answer.complete(ServerStatus.online(server)),
                    EventLoopGroupHolder.remote(Minecraft.getInstance().options.useNativeTransport()));
            } catch (Exception e) {
                answer.completeExceptionally(e);
            }
        });
        answer.completeOnTimeout(ServerStatus.OFFLINE, TIMEOUT_MILLIS, TimeUnit.MILLISECONDS)
            .exceptionally(error -> {
                LullvaneClient.LOGGER.debug("Status request failed", error);
                return ServerStatus.OFFLINE;
            })
            .thenAcceptAsync(result -> status = result, Minecraft.getInstance());
    }
}
