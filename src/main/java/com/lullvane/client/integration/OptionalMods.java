package com.lullvane.client.integration;

import com.terraformersmc.modmenu.api.ModMenuApi;
import net.fabricmc.loader.api.FabricLoader;
import net.irisshaders.iris.api.v0.IrisApi;
import net.minecraft.client.gui.screens.Screen;

/** Mods that Lullvane links to when they are there. Ask whether a mod is installed before calling its method. */
public final class OptionalMods {
    public static final boolean MOD_MENU = FabricLoader.getInstance().isModLoaded("modmenu");
    public static final boolean IRIS = FabricLoader.getInstance().isModLoaded("iris");

    private OptionalMods() {
    }

    /** The list of installed mods. */
    public static Screen modMenuScreen(Screen parent) {
        return ModMenuApi.createModsScreen(parent);
    }

    /** Iris's own shader menu, the only place where shaders are set up. */
    public static Screen irisScreen(Screen parent) {
        return (Screen) IrisApi.getInstance().openMainIrisScreenObj(parent);
    }

    /** Whether a shader pack draws the world, and not as the sun sees it, which is only for its shadows. */
    public static boolean isShaderPackDrawingWorld() {
        return IrisApi.getInstance().isShaderPackInUse() && !IrisApi.getInstance().isRenderingShadowPass();
    }
}
