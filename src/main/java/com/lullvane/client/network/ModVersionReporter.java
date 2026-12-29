package com.lullvane.client.network;

import com.lullvane.client.LullvaneClient;
import com.lullvane.client.config.LullvaneConfig;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.Minecraft;
import org.apache.commons.lang3.StringUtils;

/** Tells a Lullvane server once after joining which version of the mod it talks to, so that it can say when there is a newer one. */
public final class ModVersionReporter {
    private static boolean sent;

    private ModVersionReporter() {
    }

    public static void register() {
        PayloadTypeRegistry.serverboundPlay().register(ModVersionPayload.TYPE, ModVersionPayload.CODEC);
        ClientPlayConnectionEvents.JOIN.register((listener, sender, minecraft) -> sent = false);
        ClientTickEvents.END_CLIENT_TICK.register(ModVersionReporter::tick);
    }

    private static void tick(Minecraft minecraft) {
        if (sent || minecraft.player == null || !LullvaneConfig.get().modVersion || !ClientPlayNetworking.canSend(ModVersionPayload.TYPE)) {
            return;
        }
        ClientPlayNetworking.send(new ModVersionPayload(StringUtils.left(LullvaneClient.version(), ModVersionPayload.MAX_LENGTH)));
        sent = true;
    }
}
