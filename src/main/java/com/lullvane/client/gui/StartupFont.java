package com.lullvane.client.gui;

import com.lullvane.client.LullvaneClient;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.mojang.blaze3d.font.GlyphProvider;
import com.mojang.serialization.JsonOps;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GlyphSource;
import net.minecraft.client.gui.font.FontSet;
import net.minecraft.client.gui.font.GlyphStitcher;
import net.minecraft.client.gui.font.glyphs.EffectGlyph;
import net.minecraft.client.gui.font.providers.GlyphProviderDefinition;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.resources.Identifier;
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
    private static final List<Identifier> DEFINITIONS = List.of(
        Identifier.withDefaultNamespace("font/include/space.json"),
        Identifier.withDefaultNamespace("font/include/default.json"));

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
            for (Identifier definition : DEFINITIONS) {
                loadProviders(minecraft.getResourceManager(), definition, providers);
            }
        } catch (IOException | JsonParseException e) {
            LullvaneClient.LOGGER.warn("The loading screen has to do without some letters", e);
        }
        FontSet letters = new FontSet(new GlyphStitcher(minecraft.getTextureManager(), LullvaneClient.id("startup")));
        letters.reload(providers, Set.of());
        return new Font(new Font.Provider() {
            @Override
            public GlyphSource glyphs(FontDescription description) {
                return letters.source(false);
            }

            @Override
            public EffectGlyph effect() {
                return letters.whiteGlyph();
            }
        });
    }

    private static void loadProviders(ResourceManager resources, Identifier definition,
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
