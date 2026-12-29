package com.lullvane.client.mixin;

import com.lullvane.client.gui.loading.JoinLayer;
import com.lullvane.client.gui.loading.JoinScreens;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Hands the status line of these two screens, which is no widget, to the layer on top of them. */
@Mixin({ConnectScreen.class, LevelLoadingScreen.class})
abstract class JoinStatusMixin {
    @WrapOperation(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;"
        + "centeredText(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;III)V"))
    private void lullvane$showStatus(GuiGraphicsExtractor graphics, Font font, Component status, int x, int y, int color, Operation<Void> original) {
        JoinLayer layer = JoinScreens.layerOf((Screen) (Object) this);
        if (layer == null) {
            original.call(graphics, font, status, x, y, color);
        } else {
            layer.setStatus(status);
        }
    }
}
