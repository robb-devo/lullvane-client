package com.lullvane.client.gui;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * The column on the left that starts with the wordmark and a thin line. The title screen and the joining screens share
 * it, so nothing moves on the way from one to the other.
 */
public record MenuColumn(int left, int width) {
    private static final int LEFT = 150;
    private static final int MIN_LEFT = 28;
    private static final float LEFT_SHARE = 0.075F;
    private static final int WIDTH = 420;
    private static final int MIN_WIDTH = 250;
    private static final int RULE_GAP = 34;
    private static final int SHADE_REACH = 380;
    private static final float SHADE = 0.82F;

    public static MenuColumn ofWindow() {
        int left = Math.min(Math.round(WindowPixels.windowWidth() * LEFT_SHARE), WindowPixels.px(LEFT));
        return new MenuColumn(Math.max(MIN_LEFT, left), Math.max(MIN_WIDTH, WindowPixels.px(WIDTH)));
    }

    public Wordmark wordmark(int top) {
        return new Wordmark(left, top, Wordmark.scaleFor(width));
    }

    /** The height of the wordmark with the line under it, up to where the content starts. */
    public int headHeight() {
        return wordmark(0).height() + 2 * WindowPixels.px(RULE_GAP);
    }

    public int ruleTop(int headTop) {
        return headTop + headHeight() - WindowPixels.px(RULE_GAP);
    }

    /** Darkens the picture behind the column. */
    public void renderShade(GuiGraphicsExtractor graphics, float opacity) {
        Shapes.fillGradientAcross(graphics, 0, 0, left + width + WindowPixels.px(SHADE_REACH), WindowPixels.windowHeight(),
            Palette.fade(Palette.INK, SHADE * opacity), Palette.fade(Palette.INK, 0));
    }
}
