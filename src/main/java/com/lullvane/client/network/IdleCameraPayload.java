package com.lullvane.client.network;

import com.lullvane.client.LullvaneClient;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Both ways: the camera that goes round a player who stands still. The server says when it may begin and when it has to end;
 * the mod says when it has ended it by itself, always with {@code false}. A version it does not know ends it.
 */
public record IdleCameraPayload(boolean active) implements CustomPacketPayload {
    public static final Type<IdleCameraPayload> TYPE = new Type<>(LullvaneClient.id("idle"));
    public static final StreamCodec<FriendlyByteBuf, IdleCameraPayload> CODEC =
        StreamCodec.ofMember(IdleCameraPayload::write, IdleCameraPayload::read);

    private static final int VERSION = 1;

    private static IdleCameraPayload read(FriendlyByteBuf buffer) {
        IdleCameraPayload payload = new IdleCameraPayload(buffer.readByte() == VERSION && buffer.readBoolean());
        buffer.skipBytes(buffer.readableBytes());
        return payload;
    }

    private void write(FriendlyByteBuf buffer) {
        buffer.writeByte(VERSION);
        buffer.writeBoolean(active);
    }

    @Override
    public Type<IdleCameraPayload> type() {
        return TYPE;
    }
}
