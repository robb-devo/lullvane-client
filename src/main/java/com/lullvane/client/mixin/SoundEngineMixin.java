package com.lullvane.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.lullvane.client.sound.CaveEcho;
import com.mojang.blaze3d.audio.Channel;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.ChannelAccess;
import net.minecraft.client.sounds.SoundEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.function.Consumer;

/** Where Minecraft sets up volume, pitch and place of a sound, the echo is one more setting. */
@Mixin(SoundEngine.class)
abstract class SoundEngineMixin {
    @WrapOperation(method = "play", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/sounds/ChannelAccess$ChannelHandle;execute(Ljava/util/function/Consumer;)V"))
    private void lullvane$echo(ChannelAccess.ChannelHandle handle, Consumer<Channel> setup, Operation<Void> original,
                               @Local(argsOnly = true) SoundInstance sound) {
        original.call(handle, setup.andThen(channel -> CaveEcho.starting(sound, channel.source)));
    }
}
