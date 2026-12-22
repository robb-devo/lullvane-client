package com.lullvane.client.gui;

import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;

/** Ink, brass and warm paper: the colours of everything Lullvane draws, on the server as well as here. */
public final class Palette {
    public static final int INK = 0xFF16100B;
    public static final int INK_LIGHT = 0xFF241A13;
    public static final int BRASS = 0xFFD9A441;
    public static final int BRASS_LIGHT = 0xFFF4D27A;
    public static final int WHITE = 0xFFFFFFFF;
    public static final int TEXT = 0xFFF1E7D2;
    public static final int TEXT_DIM = 0xFFB9A98B;
    public static final int TEXT_FAINT = 0xFF7F725F;

    /** A large panel. */
    public static final int SHEET = 0xF2160F0A;
    /** A small plate on a picture. */
    public static final int GLASS = 0xC0160F0A;
    public static final int GLASS_LIGHT = 0xE0241A13;
    /** Behind whatever the mouse or the keyboard is on. */
    public static final int HIGHLIGHT = 0x18F4D27A;
    public static final int LINE = 0x40D9A441;
    public static final int TRACK = 0x40FFFFFF;
    public static final int BOX = 0x90FFFFFF;

    private Palette() {
    }

    /** The colour with its own opacity multiplied by {@code opacity}. */
    public static int fade(int color, float opacity) {
        int alpha = Math.round(FastColor.ARGB32.alpha(color) * Mth.clamp(opacity, 0, 1));
        return FastColor.ARGB32.color(alpha, color);
    }

    public static int mix(float amount, int from, int to) {
        return FastColor.ARGB32.lerp(Mth.clamp(amount, 0, 1), from, to);
    }
}
