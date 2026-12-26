package com.lullvane.client.mixin;

import com.lullvane.client.render.IdleCamera;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** No hand and no outline of a block while the camera is not in the player's eyes. */
@Mixin(GameRenderer.class)
abstract class GameRendererMixin {
    @Inject(method = "renderItemInHand", at = @At("HEAD"), cancellable = true)
    private void lullvane$hideHand(CallbackInfo callback) {
        if (IdleCamera.hidesHand()) {
            callback.cancel();
        }
    }

    @ModifyReturnValue(method = "shouldRenderBlockOutline", at = @At("RETURN"))
    private boolean lullvane$hideOutline(boolean shown) {
        return shown && !IdleCamera.hidesHand();
    }
}
