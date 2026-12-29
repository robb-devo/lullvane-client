package com.lullvane.client.mixin;

import com.lullvane.client.config.LullvaneConfig;
import com.lullvane.client.render.CameraShake;
import com.lullvane.client.render.IdleCamera;
import com.lullvane.client.render.RiddenSaddle;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Takes the view from the saddle along when the mount rolls over, lets the camera tremble, and lends it to {@link IdleCamera}. */
@Mixin(Camera.class)
abstract class CameraMixin {
    @Shadow
    private Entity entity;
    @Shadow
    private boolean detached;
    @Shadow
    private Vec3 position;
    @Shadow
    private float xRot;
    @Shadow
    private float yRot;

    /** Of this frame. Minecraft sets its own only after the first turn of the camera. */
    @Unique
    private boolean lullvane$detached;
    @Unique
    private float lullvane$partialTick;

    @Shadow
    protected abstract void move(float forwards, float up, float left);

    @Shadow
    protected abstract void setRotation(float yaw, float pitch);

    @Shadow
    protected abstract void setPosition(Vec3 position);

    @Inject(method = "alignWithEntity", at = @At("HEAD"))
    private void lullvane$begin(float partialTick, CallbackInfo callback) {
        lullvane$partialTick = partialTick;
        lullvane$detached = !Minecraft.getInstance().options.getCameraType().isFirstPerson();
    }

    @ModifyArg(method = "setRotation", index = 2,
        at = @At(value = "INVOKE", target = "Lorg/joml/Quaternionf;rotationYXZ(FFF)Lorg/joml/Quaternionf;"))
    private float lullvane$rollView(float roll) {
        float shaken = roll + CameraShake.roll();
        if (lullvane$detached || entity == null || !LullvaneConfig.get().mountRollView) {
            return shaken;
        }
        return shaken + RiddenSaddle.viewRoll(entity, lullvane$partialTick);
    }

    @Inject(method = "alignWithEntity", at = @At("TAIL"))
    private void lullvane$move(float partialTick, CallbackInfo callback) {
        IdleCamera.View view = IdleCamera.view(entity, position, yRot, xRot, detached, partialTick);
        if (view != null) {
            detached = view.detached();
            lullvane$detached = detached;
            setRotation(view.yaw(), view.pitch());
            setPosition(view.position());
        }
        float lift = CameraShake.lift();
        if (lift != 0.0F) {
            move(0.0F, lift, 0.0F);
        }
    }
}
