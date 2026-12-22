package com.lullvane.client.network;

import com.lullvane.client.LullvaneClient;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Client to server: whether the player holds the sprint key on a mount.
 *
 * @param pressed false also when the player got off
 */
public record SprintPayload(boolean pressed) implements CustomPacketPayload {
    public static final Type<SprintPayload> TYPE = new Type<>(LullvaneClient.id("sprint"));

    private static final byte VERSION = 1;

    public static final StreamCodec<ByteBuf, SprintPayload> CODEC = StreamCodec.composite(
        ByteBufCodecs.BYTE, payload -> VERSION,
        ByteBufCodecs.BOOL, SprintPayload::pressed,
        (version, pressed) -> new SprintPayload(pressed));

    @Override
    public Type<SprintPayload> type() {
        return TYPE;
    }
}
