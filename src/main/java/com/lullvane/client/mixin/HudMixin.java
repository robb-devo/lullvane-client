package com.lullvane.client.mixin;

import com.lullvane.client.render.IdleCamera;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Clears the picture while the camera goes round the player. */
@Mixin(Hud.class)
abstract class HudMixin {
    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    private void lullvane$hide(CallbackInfo callback) {
        if (IdleCamera.isOn()) {
            callback.cancel();
        }
    }
}
