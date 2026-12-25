package com.lullvane.client.mixin;

import com.lullvane.client.render.AimedWeapon;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** Calms the mouse down while the player looks through sights. */
@Mixin(MouseHandler.class)
abstract class MouseHandlerMixin {
    @Shadow
    @Final
    private Minecraft minecraft;

    @WrapOperation(method = "turnPlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"))
    private void lullvane$aim(LocalPlayer player, double yaw, double pitch, Operation<Void> original) {
        double speed = AimedWeapon.mouseSpeed(minecraft);
        original.call(player, yaw * speed, pitch * speed);
    }
}
