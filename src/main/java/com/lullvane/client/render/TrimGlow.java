package com.lullvane.client.render;

import com.lullvane.client.LullvaneClient;
import com.lullvane.client.integration.OptionalMods;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.pipeline.variant.EntityRenderPipelineVariant;
import net.minecraft.client.renderer.rendertype.LayeringTransform;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.UvMapping;
import net.minecraft.client.resources.metadata.animation.AnimationMetadataSection;
import net.minecraft.client.resources.model.EquipmentClientInfo.LayerType;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.PngInfo;
import net.minecraft.util.Util;
import net.minecraft.world.item.equipment.trim.ArmorTrim;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Armour that shines in the dark, with a shader pack too.
 *
 * <p>Our resource pack lights the shining pixels of an armour trim in the game's armour shader. A shader pack replaces that
 * shader, and the light is gone. What every shader pack does light are the eyes of an enderman, so the shining pixels are
 * drawn once more like those. They come from the resource pack, as a picture named like the trim's with "_glow" behind it.
 *
 * <p>There is one of these for every renderer of armour, and a resource reload makes new ones.
 */
public final class TrimGlow {
    private static final String FOLDER = "textures/trims/models/armor/";
    private static final String LEGGINGS = "_leggings";
    /** The materials the pack has a glow for, and it has one for only one of them. */
    private static final List<String> SUFFIXES = List.of("_aether_glow.png", "_iron_glow.png");
    private static final int MILLIS_PER_TICK = 50;

    /** Menus show the player with the game's own shaders, even while a shader pack draws the world behind them. */
    private static boolean inMenu;

    /** The glow of every trim seen so far, empty for none. */
    private final Map<Identifier, Optional<Glow>> glows = new HashMap<>();

    /** Frames lie below each other. */
    private record Glow(RenderType type, int frames, int millis) implements UvMapping {
        @Override
        public float getU(float u) {
            return u;
        }

        @Override
        public float getV(float v) {
            return (Util.getMillis() / millis % frames + v) / frames;
        }
    }

    /** Draws a player in a menu. */
    public static void drawInMenu(Runnable draw) {
        inMenu = true;
        try {
            draw.run();
        } finally {
            inMenu = false;
        }
    }

    /** Draws the glow over a piece of armour whose trim has just been drawn. */
    public <S> void submit(ArmorTrim trim, LayerType layer, Model<? super S> armour, S state, PoseStack pose, SubmitNodeCollector nodes, int order) {
        if (!OptionalMods.IRIS || inMenu || !OptionalMods.isShaderPackDrawingWorld()) {
            return;
        }
        Identifier name = trim.pattern().value().assetId();
        String part = layer == LayerType.HUMANOID_LEGGINGS ? LEGGINGS : "";
        glows.computeIfAbsent(name.withSuffix(part), TrimGlow::load).ifPresent(glow -> nodes.order(order)
            .submitModel(armour, state, pose, glow.type, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, -1, glow, 0));
    }

    private static Optional<Glow> load(Identifier name) {
        for (String suffix : SUFFIXES) {
            Identifier picture = name.withPath(path -> FOLDER + path + suffix);
            Optional<Resource> resource = Minecraft.getInstance().getResourceManager().getResource(picture);
            if (resource.isPresent()) {
                return Optional.ofNullable(load(picture, resource.get()));
            }
        }
        return Optional.empty();
    }

    @Nullable
    private static Glow load(Identifier picture, Resource resource) {
        try (InputStream in = resource.open()) {
            PngInfo size = PngInfo.fromStream(in);
            int frames = 1;
            int ticks = 1;
            Optional<AnimationMetadataSection> animation = resource.metadata().getSection(AnimationMetadataSection.TYPE);
            if (animation.isPresent()) {
                frames = Math.max(1, size.height() / animation.get().calculateFrameSize(size.width(), size.height()).height());
                ticks = Math.max(1, animation.get().defaultFrameTime());
            }
            return new Glow(renderType(picture), frames, ticks * MILLIS_PER_TICK);
        } catch (IOException e) {
            LullvaneClient.LOGGER.warn("Could not read {}", picture, e);
            return null;
        }
    }

    /** An enderman's eyes, lifted off the body as far as the armour is. */
    private static RenderType renderType(Identifier picture) {
        return RenderType.create("lullvane_trim_glow", RenderSetup
            .builder(stage -> RenderPipelines.entity(new RenderPipelines.EntityParameters(EntityRenderPipelineVariant.EYES, stage)))
            .withTexture("Sampler0", picture)
            .setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING)
            .sortOnUpload()
            .createRenderSetup());
    }
}
