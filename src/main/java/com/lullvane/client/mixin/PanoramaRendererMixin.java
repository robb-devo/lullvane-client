package com.lullvane.client.mixin;

import com.lullvane.client.gui.HubPanorama;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.PanoramaRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The hub in place of the one panorama all of Minecraft's menus share. Panoramas of other mods stay as they are. */
@Mixin(PanoramaRenderer.class)
abstract class PanoramaRendererMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void lullvane$renderHub(GuiGraphicsExtractor graphics, int width, int height, float opacity, float partialTick, CallbackInfo callback) {
        if ((Object) this == Screen.PANORAMA && HubPanorama.isEnabled()) {
            HubPanorama.render(graphics, width, height, opacity, partialTick);
            callback.cancel();
        }
    }
}
