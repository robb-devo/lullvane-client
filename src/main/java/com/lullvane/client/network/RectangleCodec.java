package com.lullvane.client.network;

import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.network.FriendlyByteBuf;

/** A part of a menu as both messages about clickable places send it: x, y, width and height as shorts, in GUI units. */
final class RectangleCodec {
    private RectangleCodec() {
    }

    static ScreenRectangle read(FriendlyByteBuf buffer) {
        return new ScreenRectangle(buffer.readShort(), buffer.readShort(), buffer.readShort(), buffer.readShort());
    }

    static void write(FriendlyByteBuf buffer, ScreenRectangle rectangle) {
        buffer.writeShort(rectangle.left());
        buffer.writeShort(rectangle.top());
        buffer.writeShort(rectangle.width());
        buffer.writeShort(rectangle.height());
    }
}
