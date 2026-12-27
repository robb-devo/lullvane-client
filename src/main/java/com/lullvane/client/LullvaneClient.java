package com.lullvane.client;

import com.lullvane.client.gui.loading.JoinScreens;
import com.lullvane.client.menu.MenuAreas;
import com.lullvane.client.network.KeyBindingReporter;
import com.lullvane.client.network.ModVersionReporter;
import com.lullvane.client.network.SprintReporter;
import com.lullvane.client.render.CameraShake;
import com.lullvane.client.render.IdleCamera;
import com.lullvane.client.server.PackPreloader;
import com.lullvane.client.snow.DeepSnow;
import com.lullvane.client.sound.CaveEcho;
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
        MenuAreas.register();
        KeyBindingReporter.register();
        SprintReporter.register();
        ModVersionReporter.register();
        CameraShake.register();
        IdleCamera.register();
        CaveEcho.register();
        DeepSnow.register();
        PackPreloader.register();
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    public static String version() {
        ModContainer mod = FabricLoader.getInstance().getModContainer(MOD_ID).orElseThrow();
        return mod.getMetadata().getVersion().getFriendlyString();
    }
}
