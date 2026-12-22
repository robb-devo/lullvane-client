package com.lullvane.client.network;

import com.lullvane.client.LullvaneClient;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.List;

/** Client to server: the keys the player uses, so that hints on the server name the right ones. */
public record KeyBindingsPayload(List<Key> keys) implements CustomPacketPayload {
    public static final Type<KeyBindingsPayload> TYPE = new Type<>(LullvaneClient.id("keys"));

    static final int MAX_LABEL_LENGTH = 48;
    private static final byte VERSION = 1;
    private static final int MAX_NAME_LENGTH = 64;
    private static final int MAX_KEYS = 64;

    public static final StreamCodec<ByteBuf, KeyBindingsPayload> CODEC = StreamCodec.composite(
        ByteBufCodecs.BYTE, payload -> VERSION,
        Key.CODEC.apply(ByteBufCodecs.list(MAX_KEYS)), KeyBindingsPayload::keys,
        (version, keys) -> new KeyBindingsPayload(keys));

    @Override
    public Type<KeyBindingsPayload> type() {
        return TYPE;
    }

    /**
     * @param binding the action, such as {@code key.sneak}
     * @param key     the key bound to it, such as {@code key.keyboard.left.shift}
     * @param label   what the player calls that key, in their language
     */
    public record Key(String binding, String key, String label) {
        static final StreamCodec<ByteBuf, Key> CODEC = StreamCodec.composite(
            ByteBufCodecs.stringUtf8(MAX_NAME_LENGTH), Key::binding,
            ByteBufCodecs.stringUtf8(MAX_NAME_LENGTH), Key::key,
            ByteBufCodecs.stringUtf8(MAX_LABEL_LENGTH), Key::label,
            Key::new);
    }
}
