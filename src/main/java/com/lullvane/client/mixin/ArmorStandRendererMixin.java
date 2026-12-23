package com.lullvane.client.mixin;

import com.lullvane.client.render.WornParts;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.ArmorStandRenderer;
import net.minecraft.world.entity.decoration.ArmorStand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Draws armour parts exactly on the body of the player who wears them. */
@Mixin(ArmorStandRenderer.class)
abstract class ArmorStandRendererMixin {
    @ModifyVariable(method = "setupRotations(Lnet/minecraft/world/entity/decoration/ArmorStand;Lcom/mojang/blaze3d/vertex/PoseStack;FFFF)V",
        at = @At("HEAD"), ordinal = 1, argsOnly = true)
    private float lullvane$stayOnBody(float bodyYaw, ArmorStand stand, PoseStack pose, float bob, float sameYaw, float partialTick,
                                      float scale) {
        AbstractClientPlayer wearer = WornParts.wearer(stand);
        if (wearer == null) {
            return bodyYaw;
        }
        WornParts.follow(stand, wearer, pose, scale, partialTick);
        return WornParts.bodyYaw(wearer, partialTick);
    }
}
