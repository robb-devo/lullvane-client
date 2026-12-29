package com.lullvane.client.mixin;

import com.lullvane.client.render.WornParts;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.renderer.entity.ArmorStandRenderer;
import net.minecraft.client.renderer.entity.state.ArmorStandRenderState;
import net.minecraft.world.entity.decoration.ArmorStand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws armour parts exactly on the body of the player who wears them. */
@Mixin(ArmorStandRenderer.class)
abstract class ArmorStandRendererMixin {
    @Unique
    private static final RenderStateDataKey<WornParts.Hold> lullvane$HOLD = RenderStateDataKey.create(() -> "lullvane:hold");

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/decoration/ArmorStand;"
        + "Lnet/minecraft/client/renderer/entity/state/ArmorStandRenderState;F)V", at = @At("TAIL"))
    private void lullvane$findWearer(ArmorStand stand, ArmorStandRenderState state, float partialTick, CallbackInfo callback) {
        state.setData(lullvane$HOLD, WornParts.hold(stand, partialTick));
    }

    @ModifyVariable(method = "setupRotations(Lnet/minecraft/client/renderer/entity/state/ArmorStandRenderState;"
        + "Lcom/mojang/blaze3d/vertex/PoseStack;FF)V", at = @At("HEAD"), ordinal = 0, argsOnly = true)
    private float lullvane$stayOnBody(float bodyYaw, ArmorStandRenderState state, PoseStack pose, float sameYaw, float scale) {
        WornParts.Hold hold = state.getData(lullvane$HOLD);
        if (hold == null) {
            return bodyYaw;
        }
        hold.apply(pose, scale);
        return hold.bodyYaw();
    }
}
