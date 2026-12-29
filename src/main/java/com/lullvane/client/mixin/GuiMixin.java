package com.lullvane.client.mixin;

import com.lullvane.client.gui.screen.MenuScreens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Screen;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Gui.class)
abstract class GuiMixin {
    @ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true)
    @Nullable
    private Screen lullvane$replaceTitleScreen(@Nullable Screen next) {
        return MenuScreens.replaceTitleScreen(Minecraft.getInstance(), next);
    }
}
