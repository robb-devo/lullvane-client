package com.lullvane.client.network;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.ByteBufUtil;
import io.netty.buffer.Unpooled;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.network.FriendlyByteBuf;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The bytes are what servers send and expect, so they must never change. */
class PayloadTest {
    private static final String KEYS = "01" + "01"
        + "09" + "6b65792e736e65616b"
        + "17" + "6b65792e6b6579626f6172642e6c6566742e7368696674"
        + "0a" + "4c656674205368696674";
    private static final String HOTSPOTS = "01" + "01" + "0009"
        + "ffb0" + "0023" + "0069" + "0012"
        + "ffef" + "0025" + "0027" + "000e"
        + "0000" + "0000";

    private static FriendlyByteBuf buffer(String hex) {
        return new FriendlyByteBuf(Unpooled.wrappedBuffer(ByteBufUtil.decodeHexDump(hex)));
    }

    @Test
    void keyBindings() {
        KeyBindingsPayload payload = new KeyBindingsPayload(List.of(
            new KeyBindingsPayload.Key("key.sneak", "key.keyboard.left.shift", "Left Shift")));
        ByteBuf written = Unpooled.buffer();
        KeyBindingsPayload.CODEC.encode(written, payload);
        assertEquals(KEYS, ByteBufUtil.hexDump(written));
        assertEquals(payload, KeyBindingsPayload.CODEC.decode(buffer(KEYS)));
    }

    @Test
    void sprint() {
        for (boolean pressed : new boolean[] {false, true}) {
            String bytes = pressed ? "0101" : "0100";
            ByteBuf written = Unpooled.buffer();
            SprintPayload.CODEC.encode(written, new SprintPayload(pressed));
            assertEquals(bytes, ByteBufUtil.hexDump(written));
            assertEquals(new SprintPayload(pressed), SprintPayload.CODEC.decode(buffer(bytes)));
        }
    }

    @Test
    void hotspots() {
        HotspotsPayload payload = new HotspotsPayload(List.of(new HotspotsPayload.Hotspot(9,
            new ScreenRectangle(-80, 35, 105, 18), new ScreenRectangle(-17, 37, 39, 14))));
        FriendlyByteBuf written = new FriendlyByteBuf(Unpooled.buffer());
        HotspotsPayload.CODEC.encode(written, payload);
        assertEquals(HOTSPOTS, ByteBufUtil.hexDump(written));
        assertEquals(payload, HotspotsPayload.CODEC.decode(buffer(HOTSPOTS)));
    }

    @Test
    void hotspotsOfANewerServerAreIgnored() {
        FriendlyByteBuf newer = buffer("02" + HOTSPOTS.substring(2) + "abcdef");
        assertEquals(new HotspotsPayload(List.of()), HotspotsPayload.CODEC.decode(newer));
        assertEquals(0, newer.readableBytes());
    }
}
