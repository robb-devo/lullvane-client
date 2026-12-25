package com.lullvane.client.mixin;

import com.lullvane.client.config.LullvaneConfig;
import com.lullvane.client.render.CameraShake;
import com.lullvane.client.render.RiddenSaddle;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Takes the view from the saddle along when the mount rolls over, and lets the camera tremble. */
@Mixin(Camera.class)
abstract class CameraMixin {
    @Shadow
    private Entity entity;
    @Shadow
    private boolean detached;
    @Shadow
    private float partialTickTime;

    @ModifyArg(method = "setRotation", index = 2,
        at = @At(value = "INVOKE", target = "Lorg/joml/Quaternionf;rotationYXZ(FFF)Lorg/joml/Quaternionf;", remap = false))
    private float lullvane$rollView(float roll) {
        float shaken = roll + CameraShake.roll();
        if (detached || entity == null || !LullvaneConfig.get().mountRollView) {
            return shaken;
        }
        return shaken + RiddenSaddle.viewRoll(entity, partialTickTime);
    }

    @Shadow
    protected abstract void move(float forwards, float up, float left);

    @Inject(method = "setup", at = @At("TAIL"))
    private void lullvane$shake(CallbackInfo callback) {
        float lift = CameraShake.lift();
        if (lift != 0.0F) {
            move(0.0F, lift, 0.0F);
        }
    }
}
