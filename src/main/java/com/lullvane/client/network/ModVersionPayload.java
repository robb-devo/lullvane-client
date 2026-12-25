package com.lullvane.client.network;

import com.lullvane.client.LullvaneClient;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Client to server: which version of this mod the player has. What a version can do, the server sees from the channels it
 * listens on.
 */
public record ModVersionPayload(String version) implements CustomPacketPayload {
    public static final Type<ModVersionPayload> TYPE = new Type<>(LullvaneClient.id("hello"));
    public static final StreamCodec<FriendlyByteBuf, ModVersionPayload> CODEC =
        StreamCodec.ofMember(ModVersionPayload::write, ModVersionPayload::read);

    private static final int VERSION = 1;
    private static final int MAX_LENGTH = 32;

    private static ModVersionPayload read(FriendlyByteBuf buffer) {
        buffer.readByte();
        return new ModVersionPayload(buffer.readUtf(MAX_LENGTH));
    }

    private void write(FriendlyByteBuf buffer) {
        buffer.writeByte(VERSION);
        buffer.writeUtf(version, MAX_LENGTH);
    }

    @Override
    public Type<ModVersionPayload> type() {
        return TYPE;
    }
}
