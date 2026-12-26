package com.lullvane.client.mixin;

import com.lullvane.client.render.IdleCamera;
import net.minecraft.client.gui.Gui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Clears the picture while the camera goes round the player. */
@Mixin(Gui.class)
abstract class GuiMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void lullvane$hide(CallbackInfo callback) {
        if (IdleCamera.isOn()) {
            callback.cancel();
        }
    }
}
