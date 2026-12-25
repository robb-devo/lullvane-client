package com.lullvane.client.network;

import com.lullvane.client.LullvaneClient;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.ArrayList;
import java.util.List;

/**
 * Server to client: areas in or beside a menu that can be clicked. The server decides what a click does
 * ({@link AreaClickPayload}), so a new button needs no new version of the mod.
 *
 * <p>The message is a version byte, the container id and a list. Every area begins with its length in bytes, and whatever
 * follows the fields known here is skipped: a later server can say more without locking anybody out. Positions are GUI
 * units from the top left corner of the menu.
 */
public record AreasPayload(int containerId, List<Area> areas) implements CustomPacketPayload {
    public static final Type<AreasPayload> TYPE = new Type<>(LullvaneClient.id("areas"));
    public static final StreamCodec<FriendlyByteBuf, AreasPayload> CODEC = StreamCodec.ofMember(AreasPayload::write, AreasPayload::read);

    private static final int VERSION = 1;
    private static final int NO_CONTAINER = -1;
    private static final int MAX_AREAS = 256;

    private static AreasPayload read(FriendlyByteBuf buffer) {
        int containerId = NO_CONTAINER;
        List<Area> areas = new ArrayList<>();
        if (buffer.readByte() == VERSION) {
            containerId = buffer.readVarInt();
            int count = Math.min(buffer.readVarInt(), MAX_AREAS);
            for (int i = 0; i < count; i++) {
                int end = buffer.readVarInt() + buffer.readerIndex();
                areas.add(Area.read(buffer));
                buffer.readerIndex(end);
            }
        }
        buffer.skipBytes(buffer.readableBytes());
        return new AreasPayload(containerId, List.copyOf(areas));
    }

    private void write(FriendlyByteBuf buffer) {
        buffer.writeByte(VERSION);
        buffer.writeVarInt(containerId);
        buffer.writeVarInt(areas.size());
        for (Area area : areas) {
            FriendlyByteBuf entry = new FriendlyByteBuf(buffer.alloc().buffer());
            area.write(entry);
            buffer.writeVarInt(entry.readableBytes());
            buffer.writeBytes(entry);
            entry.release();
        }
    }

    @Override
    public Type<AreasPayload> type() {
        return TYPE;
    }

    /**
     * @param id      what the server calls it
     * @param area    where it takes the mouse
     * @param glow    what lights up under the mouse
     * @param fill    the colour of that light, ARGB; 0 for none
     * @param edge    the colour of a line above and below it, ARGB; 0 for none
     * @param tooltip a text component as JSON, or nothing
     */
    public record Area(int id, ScreenRectangle area, ScreenRectangle glow, int fill, int edge, String tooltip) {
        private static Area read(FriendlyByteBuf buffer) {
            return new Area(buffer.readVarInt(), HotspotsPayload.readArea(buffer), HotspotsPayload.readArea(buffer),
                buffer.readInt(), buffer.readInt(), buffer.readUtf());
        }

        private void write(FriendlyByteBuf buffer) {
            buffer.writeVarInt(id);
            HotspotsPayload.writeArea(buffer, area);
            HotspotsPayload.writeArea(buffer, glow);
            buffer.writeInt(fill);
            buffer.writeInt(edge);
            buffer.writeUtf(tooltip);
        }
    }
}
