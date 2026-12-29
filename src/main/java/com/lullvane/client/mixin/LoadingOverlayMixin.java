package com.lullvane.client.mixin;

import com.lullvane.client.gui.loading.LoadingScreen;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** Draws the {@link LoadingScreen} where Minecraft draws its logo. */
@Mixin(LoadingOverlay.class)
abstract class LoadingOverlayMixin {
    @Unique
    private static final String LOGO = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;"
        + "blit(Lnet/minecraft/client/gui/GuiPipeline;Lnet/minecraft/resources/Identifier;IIFFIIIIIII)V";

    @Shadow
    private float currentProgress;

    /** Null leaves everything to Minecraft. */
    @Unique
    @Nullable
    private final LoadingScreen lullvane$loadingScreen = LoadingScreen.create();

    @WrapWithCondition(method = "extractRenderState", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fill(IIIII)V"))
    private boolean lullvane$hideBackground(GuiGraphicsExtractor graphics, int left, int top, int right, int bottom, int color) {
        return lullvane$loadingScreen == null;
    }

    /** The opacity of Minecraft's logo is just how much of the screen below is covered. It comes in two halves; ours only once. */
    @WrapOperation(method = "extractRenderState", at = @At(value = "INVOKE", ordinal = 0, target = LOGO))
    private void lullvane$render(GuiGraphicsExtractor graphics, GuiPipeline pipeline, Identifier texture, int x, int y, float u, float v,
                                 int width, int height, int uWidth, int vHeight, int textureWidth, int textureHeight, int color,
                                 Operation<Void> original, @Local(name = "logoAlpha") float opacity) {
        if (lullvane$loadingScreen == null) {
            original.call(graphics, pipeline, texture, x, y, u, v, width, height, uWidth, vHeight, textureWidth, textureHeight, color);
        } else {
            lullvane$loadingScreen.render(graphics, opacity, graphics.partialTicks());
        }
    }

    @WrapWithCondition(method = "extractRenderState", at = @At(value = "INVOKE", ordinal = 1, target = LOGO))
    private boolean lullvane$hideLogo(GuiGraphicsExtractor graphics, GuiPipeline pipeline, Identifier texture, int x, int y, float u, float v,
                                      int width, int height, int uWidth, int vHeight, int textureWidth, int textureHeight, int color) {
        return lullvane$loadingScreen == null;
    }

    @WrapOperation(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/LoadingOverlay;"
        + "extractProgressBar(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIIIF)V"))
    private void lullvane$renderProgress(LoadingOverlay overlay, GuiGraphicsExtractor graphics, int left, int top, int right, int bottom,
                                         float opacity, Operation<Void> original) {
        if (lullvane$loadingScreen == null) {
            original.call(overlay, graphics, left, top, right, bottom, opacity);
        } else {
            lullvane$loadingScreen.renderProgress(graphics, currentProgress, opacity);
        }
    }
}
