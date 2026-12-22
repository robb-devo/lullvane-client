package com.lullvane.client.mixin;

import com.lullvane.client.gui.screen.MenuScreens;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Minecraft.class)
abstract class MinecraftMixin {
    @ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true)
    private Screen lullvane$replaceTitleScreen(@Nullable Screen next) {
        return MenuScreens.replaceTitleScreen((Minecraft) (Object) this, next);
    }

    /** Minecraft draws its menus at no more than 60 frames a second, and movement looks choppy on a faster display. */
    @ModifyReturnValue(method = "getFramerateLimit", at = @At("RETURN"))
    private int lullvane$raiseMenuFramerate(int limit) {
        return MenuScreens.framerateLimit((Minecraft) (Object) this, limit);
    }
}
