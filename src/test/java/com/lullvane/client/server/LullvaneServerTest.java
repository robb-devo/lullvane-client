package com.lullvane.client.server;

import net.minecraft.client.multiplayer.resolver.ServerAddress;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LullvaneServerTest {
    @ParameterizedTest
    @ValueSource(strings = {"play.lullvane.com", "lullvane.com", "Lullvane.com", "lullvane.com:25565", "PLAY.LULLVANE.COM:25565"})
    void knowsItsOwnAddresses(String address) {
        assertTrue(LullvaneServer.isLullvane(ServerAddress.parseString(address)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"lullvane.com.example.org", "notlullvane.com", "play-lullvane.com", "test.play.lullvane.com", "lullvane.net",
        "lu\u0142lvane.com", "localhost", ""})
    void leavesOthersAlone(String address) {
        assertFalse(LullvaneServer.isLullvane(ServerAddress.parseString(address)));
    }
}
