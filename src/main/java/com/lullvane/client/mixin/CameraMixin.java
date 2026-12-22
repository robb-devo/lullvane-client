package com.lullvane.client.mixin;

import com.lullvane.client.config.LullvaneConfig;
import com.lullvane.client.render.RiddenSaddle;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Takes the view from the saddle along when the mount rolls over. */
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
        if (detached || entity == null || !LullvaneConfig.get().mountRollView) {
            return roll;
        }
        return roll + RiddenSaddle.viewRoll(entity, partialTickTime);
    }
}
