package com.lullvane.client.network;

import com.lullvane.client.LullvaneClient;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.ArrayList;
import java.util.List;

/**
 * Server to client: areas of a menu that act like one of its slots.
 *
 * <p>The message is a version byte, a count byte and eleven shorts per hotspot: the slot, the area that takes the mouse
 * (x, y, width, height), the area that lights up (the same four) and two spare ones. Positions are GUI units from the
 * top left corner of the menu.
 */
public record HotspotsPayload(List<Hotspot> hotspots) implements CustomPacketPayload {
    public static final Type<HotspotsPayload> TYPE = new Type<>(LullvaneClient.id("hotspots"));
    public static final StreamCodec<FriendlyByteBuf, HotspotsPayload> CODEC =
        StreamCodec.ofMember(HotspotsPayload::write, HotspotsPayload::read);

    private static final int VERSION = 1;
    private static final int SPARE_SHORTS = 2;

    private static HotspotsPayload read(FriendlyByteBuf buffer) {
        List<Hotspot> hotspots = new ArrayList<>();
        if (buffer.readByte() == VERSION) {
            int count = buffer.readUnsignedByte();
            for (int i = 0; i < count; i++) {
                hotspots.add(new Hotspot(buffer.readShort(), readArea(buffer), readArea(buffer)));
                buffer.skipBytes(SPARE_SHORTS * Short.BYTES);
            }
        } else {
            // A newer server: better no hotspots than wrong ones.
            buffer.skipBytes(buffer.readableBytes());
        }
        return new HotspotsPayload(List.copyOf(hotspots));
    }

    private void write(FriendlyByteBuf buffer) {
        buffer.writeByte(VERSION);
        buffer.writeByte(hotspots.size());
        for (Hotspot hotspot : hotspots) {
            buffer.writeShort(hotspot.slot());
            writeArea(buffer, hotspot.area());
            writeArea(buffer, hotspot.glow());
            buffer.writeZero(SPARE_SHORTS * Short.BYTES);
        }
    }

    private static ScreenRectangle readArea(FriendlyByteBuf buffer) {
        return new ScreenRectangle(buffer.readShort(), buffer.readShort(), buffer.readShort(), buffer.readShort());
    }

    private static void writeArea(FriendlyByteBuf buffer, ScreenRectangle area) {
        buffer.writeShort(area.left());
        buffer.writeShort(area.top());
        buffer.writeShort(area.width());
        buffer.writeShort(area.height());
    }

    @Override
    public Type<HotspotsPayload> type() {
        return TYPE;
    }

    public record Hotspot(int slot, ScreenRectangle area, ScreenRectangle glow) {
    }
}
