package com.lullvane.client.gui;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.TextureUtil;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.textures.AddressMode;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.MipmapGenerator;
import net.minecraft.client.renderer.texture.MipmapStrategy;
import net.minecraft.client.renderer.texture.TextureHandle;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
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
 * so this reads JPEG. It stays the same when resources are reloaded.
 */
final class PhotoTexture implements TextureHandle, AutoCloseable {
    private static final int RGBA_CHANNELS = 4;

    private final int width;
    private final int height;
    private final GpuTexture texture;
    private final GpuTextureView view;

    /** @param sizes the picture and its smaller versions, each half as large as the one before; closed afterwards */
    private PhotoTexture(Identifier location, NativeImage[] sizes) {
        width = sizes[0].getWidth();
        height = sizes[0].getHeight();
        GpuDevice device = RenderSystem.getDevice();
        texture = device.createTexture(location::toString, GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING,
            GpuFormat.RGBA8_UNORM, width, height, 1, sizes.length);
        view = device.createTextureView(texture);
        for (int level = 0; level < sizes.length; level++) {
            sizes[level].writeToGpuTexture(device.createCommandEncoder(), texture, level, 0, 0, 0);
            sizes[level].close();
        }
    }

    int width() {
        return width;
    }

    int height() {
        return height;
    }

    @Override
    public GpuTextureView textureView() {
        return view;
    }

    @Override
    public GpuSampler sampler() {
        return RenderSystem.getSamplerCache()
            .getSampler(AddressMode.CLAMP_TO_EDGE, AddressMode.CLAMP_TO_EDGE, FilterMode.LINEAR, FilterMode.LINEAR, true);
    }

    TextureSetup setup() {
        return TextureSetup.singleTexture(view, sampler());
    }

    /** For Minecraft's own list of textures, which leaves closing it to us. */
    ExternalTextureProvider provider() {
        return new ExternalTextureProvider(this, (location, folder) -> { });
    }

    @Override
    public void close() {
        view.close();
        texture.close();
    }

    /** Reads the picture in the background and finishes on the render thread. */
    static CompletableFuture<PhotoTexture> read(Identifier location) {
        Minecraft minecraft = Minecraft.getInstance();
        return CompletableFuture
            .supplyAsync(() -> decode(minecraft.getResourceManager(), location), Util.ioPool())
            .thenApplyAsync(sizes -> new PhotoTexture(location, sizes), minecraft);
    }

    private static NativeImage[] decode(ResourceManager resources, Identifier location) {
        ByteBuffer file = null;
        try (InputStream stream = resources.open(location); MemoryStack stack = MemoryStack.stackPush()) {
            file = TextureUtil.readResource(stream).flip();
            IntBuffer width = stack.mallocInt(1);
            IntBuffer height = stack.mallocInt(1);
            ByteBuffer pixels = STBImage.stbi_load_from_memory(file, width, height, stack.mallocInt(1), RGBA_CHANNELS);
            if (pixels == null) {
                throw new IOException(location + ": " + STBImage.stbi_failure_reason());
            }
            NativeImage image =
                new NativeImage(NativeImage.Format.RGBA, width.get(0), height.get(0), true, MemoryUtil.memAddress(pixels));
            return MipmapGenerator.generateMipLevels(location, new NativeImage[] {image},
                Mth.log2(Math.min(image.getWidth(), image.getHeight())), MipmapStrategy.MEAN, 0, image.computeTransparency());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } finally {
            MemoryUtil.memFree(file);
        }
    }
}
