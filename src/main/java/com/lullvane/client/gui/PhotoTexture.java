package com.lullvane.client.gui;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.TextureUtil;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.Mth;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;
import org.lwjgl.stb.STBImage;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.util.concurrent.CompletableFuture;

/**
 * A screenshot from the mod's resources. Minecraft only reads PNG, and as PNG the pictures would be six times as large,
 * so this reads JPEG.
 */
final class PhotoTexture extends AbstractTexture {
    private static final int RGBA_CHANNELS = 4;

    private final int width;
    private final int height;

    private PhotoTexture(NativeImage image) {
        width = image.getWidth();
        height = image.getHeight();
        TextureUtil.prepareImage(getId(), Mth.log2(Math.min(width, height)), width, height);
        image.upload(0, 0, 0, 0, 0, width, height, true, true, true, true);
        GL30.glGenerateMipmap(GL11.GL_TEXTURE_2D);
    }

    int width() {
        return width;
    }

    int height() {
        return height;
    }

    /** Reads the picture in the background and finishes on the render thread. */
    static CompletableFuture<PhotoTexture> read(ResourceLocation location) {
        Minecraft minecraft = Minecraft.getInstance();
        return CompletableFuture
            .supplyAsync(() -> decode(minecraft.getResourceManager(), location), Util.ioPool())
            .thenApplyAsync(PhotoTexture::new, minecraft);
    }

    private static NativeImage decode(ResourceManager resources, ResourceLocation location) {
        ByteBuffer file = null;
        try (InputStream stream = resources.open(location); MemoryStack stack = MemoryStack.stackPush()) {
            file = TextureUtil.readResource(stream).flip();
            IntBuffer width = stack.mallocInt(1);
            IntBuffer height = stack.mallocInt(1);
            ByteBuffer pixels = STBImage.stbi_load_from_memory(file, width, height, stack.mallocInt(1), RGBA_CHANNELS);
            if (pixels == null) {
                throw new IOException(location + ": " + STBImage.stbi_failure_reason());
            }
            return new NativeImage(NativeImage.Format.RGBA, width.get(0), height.get(0), true, MemoryUtil.memAddress(pixels));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } finally {
            MemoryUtil.memFree(file);
        }
    }

    /** The picture is already uploaded, and it stays the same when resources are reloaded. */
    @Override
    public void load(ResourceManager resources) {
    }
}
