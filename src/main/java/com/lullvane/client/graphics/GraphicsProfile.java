package com.lullvane.client.graphics;

import net.minecraft.client.CloudStatus;
import net.minecraft.client.GraphicsStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import java.util.Locale;

/** A bundle of Minecraft's own video settings. Everything stays adjustable afterwards, and shaders are left alone. */
public enum GraphicsProfile {
    MAX_FPS(6, GraphicsStatus.FAST, CloudStatus.OFF, false, false, 0.75),
    PERFORMANCE(8, GraphicsStatus.FAST, CloudStatus.FAST, true, true, 1.0),
    BALANCED(12, GraphicsStatus.FANCY, CloudStatus.FANCY, true, true, 1.0),
    CINEMATIC(16, GraphicsStatus.FANCY, CloudStatus.FANCY, true, true, 1.25);

    private final int renderDistance;
    private final GraphicsStatus graphics;
    private final CloudStatus clouds;
    private final boolean entityShadows;
    private final boolean smoothLighting;
    private final double entityDistance;

    GraphicsProfile(int renderDistance, GraphicsStatus graphics, CloudStatus clouds, boolean entityShadows,
                    boolean smoothLighting, double entityDistance) {
        this.renderDistance = renderDistance;
        this.graphics = graphics;
        this.clouds = clouds;
        this.entityShadows = entityShadows;
        this.smoothLighting = smoothLighting;
        this.entityDistance = entityDistance;
    }

    public void apply(Minecraft minecraft) {
        Options options = minecraft.options;
        options.renderDistance().set(renderDistance);
        options.graphicsMode().set(graphics);
        options.cloudStatus().set(clouds);
        options.entityShadows().set(entityShadows);
        options.ambientOcclusion().set(smoothLighting);
        options.entityDistanceScaling().set(entityDistance);
        options.save();
        // Changing the graphics mode alone leaves chunks that are already built as they were.
        minecraft.levelRenderer.allChanged();
    }

    /** Whether the current settings are exactly the ones this profile sets. */
    public boolean matches(Options options) {
        return options.renderDistance().get() == renderDistance
            && options.graphicsMode().get() == graphics
            && options.cloudStatus().get() == clouds
            && options.entityShadows().get() == entityShadows
            && options.ambientOcclusion().get() == smoothLighting
            && options.entityDistanceScaling().get() == entityDistance;
    }

    public Component displayName() {
        return Component.translatable(key());
    }

    public Component description() {
        return Component.translatable(key() + ".description");
    }

    /** The settings in words: "Render distance 12 chunks · Detailed clouds · Entity shadows". */
    public Component details() {
        return Component.empty()
            .append(Component.translatable("lullvane.profile.render_distance", renderDistance))
            .append(" · ")
            .append(Component.translatable("lullvane.profile.clouds." + clouds.name().toLowerCase(Locale.ROOT)))
            .append(" · ")
            .append(Component.translatable("lullvane.profile.shadows." + (entityShadows ? "on" : "off")));
    }

    /** Everything a narrator should say about the profile. */
    public Component narration() {
        return CommonComponents.joinForNarration(displayName(), description(), details());
    }

    private String key() {
        return "lullvane.profile." + name().toLowerCase(Locale.ROOT);
    }
}
