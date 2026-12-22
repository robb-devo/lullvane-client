package com.lullvane.client.gametest.mixin;

import com.lullvane.client.gametest.FakeServer;
import net.minecraft.client.multiplayer.resolver.ResolvedServerAddress;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.multiplayer.resolver.ServerNameResolver;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

/** Every address leads to the {@link FakeServer}, so the tour never bothers a real one. */
@Mixin(ServerNameResolver.class)
abstract class ServerNameResolverMixin {
    @Inject(method = "resolveAddress", at = @At("HEAD"), cancellable = true)
    private void lullvane$resolveToFakeServer(ServerAddress address, CallbackInfoReturnable<Optional<ResolvedServerAddress>> callback) {
        callback.setReturnValue(Optional.of(ResolvedServerAddress.from(FakeServer.address())));
    }
}
