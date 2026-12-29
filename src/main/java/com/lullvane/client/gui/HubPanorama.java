package com.lullvane.client.gui;

import com.lullvane.client.LullvaneClient;
import com.lullvane.client.config.LullvaneConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import org.joml.Matrix3x2f;
import org.joml.Matrix4f;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;
import java.util.concurrent.CompletableFuture;
import java.util.stream.IntStream;

/** The Lullvane hub in place of Minecraft's panorama, turning a little more slowly and looking up at the sky. */
public final class HubPanorama {
    private static final Identifier FACES = LullvaneClient.id("textures/gui/title/background/hub");
    private static final float PITCH = -9;
    private static final float DEGREES_PER_SECOND = 1.5F;
    private static final long FADE_IN_MILLIS = 700;
    /** No sudden turn after the game has hung for a moment. */
    private static final long MAX_FRAME_MILLIS = 100;

    private static final PhotoTexture[] PICTURES = new PhotoTexture[CubeFace.COUNT];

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
    public static void render(GuiGraphicsExtractor graphics, int width, int height, float opacity, float partialTick) {
        if (loading == null) {
            loading = load();
        }
        float loaded = loadedAt == 0 ? 0 : Math.min(1, (Util.getMillis() - loadedAt) / (float) FADE_IN_MILLIS);
        if (loaded < 1) {
            graphics.fillGradient(0, 0, width, height, Palette.fade(Palette.INK_LIGHT, opacity), Palette.fade(Palette.INK, opacity));
        }
        turn(partialTick);
        if (loaded > 0) {
            GuiRenderState screen = Minecraft.getInstance().gameRenderer.gameRenderState().guiRenderState;
            Matrix3x2f pose = new Matrix3x2f(graphics.pose());
            Matrix4f view = CubeFace.view(PITCH, -yaw, width, height);
            for (int face = 0; face < CubeFace.COUNT; face++) {
                screen.addGuiElement(new CubeFace(face, PICTURES[face].setup(), pose, view, width, height,
                    Palette.fade(Palette.WHITE, opacity * loaded)));
            }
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
        CompletableFuture<?>[] faces = IntStream.range(0, CubeFace.COUNT)
            .mapToObj(face -> PhotoTexture.read(FACES.withSuffix("_" + face + ".jpg"))
                .thenAccept(picture -> PICTURES[face] = picture))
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
            Arrays.stream(PICTURES).forEach(PhotoTexture::close);
            loading = null;
            loadedAt = 0;
        }
    }
}
