package com.lullvane.client.snow;

import net.fabricmc.fabric.api.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.renderer.v1.model.ForwardingBakedModel;
import net.fabricmc.fabric.api.renderer.v1.RendererAccess;
import net.fabricmc.fabric.api.renderer.v1.material.RenderMaterial;
import net.fabricmc.fabric.api.renderer.v1.render.RenderContext;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

/**
 * The pack's model of a block of snow. Where nobody has walked it is drawn as it is. Where there are tracks the block gets a
 * surface of its own, built into the world like any other block, so that light, shadows and shader packs treat it as one.
 */
final class SnowModel extends ForwardingBakedModel {
    private static final float PIXEL = 1F / SnowLook.SIZE;
    /** The darker sides of the pack's own snow. */
    private static final float SIDE = 0.93F;
    private static final float DARK_SIDE = 0.87F;

    @Nullable
    private final SnowLook look;

    SnowModel(BakedModel model) {
        wrapped = model;
        look = SnowLook.read(model);
    }

    @Nullable
    SnowLook look() {
        return look;
    }

    @Override
    public boolean isVanillaAdapter() {
        return look == null && super.isVanillaAdapter();
    }

    @Override
    public void emitBlockQuads(BlockAndTintGetter view, BlockState state, BlockPos block, Supplier<RandomSource> random, RenderContext context) {
        if (look == null || !DeepSnow.isOn() || !look.trodden() && DeepSnow.track(block) == null) {
            super.emitBlockQuads(view, state, block, random, context);
            return;
        }
        SnowSurface surface = new SnowSurface(new SnowSurface.Surroundings() {
            @Override
            @Nullable
            public SnowLook look(int x, int z) {
                return x == 0 && z == 0 ? look : SnowLook.of(view.getBlockState(block.offset(x, 0, z)));
            }

            @Override
            @Nullable
            public Track track(int x, int z) {
                return DeepSnow.track(block.offset(x, 0, z));
            }
        });
        QuadEmitter quads = context.getEmitter();
        RenderMaterial material = RendererAccess.INSTANCE.getRenderer().materialFinder().disableDiffuse(true).find();
        SmoothLight light = SmoothLight.of(view, block);
        surface.pieces((x, z, size) -> {
            // A piece is two triangles, split from the first corner to the third: along the slope, or it would be folded across
            int turn = Math.abs(surface.height(x, z) - surface.height(x + size, z + size))
                <= Math.abs(surface.height(x, z + size) - surface.height(x + size, z)) ? 0 : 3;
            corner(quads, turn, surface, light, x, z);
            corner(quads, turn + 1 & 3, surface, light, x, z + size);
            corner(quads, turn + 2 & 3, surface, light, x + size, z + size);
            corner(quads, turn + 3 & 3, surface, light, x + size, z);
            finish(quads, material);
        });
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (surface.showsSide(side.getStepX(), side.getStepZ())) {
                side(quads, material, surface, side);
            }
        }
    }

    private void corner(QuadEmitter quads, int index, SnowSurface surface, @Nullable SmoothLight light, int x, int z) {
        quads.pos(index, x * PIXEL, surface.height(x, z) * PIXEL, z * PIXEL);
        // Seen from above it is a level sheet: slopes are painted on, and get no second shade from the ground beside them
        quads.normal(index, 0, 1, 0);
        paint(quads, index, x, z, surface.shade(x, z));
        if (light != null) {
            light.apply(quads, index, x * PIXEL, z * PIXEL);
        }
    }

    private void paint(QuadEmitter quads, int index, float x, float z, float shade) {
        TextureAtlasSprite sprite = look.sprite();
        quads.uv(index, sprite.getU(x * PIXEL), sprite.getV(z * PIXEL));
        // Hollows are a little blue
        float dim = 1 - shade;
        int red = Math.round(255 * (shade - 0.1F * dim));
        int green = Math.round(255 * shade);
        int blue = Math.round(255 * (shade + 0.25F * dim));
        quads.color(index, 0xFF000000 | red << 16 | green << 8 | blue);
    }

    private static void finish(QuadEmitter quads, RenderMaterial material) {
        quads.material(material);
        quads.emit();
    }

    /** From the surface down to the ground. */
    private void side(QuadEmitter quads, RenderMaterial material, SnowSurface surface, Direction side) {
        boolean alongX = side.getStepX() == 0;
        int at = side.getAxisDirection() == Direction.AxisDirection.POSITIVE ? SnowLook.SIZE : 0;
        // Seen from outside the first corner is on the left
        boolean forwards = side == Direction.SOUTH || side == Direction.WEST;
        float shade = alongX ? SIDE : DARK_SIDE;
        for (int i = 0; i < SnowLook.SIZE; i++) {
            int left = forwards ? i : i + 1;
            int right = forwards ? i + 1 : i;
            float leftHeight = alongX ? surface.height(left, at) : surface.height(at, left);
            float rightHeight = alongX ? surface.height(right, at) : surface.height(at, right);
            sideCorner(quads, 0, alongX, at, left, leftHeight, shade);
            sideCorner(quads, 1, alongX, at, left, 0, shade);
            sideCorner(quads, 2, alongX, at, right, 0, shade);
            sideCorner(quads, 3, alongX, at, right, rightHeight, shade);
            quads.cullFace(side);
            finish(quads, material);
        }
    }

    private void sideCorner(QuadEmitter quads, int index, boolean alongX, int at, int along, float height, float shade) {
        quads.pos(index, (alongX ? along : at) * PIXEL, height * PIXEL, (alongX ? at : along) * PIXEL);
        paint(quads, index, along, SnowLook.SIZE - height, shade);
    }
}
