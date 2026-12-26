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
    private static final String AREA = "07"
        + "ffe7" + "0011" + "0018" + "0012"
        + "ffe7" + "0013" + "0018" + "000e"
        + "4cfff4dc" + "b4d9ae52"
        + "06" + "224869" + "2122" + "20";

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
    void idleCamera() {
        for (boolean active : new boolean[] {false, true}) {
            String bytes = active ? "0101" : "0100";
            FriendlyByteBuf written = new FriendlyByteBuf(Unpooled.buffer());
            IdleCameraPayload.CODEC.encode(written, new IdleCameraPayload(active));
            assertEquals(bytes, ByteBufUtil.hexDump(written));
            assertEquals(new IdleCameraPayload(active), IdleCameraPayload.CODEC.decode(buffer(bytes + "abcdef")));
        }
        assertEquals(new IdleCameraPayload(false), IdleCameraPayload.CODEC.decode(buffer("02" + "abcdef")));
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

    private static AreasPayload areas() {
        return new AreasPayload(42, List.of(new AreasPayload.Area(7, new ScreenRectangle(-25, 17, 24, 18),
            new ScreenRectangle(-25, 19, 24, 14), 0x4CFFF4DC, 0xB4D9AE52, "\"Hi!\" ")));
    }

    @Test
    void menuAreas() {
        String bytes = "01" + "2a" + "01" + "20" + AREA;
        FriendlyByteBuf written = new FriendlyByteBuf(Unpooled.buffer());
        AreasPayload.CODEC.encode(written, areas());
        assertEquals(bytes, ByteBufUtil.hexDump(written));
        assertEquals(areas(), AreasPayload.CODEC.decode(buffer(bytes)));
    }

    @Test
    void whatANewerServerAddsToMenuAreasIsSkipped() {
        FriendlyByteBuf newer = buffer("01" + "2a" + "01" + "22" + AREA + "beef" + "abcdef");
        assertEquals(areas(), AreasPayload.CODEC.decode(newer));
        assertEquals(0, newer.readableBytes());
        assertEquals(List.of(), AreasPayload.CODEC.decode(buffer("02" + "abcdef")).areas());
    }

    @Test
    void areaClick() {
        String bytes = "01" + "2a" + "07" + "01" + "01";
        AreaClickPayload payload = new AreaClickPayload(42, 7, 1, true);
        FriendlyByteBuf written = new FriendlyByteBuf(Unpooled.buffer());
        AreaClickPayload.CODEC.encode(written, payload);
        assertEquals(bytes, ByteBufUtil.hexDump(written));
        assertEquals(payload, AreaClickPayload.CODEC.decode(buffer(bytes)));
    }

    @Test
    void effect() {
        String bytes = "01" + "05" + "7368616b65" + "3f000000" + "0a";
        EffectPayload payload = new EffectPayload(EffectPayload.SHAKE, 0.5F, 10);
        FriendlyByteBuf written = new FriendlyByteBuf(Unpooled.buffer());
        EffectPayload.CODEC.encode(written, payload);
        assertEquals(bytes, ByteBufUtil.hexDump(written));
        assertEquals(payload, EffectPayload.CODEC.decode(buffer(bytes + "abcdef")));
        assertEquals("", EffectPayload.CODEC.decode(buffer("02" + "abcdef")).effect());
    }

    @Test
    void modVersion() {
        String bytes = "01" + "05" + "322e302e34";
        FriendlyByteBuf written = new FriendlyByteBuf(Unpooled.buffer());
        ModVersionPayload.CODEC.encode(written, new ModVersionPayload("2.0.4"));
        assertEquals(bytes, ByteBufUtil.hexDump(written));
        assertEquals(new ModVersionPayload("2.0.4"), ModVersionPayload.CODEC.decode(buffer(bytes)));
    }
}
