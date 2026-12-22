package com.lullvane.client.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.lullvane.client.render.TrimGlow;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Lets armour shine by itself while a shader pack is on. */
@Mixin(HumanoidArmorLayer.class)
abstract class HumanoidArmorLayerMixin {
    @Shadow
    @Final
    private TextureAtlas armorTrimAtlas;

    @Inject(method = "renderTrim", at = @At("TAIL"))
    private void lullvane$renderGlow(CallbackInfo callback, @Local(argsOnly = true) PoseStack pose,
                                     @Local(argsOnly = true) MultiBufferSource buffers,
                                     @Local(argsOnly = true) HumanoidModel<?> armour, @Local TextureAtlasSprite trim) {
        TrimGlow.render(armorTrimAtlas, trim, armour, pose, buffers);
    }
}
