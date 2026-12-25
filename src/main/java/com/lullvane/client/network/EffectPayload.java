package com.lullvane.client.network;

import com.lullvane.client.LullvaneClient;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server to client: something to see that Minecraft has no message for. The message is a version byte, the effect's name,
 * its strength from 0 to 1 and its length in ticks. A name this version does not know does nothing.
 */
public record EffectPayload(String effect, float strength, int ticks) implements CustomPacketPayload {
    public static final Type<EffectPayload> TYPE = new Type<>(LullvaneClient.id("effect"));
    public static final StreamCodec<FriendlyByteBuf, EffectPayload> CODEC = StreamCodec.ofMember(EffectPayload::write, EffectPayload::read);

    /** The camera trembles. */
    public static final String SHAKE = "shake";

    private static final int VERSION = 1;
    private static final EffectPayload UNKNOWN = new EffectPayload("", 0.0F, 0);

    private static EffectPayload read(FriendlyByteBuf buffer) {
        EffectPayload payload = buffer.readByte() == VERSION
            ? new EffectPayload(buffer.readUtf(), buffer.readFloat(), buffer.readVarInt()) : UNKNOWN;
        buffer.skipBytes(buffer.readableBytes());
        return payload;
    }

    private void write(FriendlyByteBuf buffer) {
        buffer.writeByte(VERSION);
        buffer.writeUtf(effect);
        buffer.writeFloat(strength);
        buffer.writeVarInt(ticks);
    }

    @Override
    public Type<EffectPayload> type() {
        return TYPE;
    }
}
