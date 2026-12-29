package com.lullvane.client.gui;

import com.lullvane.client.LullvaneClient;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * The LULLVANE wordmark at a place on the screen.
 *
 * @param scale window pixels per pixel of the picture; whole numbers keep it crisp
 */
public record Wordmark(float x, float y, float scale) {
    private static final Identifier TEXTURE = LullvaneClient.id("textures/gui/wordmark.png");
    private static final int WIDTH = 104;
    private static final int HEIGHT = 15;

    public static int scaleFor(int width) {
        return Math.max(1, width / WIDTH);
    }

    public static Wordmark centered(int centerX, int centerY, int width) {
        int scale = scaleFor(width);
        return new Wordmark(centerX - WIDTH * scale / 2, centerY - HEIGHT * scale / 2, scale);
    }

    public int height() {
        return Math.round(HEIGHT * scale);
    }

    /** A place on the way from here to {@code other}. */
    public Wordmark towards(Wordmark other, float progress) {
        return new Wordmark(Mth.lerp(progress, x, other.x), Mth.lerp(progress, y, other.y), Mth.lerp(progress, scale, other.scale));
    }

    public void render(GuiGraphicsExtractor graphics, float opacity) {
        graphics.pose().pushMatrix();
        graphics.pose().translate(x, y);
        graphics.pose().scale(scale, scale);
        graphics.blit(GuiPipeline.TEXTURED, TEXTURE, 0, 0, 0, 0, WIDTH, HEIGHT, WIDTH, HEIGHT, Palette.fade(Palette.WHITE, opacity));
        graphics.pose().popMatrix();
    }
}
