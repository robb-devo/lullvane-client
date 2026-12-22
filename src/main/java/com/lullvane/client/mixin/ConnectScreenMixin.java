package com.lullvane.client.mixin;

import com.lullvane.client.server.LullvaneServer;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tells {@link LullvaneServer} where the player is going, however they started the connection. */
@Mixin(ConnectScreen.class)
abstract class ConnectScreenMixin {
    @Inject(method = "startConnecting", at = @At("HEAD"))
    private static void lullvane$rememberDestination(CallbackInfo callback, @Local(argsOnly = true) ServerAddress address) {
        LullvaneServer.onConnecting(address);
    }
}
