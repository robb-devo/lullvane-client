package com.lullvane.client.snow;

import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

/**
 * The light on a slope, in between the light of the blocks round it. Fabric's own renderer rounds it down to whole levels there,
 * and a track would run through the light of a lamp in hard steps. Sodium does it right.
 */
final class SmoothLight {
    private static final boolean NEEDED = !FabricLoader.getInstance().isModLoaded("sodium");
    private static final int PART = 0xFF;
    private static final int SKY = 16;

    /** Sky and block light at the four corners of the block, by {@code (z * 2 + x) * 2}. */
    private final float[] corners = new float[8];

    private SmoothLight(BlockAndTintGetter view, BlockPos block) {
        int[] lights = new int[9];
        for (int i = 0; i < lights.length; i++) {
            lights[i] = LightCoordsUtil.getLightCoords(view, block.offset(i % 3 - 1, 0, i / 3 - 1));
        }
        for (int corner = 0; corner < 4; corner++) {
            int first = corner / 2 * 3 + corner % 2;
            for (int near : new int[] {first, first + 1, first + 3, first + 4}) {
                // It is dark inside a wall, which says nothing about the snow beside it
                int light = lights[near] == 0 ? lights[4] : lights[near];
                corners[corner * 2] += (light >> SKY & PART) / 4F;
                corners[corner * 2 + 1] += (light & PART) / 4F;
            }
        }
    }

    @Nullable
    static SmoothLight of(BlockAndTintGetter view, BlockPos block) {
        return NEEDED ? new SmoothLight(view, block) : null;
    }

    /** @param x from 0 to 1, like {@code z} */
    void apply(QuadEmitter quads, int index, float x, float z) {
        quads.lightmap(index, Math.round(at(0, x, z)) << SKY | Math.round(at(1, x, z)));
    }

    private float at(int kind, float x, float z) {
        return Mth.lerp(z, Mth.lerp(x, corners[kind], corners[2 + kind]), Mth.lerp(x, corners[4 + kind], corners[6 + kind]));
    }
}
