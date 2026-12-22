package com.lullvane.client.gui;

import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.lullvane.client.LullvaneClient;
import com.mojang.blaze3d.font.GlyphProvider;
import com.mojang.serialization.JsonOps;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.font.FontSet;
import net.minecraft.client.gui.font.providers.GlyphProviderDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.GsonHelper;

import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Minecraft's font for the start-up loading screen. The game loads its fonts last, and until then its own font shows
 * boxes; this one reads just the bitmap letters, which takes a few milliseconds.
 */
final class StartupFont {
    private static final List<ResourceLocation> DEFINITIONS = List.of(
        ResourceLocation.withDefaultNamespace("font/include/space.json"),
        ResourceLocation.withDefaultNamespace("font/include/default.json"));

    private static Font font;

    private StartupFont() {
    }

    /** The game's font once it is there. */
    static Font current() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.isGameLoadFinished()) {
            return minecraft.font;
        }
        if (font == null) {
            font = load(minecraft);
        }
        return font;
    }

    private static Font load(Minecraft minecraft) {
        List<GlyphProvider.Conditional> providers = new ArrayList<>();
        try {
            for (ResourceLocation definition : DEFINITIONS) {
                loadProviders(minecraft.getResourceManager(), definition, providers);
            }
        } catch (IOException | JsonParseException e) {
            LullvaneClient.LOGGER.warn("The loading screen has to do without some letters", e);
        }
        FontSet letters = new FontSet(minecraft.getTextureManager(), LullvaneClient.id("startup"));
        letters.reload(providers, Set.of());
        return new Font(name -> letters, false);
    }

    private static void loadProviders(ResourceManager resources, ResourceLocation definition,
                                      List<GlyphProvider.Conditional> providers) throws IOException {
        try (Reader reader = resources.openAsReader(definition)) {
            for (JsonElement element : GsonHelper.getAsJsonArray(GsonHelper.parse(reader), "providers")) {
                GlyphProviderDefinition.Conditional provider = GlyphProviderDefinition.Conditional.CODEC
                    .parse(JsonOps.INSTANCE, element).getOrThrow(JsonParseException::new);
                GlyphProviderDefinition.Loader loader = provider.definition().unpack().left().orElse(null);
                if (loader != null) {
                    providers.add(new GlyphProvider.Conditional(loader.load(resources), provider.filter()));
                }
            }
        }
    }
}
