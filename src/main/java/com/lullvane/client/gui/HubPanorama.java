package com.lullvane.client.gui;

import com.lullvane.client.LullvaneClient;
import com.lullvane.client.config.LullvaneConfig;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.CubeMap;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.concurrent.CompletableFuture;
import java.util.stream.IntStream;

/** The Lullvane hub in place of Minecraft's panorama, turning a little more slowly and looking up at the sky. */
public final class HubPanorama {
    private static final ResourceLocation FACES = LullvaneClient.id("textures/gui/title/background/hub");
    private static final int FACE_COUNT = 6;
    private static final float PITCH = -9;
    private static final float DEGREES_PER_SECOND = 1.5F;
    private static final long FADE_IN_MILLIS = 700;
    /** No sudden turn after the game has hung for a moment. */
    private static final long MAX_FRAME_MILLIS = 100;

    private static final CubeMap CUBE_MAP = new CubeMap(FACES);

    @Nullable
    private static CompletableFuture<Void> loading;
    private static long loadedAt;
    private static long lastFrame;
    private static float yaw;

    private HubPanorama() {
    }

    /** False when it is switched off or could not be read; Minecraft's own panorama then takes its place. */
    public static boolean isEnabled() {
        return LullvaneConfig.get().hubPanorama && (loading == null || !loading.isCompletedExceptionally());
    }

    /**
     * Fills the window, which is {@code width} by {@code height} in the current units. Until the pictures are read there
     * is a plain night sky.
     *
     * @param partialTick zero keeps the view still, which is how Minecraft asks for it before the player had a chance to
     *                    slow the panorama down
     */
    public static void render(GuiGraphics graphics, int width, int height, float opacity, float partialTick) {
        if (loading == null) {
            loading = load();
        }
        float loaded = loadedAt == 0 ? 0 : Math.min(1, (Util.getMillis() - loadedAt) / (float) FADE_IN_MILLIS);
        if (loaded < 1) {
            graphics.fillGradient(0, 0, width, height, Palette.fade(Palette.INK_LIGHT, opacity), Palette.fade(Palette.INK, opacity));
        }
        turn(partialTick);
        if (loaded > 0) {
            // There may be a screen underneath, and the panorama is infinitely far away.
            RenderSystem.disableDepthTest();
            CUBE_MAP.render(Minecraft.getInstance(), PITCH, -yaw, opacity * loaded);
        }
    }

    /** Goes by the clock, because the panorama can be drawn twice in a frame: by a screen and by the overlay on top. */
    private static void turn(float partialTick) {
        long now = Util.getMillis();
        if (partialTick > 0) {
            double speed = Minecraft.getInstance().options.panoramaSpeed().get();
            yaw += (float) (Math.min(now - lastFrame, MAX_FRAME_MILLIS) / 1000F * DEGREES_PER_SECOND * speed);
            yaw %= 360;
        }
        lastFrame = now;
    }

    private static CompletableFuture<Void> load() {
        TextureManager textures = Minecraft.getInstance().getTextureManager();
        CompletableFuture<?>[] faces = IntStream.range(0, FACE_COUNT)
            .mapToObj(face -> PhotoTexture.read(FACES.withSuffix("_" + face + ".jpg"))
                .thenAccept(texture -> textures.register(faceTexture(face), texture)))
            .toArray(CompletableFuture[]::new);
        return CompletableFuture.allOf(faces).whenComplete((nothing, error) -> {
            if (error == null) {
                loadedAt = Util.getMillis();
            } else {
                LullvaneClient.LOGGER.error("Could not read the hub panorama", error);
            }
        });
    }

    /** Gives the memory back after the panorama has been switched off. */
    public static void release() {
        if (loadedAt != 0) {
            TextureManager textures = Minecraft.getInstance().getTextureManager();
            IntStream.range(0, FACE_COUNT).forEach(face -> textures.release(faceTexture(face)));
            loading = null;
            loadedAt = 0;
        }
    }

    /** The name {@link CubeMap} gives a side of the cube. */
    private static ResourceLocation faceTexture(int face) {
        return FACES.withSuffix("_" + face + ".png");
    }
}
