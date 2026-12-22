package com.lullvane.client.render;

import com.lullvane.client.integration.OptionalMods;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Armour that shines in the dark, with a shader pack too.
 *
 * <p>Our resource pack lights the shining pixels of an armour trim in the game's armour shader. A shader pack replaces that
 * shader, and the light is gone. What every shader pack does light are the eyes of an enderman, so the shining pixels are
 * drawn once more like those. They come from the resource pack, as a sprite named like the trim's with "_glow" behind it.
 */
public final class TrimGlow {
    private static final String SUFFIX = "_glow";
    private static final String GAME_SHADER = "rendertype_armor_cutout_no_cull";

    /** An enderman's eyes, lifted off the body as far as the armour is. */
    private static final RenderType RENDER_TYPE = RenderType.create("lullvane_trim_glow", DefaultVertexFormat.NEW_ENTITY,
        VertexFormat.Mode.QUADS, RenderType.TRANSIENT_BUFFER_SIZE, false, true, RenderType.CompositeState.builder()
            .setShaderState(RenderStateShard.RENDERTYPE_EYES_SHADER)
            .setTextureState(new RenderStateShard.TextureStateShard(Sheets.ARMOR_TRIMS_SHEET, false, false))
            .setTransparencyState(RenderStateShard.ADDITIVE_TRANSPARENCY)
            .setCullState(RenderStateShard.NO_CULL)
            .setWriteMaskState(RenderStateShard.COLOR_WRITE)
            .setLayeringState(RenderStateShard.VIEW_OFFSET_Z_LAYERING)
            .createCompositeState(false));

    /** The glow of every trim seen so far, null for none. A resource reload makes new sprites, the old ones drop out by themselves. */
    private static final Map<TextureAtlasSprite, TextureAtlasSprite> GLOWS = new WeakHashMap<>();

    private TrimGlow() {
    }

    /** Draws the glow over a piece of armour whose trim has just been drawn. */
    public static void render(TextureAtlas atlas, TextureAtlasSprite trim, Model armour, PoseStack pose, MultiBufferSource buffers) {
        if (!OptionalMods.IRIS || !isDrawnByShaderPack()) {
            return;
        }
        TextureAtlasSprite glow = glowOf(atlas, trim);
        if (glow != null) {
            armour.renderToBuffer(pose, glow.wrap(buffers.getBuffer(RENDER_TYPE)), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        }
    }

    /** Menus show the player with the game's own shaders, even while a shader pack draws the world behind them. */
    private static boolean isDrawnByShaderPack() {
        ShaderInstance shader = GameRenderer.getRendertypeArmorCutoutNoCullShader();
        return shader != null && !shader.getName().equals(GAME_SHADER) && !OptionalMods.isRenderingShadows();
    }

    @Nullable
    private static TextureAtlasSprite glowOf(TextureAtlas atlas, TextureAtlasSprite trim) {
        if (!GLOWS.containsKey(trim)) {
            TextureAtlasSprite glow = atlas.getSprite(trim.contents().name().withSuffix(SUFFIX));
            boolean missing = glow.contents().name().equals(MissingTextureAtlasSprite.getLocation());
            GLOWS.put(trim, missing ? null : glow);
        }
        return GLOWS.get(trim);
    }
}
