package com.lullvane.client.mixin;

import com.lullvane.client.render.TrimGlow;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import net.minecraft.client.resources.model.EquipmentClientInfo.LayerType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.trim.ArmorTrim;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Lets armour shine by itself while a shader pack is on. */
@Mixin(EquipmentLayerRenderer.class)
abstract class EquipmentLayerRendererMixin {
    @Unique
    private final TrimGlow lullvane$glow = new TrimGlow();

    /** The last return is the one after everything has been drawn, and it returns the order of whatever comes next. */
    @Inject(method = "renderLayers(Lnet/minecraft/client/resources/model/EquipmentClientInfo$LayerType;Lnet/minecraft/resources/ResourceKey;"
        + "Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lnet/minecraft/world/item/ItemStack;Lcom/mojang/blaze3d/vertex/PoseStack;"
        + "Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/resources/Identifier;II)I", at = @At("TAIL"))
    private <S> void lullvane$renderGlow(LayerType layer, ResourceKey<EquipmentAsset> asset, Model<? super S> armour, S state, ItemStack item,
                                         PoseStack pose, SubmitNodeCollector nodes, int light, Identifier playerTexture, int outline,
                                         int order, CallbackInfoReturnable<Integer> callback) {
        ArmorTrim trim = item.get(DataComponents.TRIM);
        if (trim != null && layer != LayerType.HUMANOID_BABY) {
            lullvane$glow.submit(trim, layer, armour, state, pose, nodes, callback.getReturnValueI());
        }
    }
}
