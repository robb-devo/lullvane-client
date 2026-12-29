package com.lullvane.client.network;

import com.lullvane.client.config.LullvaneConfig;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.apache.commons.lang3.StringUtils;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;
import java.util.Set;

/**
 * Tells a Lullvane server which keys the player uses: once after joining and again when a binding changes. Only a server
 * that listens on {@code lullvane:keys} gets the message, and only the bindings listed here are in it.
 */
public final class KeyBindingReporter {
    private static final Set<String> REPORTED = Set.of(
        "key.attack", "key.use", "key.pickItem", "key.swapOffhand", "key.drop", "key.inventory",
        "key.sneak", "key.sprint", "key.jump", "key.forward", "key.back", "key.left", "key.right",
        "key.chat", "key.command", "key.playerlist", "key.advancements", "key.togglePerspective",
        "key.hotbar.1", "key.hotbar.2", "key.hotbar.3", "key.hotbar.4", "key.hotbar.5",
        "key.hotbar.6", "key.hotbar.7", "key.hotbar.8", "key.hotbar.9");
    private static final int TICKS_BETWEEN_CHECKS = 20;

    /** What the current server already knows. */
    @Nullable
    private static KeyBindingsPayload sent;

    private KeyBindingReporter() {
    }

    public static void register() {
        PayloadTypeRegistry.serverboundPlay().register(KeyBindingsPayload.TYPE, KeyBindingsPayload.CODEC);
        ClientPlayConnectionEvents.JOIN.register((listener, sender, minecraft) -> sent = null);
        ClientTickEvents.END_CLIENT_TICK.register(KeyBindingReporter::tick);
    }

    private static void tick(Minecraft minecraft) {
        if (!LullvaneConfig.get().keyNames || minecraft.player == null || minecraft.player.tickCount % TICKS_BETWEEN_CHECKS != 0
            || !ClientPlayNetworking.canSend(KeyBindingsPayload.TYPE)) {
            return;
        }
        KeyBindingsPayload current = new KeyBindingsPayload(Arrays.stream(minecraft.options.keyMappings)
            .filter(mapping -> REPORTED.contains(mapping.getName()))
            .map(KeyBindingReporter::describe)
            .toList());
        if (!current.equals(sent)) {
            ClientPlayNetworking.send(current);
            sent = current;
        }
    }

    private static KeyBindingsPayload.Key describe(KeyMapping mapping) {
        String label = mapping.getTranslatedKeyMessage().getString();
        return new KeyBindingsPayload.Key(mapping.getName(), mapping.saveString(),
            StringUtils.left(label, KeyBindingsPayload.MAX_LABEL_LENGTH));
    }
}
