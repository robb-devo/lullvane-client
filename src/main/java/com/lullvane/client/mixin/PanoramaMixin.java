package com.lullvane.client.mixin;

import com.lullvane.client.gui.HubPanorama;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.Panorama;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The hub in place of the one panorama all of Minecraft's menus share. */
@Mixin(Panorama.class)
abstract class PanoramaMixin {
    @Shadow
    private boolean shouldSpin;

    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    private void lullvane$renderHub(GuiGraphicsExtractor graphics, int width, int height, CallbackInfo callback) {
        if (HubPanorama.isEnabled()) {
            HubPanorama.render(graphics, width, height, 1.0F, shouldSpin ? graphics.partialTicks() : 0.0F);
            callback.cancel();
        }
    }
}
