package com.lullvane.client.mixin;

import com.lullvane.client.render.IdleCamera;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Every key brings the player's own view back, except the one for a screenshot. */
@Mixin(KeyboardHandler.class)
abstract class KeyboardHandlerMixin {
    @Shadow
    @Final
    private Minecraft minecraft;

    @Inject(method = "keyPress", at = @At("HEAD"))
    private void lullvane$wake(long window, int action, KeyEvent event, CallbackInfo callback) {
        if (action == InputConstants.PRESS && event.key() != InputConstants.UNKNOWN.getValue() && window == minecraft.getWindow().handle()
            && !minecraft.options.keyScreenshot.matches(event)) {
            IdleCamera.wake();
        }
    }
}
