package com.lullvane.client.mixin;

import com.lullvane.client.gui.screen.MenuScreens;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.blaze3d.platform.FramerateLimitTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(FramerateLimitTracker.class)
abstract class FramerateLimitTrackerMixin {
    @Shadow
    private int framerateLimit;

    @Shadow
    public abstract FramerateLimitTracker.FramerateThrottleReason getThrottleReason();

    /** Minecraft draws its menus at no more than 60 frames a second, and movement looks choppy on a faster display. */
    @ModifyReturnValue(method = "getFramerateLimit", at = @At("RETURN"))
    private int lullvane$raiseMenuFramerate(int limit) {
        boolean inMenu = getThrottleReason() == FramerateLimitTracker.FramerateThrottleReason.OUT_OF_LEVEL_MENU;
        return inMenu && MenuScreens.isSmooth() ? Math.max(limit, framerateLimit) : limit;
    }
}
