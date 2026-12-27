package com.lullvane.client.mixin;

import com.lullvane.client.sound.CaveEcho;
import com.mojang.blaze3d.audio.Library;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Says when there is a sound device. */
@Mixin(Library.class)
abstract class SoundLibraryMixin {
    @Inject(method = "init", at = @At("TAIL"))
    private void lullvane$opened(CallbackInfo callback) {
        CaveEcho.deviceOpened();
    }

    @Inject(method = "cleanup", at = @At("HEAD"))
    private void lullvane$closing(CallbackInfo callback) {
        CaveEcho.deviceClosing();
    }
}
