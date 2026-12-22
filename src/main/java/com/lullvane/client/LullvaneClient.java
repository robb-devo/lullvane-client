package com.lullvane.client;

import com.lullvane.client.gui.loading.JoinScreens;
import com.lullvane.client.network.Hotspots;
import com.lullvane.client.network.KeyBindingReporter;
import com.lullvane.client.network.SprintReporter;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class LullvaneClient implements ClientModInitializer {
    public static final String MOD_ID = "lullvane";
    public static final Logger LOGGER = LoggerFactory.getLogger("Lullvane");

    @Override
    public void onInitializeClient() {
        JoinScreens.register();
        Hotspots.register();
        KeyBindingReporter.register();
        SprintReporter.register();
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    public static String version() {
        ModContainer mod = FabricLoader.getInstance().getModContainer(MOD_ID).orElseThrow();
        return mod.getMetadata().getVersion().getFriendlyString();
    }
}
