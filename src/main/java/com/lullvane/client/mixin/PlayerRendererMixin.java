package com.lullvane.client.mixin;

import com.lullvane.client.render.RiddenSaddle;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Turns a player with the saddle they sit in. */
@Mixin(PlayerRenderer.class)
abstract class PlayerRendererMixin {
    @Inject(method = "setupRotations(Lnet/minecraft/client/player/AbstractClientPlayer;Lcom/mojang/blaze3d/vertex/PoseStack;FFFF)V",
        at = @At("HEAD"))
    private void lullvane$stayInSaddle(AbstractClientPlayer player, PoseStack pose, float bob, float bodyYaw, float partialTick,
                                       float scale, CallbackInfo callback) {
        RiddenSaddle.follow(player, pose, scale, partialTick);
    }
}
