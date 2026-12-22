package com.lullvane.client.mixin;

import com.lullvane.client.gui.loading.LoadingScreen;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** Draws the {@link LoadingScreen} where Minecraft draws its logo. */
@Mixin(LoadingOverlay.class)
abstract class LoadingOverlayMixin {
    @Shadow
    private float currentProgress;

    /** Null leaves everything to Minecraft. */
    @Unique
    @Nullable
    private final LoadingScreen lullvane$loadingScreen = LoadingScreen.create();

    @WrapWithCondition(method = "render", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/gui/GuiGraphics;fill(Lnet/minecraft/client/renderer/RenderType;IIIII)V"))
    private boolean lullvane$hideBackground(GuiGraphics graphics, RenderType type, int left, int top, int right, int bottom, int color) {
        return lullvane$loadingScreen == null;
    }

    /** Minecraft sets the opacity of its logo here, which is just how much of the screen below is covered. */
    @WrapOperation(method = "render", at = @At(value = "INVOKE", ordinal = 0,
        target = "Lnet/minecraft/client/gui/GuiGraphics;setColor(FFFF)V"))
    private void lullvane$render(GuiGraphics graphics, float red, float green, float blue, float opacity, Operation<Void> original,
                                 @Local(argsOnly = true) float partialTick) {
        if (lullvane$loadingScreen == null) {
            original.call(graphics, red, green, blue, opacity);
        } else {
            lullvane$loadingScreen.render(graphics, opacity, partialTick);
        }
    }

    @WrapWithCondition(method = "render", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/gui/GuiGraphics;blit(Lnet/minecraft/resources/ResourceLocation;IIIIFFIIII)V"))
    private boolean lullvane$hideLogo(GuiGraphics graphics, ResourceLocation texture, int x, int y, int width, int height,
                                      float u, float v, int uWidth, int vHeight, int textureWidth, int textureHeight) {
        return lullvane$loadingScreen == null;
    }

    @WrapOperation(method = "render", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/gui/screens/LoadingOverlay;drawProgressBar(Lnet/minecraft/client/gui/GuiGraphics;IIIIF)V"))
    private void lullvane$renderProgress(LoadingOverlay overlay, GuiGraphics graphics, int left, int top, int right, int bottom,
                                         float opacity, Operation<Void> original) {
        if (lullvane$loadingScreen == null) {
            original.call(overlay, graphics, left, top, right, bottom, opacity);
        } else {
            lullvane$loadingScreen.renderProgress(graphics, currentProgress, opacity);
        }
    }
}
