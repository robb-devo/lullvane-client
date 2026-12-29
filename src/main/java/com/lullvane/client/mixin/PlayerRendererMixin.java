package com.lullvane.client.mixin;

import com.lullvane.client.render.RiddenSaddle;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Turns a player with the saddle they sit in. */
@Mixin(AvatarRenderer.class)
abstract class PlayerRendererMixin {
    @Unique
    private static final RenderStateDataKey<RiddenSaddle.Seat> lullvane$SEAT = RenderStateDataKey.create(() -> "lullvane:seat");

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",
        at = @At("TAIL"))
    private void lullvane$findSaddle(Avatar player, AvatarRenderState state, float partialTick, CallbackInfo callback) {
        state.setData(lullvane$SEAT, RiddenSaddle.seat(player, partialTick));
    }

    @Inject(method = "setupRotations(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;FF)V",
        at = @At("HEAD"))
    private void lullvane$stayInSaddle(AvatarRenderState state, PoseStack pose, float bodyYaw, float scale, CallbackInfo callback) {
        RiddenSaddle.Seat seat = state.getData(lullvane$SEAT);
        if (seat != null) {
            seat.apply(pose, scale);
        }
    }
}
