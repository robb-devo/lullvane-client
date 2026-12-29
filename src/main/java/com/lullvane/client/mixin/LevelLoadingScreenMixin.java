package com.lullvane.client.mixin;

import com.lullvane.client.gui.loading.JoinScreens;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Our layer has a line of its own that moves, so Minecraft's green one stays away. */
@Mixin(LevelLoadingScreen.class)
abstract class LevelLoadingScreenMixin {
    @WrapWithCondition(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/LevelLoadingScreen;"
        + "drawProgressBar(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIIIF)V"))
    private boolean lullvane$hideProgress(LevelLoadingScreen screen, GuiGraphicsExtractor graphics, int left, int top, int width, int height,
                                          float progress) {
        return JoinScreens.layerOf((Screen) (Object) this) == null;
    }
}
