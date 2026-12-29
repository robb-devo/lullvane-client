package com.lullvane.client.mixin;

import com.lullvane.client.render.TrimGlow;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.render.pip.GuiEntityRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.gui.pip.GuiEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;

/** Tells {@link TrimGlow} that a player is drawn in a menu. */
@Mixin(GuiEntityRenderer.class)
abstract class GuiEntityRendererMixin {
    @WrapMethod(method = "renderToTexture(Lnet/minecraft/client/renderer/state/gui/pip/GuiEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;"
        + "Lnet/minecraft/client/renderer/SubmitNodeCollector;)V")
    private void lullvane$inMenu(GuiEntityRenderState entity, PoseStack pose, SubmitNodeCollector nodes, Operation<Void> original) {
        TrimGlow.drawInMenu(() -> original.call(entity, pose, nodes));
    }
}
