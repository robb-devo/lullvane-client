package com.lullvane.client.network;

import com.lullvane.client.LullvaneClient;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Client to server: a click on one of the areas that the server has named ({@link AreasPayload}).
 *
 * @param button 0 for the left mouse button, 1 for the right one
 * @param shift  whether Shift was held
 */
public record AreaClickPayload(int containerId, int area, int button, boolean shift) implements CustomPacketPayload {
    public static final Type<AreaClickPayload> TYPE = new Type<>(LullvaneClient.id("area_click"));
    public static final StreamCodec<FriendlyByteBuf, AreaClickPayload> CODEC =
        StreamCodec.ofMember(AreaClickPayload::write, AreaClickPayload::read);

    private static final int VERSION = 1;

    private static AreaClickPayload read(FriendlyByteBuf buffer) {
        buffer.readByte();
        return new AreaClickPayload(buffer.readVarInt(), buffer.readVarInt(), buffer.readByte(), buffer.readBoolean());
    }

    private void write(FriendlyByteBuf buffer) {
        buffer.writeByte(VERSION);
        buffer.writeVarInt(containerId);
        buffer.writeVarInt(area);
        buffer.writeByte(button);
        buffer.writeBoolean(shift);
    }

    @Override
    public Type<AreaClickPayload> type() {
        return TYPE;
    }
}
