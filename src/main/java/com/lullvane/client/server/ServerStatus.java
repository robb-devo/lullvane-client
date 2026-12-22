package com.lullvane.client.server;

import net.minecraft.client.multiplayer.ServerData;

/** What the title screen knows about the network. */
public record ServerStatus(State state, int players) {
    public static final ServerStatus CHECKING = new ServerStatus(State.CHECKING, 0);
    public static final ServerStatus OFFLINE = new ServerStatus(State.OFFLINE, 0);

    static ServerStatus online(ServerData answer) {
        return new ServerStatus(State.ONLINE, answer.players == null ? 0 : answer.players.online());
    }

    public enum State { CHECKING, ONLINE, OFFLINE }
}
