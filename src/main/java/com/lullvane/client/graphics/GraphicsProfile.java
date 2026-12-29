package com.lullvane.client.graphics;

import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import java.util.Locale;

/** A bundle of Minecraft's own video settings. Everything stays adjustable afterwards, and shaders are left alone. */
public enum GraphicsProfile {
    MAX_FPS(6, Detail.FAST, CloudStatus.OFF, false, false, 0.75),
    PERFORMANCE(8, Detail.FAST, CloudStatus.FAST, true, true, 1.0),
    BALANCED(12, Detail.FANCY, CloudStatus.FANCY, true, true, 1.0),
    CINEMATIC(16, Detail.FANCY, CloudStatus.FANCY, true, true, 1.25);

    private final int renderDistance;
    private final Detail detail;
    private final CloudStatus clouds;
    private final boolean entityShadows;
    private final boolean smoothLighting;
    private final double entityDistance;

    GraphicsProfile(int renderDistance, Detail detail, CloudStatus clouds, boolean entityShadows,
                    boolean smoothLighting, double entityDistance) {
        this.renderDistance = renderDistance;
        this.detail = detail;
        this.clouds = clouds;
        this.entityShadows = entityShadows;
        this.smoothLighting = smoothLighting;
        this.entityDistance = entityDistance;
    }

    public void apply(Minecraft minecraft) {
        Options options = minecraft.options;
        options.renderDistance().set(renderDistance);
        detail.apply(options);
        options.cloudStatus().set(clouds);
        options.entityShadows().set(entityShadows);
        options.ambientOcclusion().set(smoothLighting);
        options.entityDistanceScaling().set(entityDistance);
        options.save();
    }

    /** Whether the current settings are exactly the ones this profile sets. */
    public boolean matches(Options options) {
        return options.renderDistance().get() == renderDistance
            && Detail.of(options) == detail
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
