package com.lullvane.client.mixin;

import com.lullvane.client.render.AimedWeapon;
import com.lullvane.client.render.IdleCamera;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Calms the mouse down while the player looks through sights, and hears when they are back at it. */
@Mixin(MouseHandler.class)
abstract class MouseHandlerMixin {
    @Shadow
    @Final
    private Minecraft minecraft;

    @WrapOperation(method = "turnPlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"))
    private void lullvane$aim(LocalPlayer player, double yaw, double pitch, Operation<Void> original) {
        if (yaw != 0 || pitch != 0) {
            IdleCamera.wake();
        }
        double speed = AimedWeapon.mouseSpeed(minecraft);
        original.call(player, yaw * speed, pitch * speed);
    }

    /** The click that brings the player's own view back was not meant for what they cannot see. */
    @Inject(method = "onButton", at = @At("HEAD"), cancellable = true)
    private void lullvane$wakeByClick(long window, MouseButtonInfo button, int action, CallbackInfo callback) {
        if (action == InputConstants.PRESS && window == minecraft.getWindow().handle() && minecraft.gui.screen() == null && IdleCamera.isOn()) {
            IdleCamera.wake();
            callback.cancel();
        }
    }

    @Inject(method = "onScroll", at = @At("HEAD"))
    private void lullvane$wakeByWheel(CallbackInfo callback) {
        IdleCamera.wake();
    }
}
