package com.lullvane.client.gui.loading;

import com.lullvane.client.config.LullvaneConfig;
import com.lullvane.client.gui.Glide;
import com.lullvane.client.gui.HubPanorama;
import com.lullvane.client.gui.Palette;
import com.lullvane.client.gui.TextStyle;
import com.lullvane.client.gui.WindowPixels;
import com.lullvane.client.gui.Wordmark;
import com.lullvane.client.gui.screen.LullvaneTitleScreen;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * What Minecraft's loading overlay shows instead of the red picture with the Mojang logo. The overlay itself, its timing
 * and the loading stay as they are.
 */
public final class LoadingScreen {
    /** In front of everything the screen below has drawn. */
    private static final int DEPTH = 1000;
    private static final int WORDMARK_WIDTH = 640;
    private static final float WORDMARK_CENTER = 0.43F;
    private static final int BAR_WIDTH = 340;
    private static final int BAR_GAP = 56;
    private static final int TIP_BOTTOM = 56;
    private static final int TIP_WIDTH = 980;
    private static final float UPPER_SHADE = 0.2F;
    private static final float LOWER_SHADE = 0.75F;

    private final Minecraft minecraft = Minecraft.getInstance();
    private float coverage;

    private LoadingScreen() {
    }

    /** Null when the player prefers Minecraft's own. */
    @Nullable
    public static LoadingScreen create() {
        return LullvaneConfig.get().loadingScreen ? new LoadingScreen() : null;
    }

    /** @param coverage how much of the screen below is hidden, from 0 to 1 */
    public void render(GuiGraphics graphics, float coverage, float partialTick) {
        this.coverage = Glide.ease(coverage);
        // Minecraft has just set up blending for its logo, which it adds to the red.
        RenderSystem.defaultBlendFunc();
        if (JoinScreens.layerOf(minecraft.screen) != null) {
            // The server's resource pack is loading: the photo simply stays. While it fades, Minecraft has drawn it already.
            if (coverage == 1) {
                minecraft.screen.render(graphics, 0, 0, partialTick);
            }
            return;
        }

        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, DEPTH);
        // On the very first start nothing moves before the player has seen the accessibility settings, as in Minecraft.
        float motion = minecraft.options.onboardAccessibility ? 0 : partialTick;
        HubPanorama.render(graphics, graphics.guiWidth(), graphics.guiHeight(), this.coverage, motion);
        WindowPixels.begin(graphics);
        int width = WindowPixels.windowWidth();
        int height = WindowPixels.windowHeight();
        graphics.fillGradient(0, 0, width, height,
            Palette.fade(Palette.INK, UPPER_SHADE * this.coverage), Palette.fade(Palette.INK, LOWER_SHADE * this.coverage));
        if (minecraft.screen instanceof LullvaneTitleScreen title) {
            title.wordmark().towards(wordmark(), this.coverage).render(graphics, 1);
        } else {
            wordmark().render(graphics, this.coverage);
        }
        WindowPixels.end(graphics);
        graphics.pose().popPose();
    }

    private static Wordmark wordmark() {
        int width = WindowPixels.windowWidth();
        return Wordmark.centered(width / 2, Math.round(WindowPixels.windowHeight() * WORDMARK_CENTER),
            Math.min(width / 2, WindowPixels.px(WORDMARK_WIDTH)));
    }

    /** Called after {@link #render}, for as long as there is something to load and a second longer to fade out. */
    public void renderProgress(GuiGraphics graphics, float progress, float opacity) {
        JoinLayer layer = JoinScreens.layerOf(minecraft.screen);
        if (layer != null) {
            layer.setProgress(progress);
            return;
        }
        float shown = opacity * coverage;
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, DEPTH);
        WindowPixels.begin(graphics);
        int centerX = WindowPixels.windowWidth() / 2;
        Wordmark wordmark = wordmark();
        int barLeft = centerX - WindowPixels.px(BAR_WIDTH) / 2;
        int barWidth = WindowPixels.px(BAR_WIDTH);
        int barTop = Math.round(wordmark.y()) + wordmark.height() + WindowPixels.px(BAR_GAP);
        int barBottom = barTop + WindowPixels.px(2);
        graphics.fill(barLeft, barTop, barLeft + barWidth, barBottom, Palette.fade(Palette.LINE, shown));
        graphics.fill(barLeft, barTop, barLeft + Math.round(barWidth * progress), barBottom, Palette.fade(Palette.BRASS, shown));

        int tipWidth = Math.min(WindowPixels.windowWidth() - 2 * WindowPixels.px(TIP_BOTTOM), WindowPixels.px(TIP_WIDTH));
        List<FormattedCharSequence> tip = TextStyle.BODY.wrapEvenly(Tips.current(), tipWidth);
        int y = WindowPixels.windowHeight() - WindowPixels.px(TIP_BOTTOM) - tip.size() * TextStyle.BODY.lineHeight();
        for (FormattedCharSequence line : tip) {
            TextStyle.BODY.draw(graphics, line, centerX - TextStyle.BODY.width(line) / 2, y,
                Palette.fade(Palette.TEXT, shown * Tips.opacity()));
            y += TextStyle.BODY.lineHeight();
        }
        WindowPixels.end(graphics);
        graphics.pose().popPose();
    }
}
