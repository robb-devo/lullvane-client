package com.lullvane.client.snow;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * How high the snow of one block stands, column by column, read from the model the resource pack draws it with. The server lays
 * its snow as blocks no world uses and the pack gives them their looks, so the model is the only one who knows.
 *
 * @param heights in pixels, 0 where the ground shows, by {@code z * 16 + x}
 * @param trodden something has pressed it down already
 */
record SnowLook(float[] heights, boolean trodden, TextureAtlasSprite sprite) {
    static final int SIZE = 16;
    /** The pack keeps its snow here, in whichever namespace. */
    private static final String FOLDER = "block/winter/";
    private static final String TRODDEN = FOLDER + "floor";
    /** Less than this is powder on a street: it flies, but nothing leaves a track in it. */
    private static final float DEEP = 3;
    private static final float ROUNDING = 1.0E-3F;

    static boolean isSnow(BlockStateModel model) {
        return model.particleMaterial().sprite().contents().name().getPath().startsWith(FOLDER);
    }

    /** What lies in this block, or null for anything but deep snow. */
    @Nullable
    static SnowLook of(BlockState state) {
        // White leaves and white ground are drawn with the same pictures, but they are blocks of the world
        if (state.isAir() || state.canOcclude() || state.getBlock() instanceof LeavesBlock) {
            return null;
        }
        return modelOf(state) instanceof SnowModel model ? model.look() : null;
    }

    static BlockStateModel modelOf(BlockState state) {
        return Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(state);
    }

    /** Null when tracks can't be pressed into it: too thin, or it hangs out of its block. */
    @Nullable
    static SnowLook read(BlockStateModel model) {
        float[] heights = new float[SIZE * SIZE];
        boolean trodden = false;
        List<BlockStateModelPart> parts = new ArrayList<>();
        model.collectParts(RandomSource.create(42), parts);
        for (BlockStateModelPart part : parts) {
            for (int side = -1; side < 6; side++) {
                for (BakedQuad quad : part.getQuads(side < 0 ? null : Direction.from3DDataValue(side))) {
                    trodden |= quad.materialInfo().sprite().contents().name().getPath().equals(TRODDEN);
                    if (!addTop(heights, quad.position0(), quad.position1(), quad.position2(), quad.position3())) {
                        return null;
                    }
                }
            }
        }
        float highest = 0;
        for (float height : heights) {
            highest = Math.max(highest, height);
        }
        return highest < DEEP && !trodden ? null : new SnowLook(heights, trodden, model.particleMaterial().sprite());
    }

    /** Lays a level face over the columns it covers. False when it is not inside the block. */
    static boolean addTop(float[] heights, Vector3fc... corners) {
        float[] low = new float[3];
        float[] high = new float[3];
        Arrays.fill(low, Float.MAX_VALUE);
        Arrays.fill(high, -Float.MAX_VALUE);
        for (Vector3fc corner : corners) {
            for (int axis = 0; axis < 3; axis++) {
                float value = corner.get(axis);
                low[axis] = Math.min(low[axis], value);
                high[axis] = Math.max(high[axis], value);
            }
        }
        for (int axis = 0; axis < 3; axis++) {
            if (low[axis] < -ROUNDING || high[axis] > 1 + ROUNDING) {
                return false;
            }
        }
        if (high[1] - low[1] > ROUNDING) {
            return true;
        }
        for (int z = 0; z < SIZE; z++) {
            for (int x = 0; x < SIZE; x++) {
                float middleX = (x + 0.5F) / SIZE;
                float middleZ = (z + 0.5F) / SIZE;
                if (middleX > low[0] && middleX < high[0] && middleZ > low[2] && middleZ < high[2]) {
                    heights[z * SIZE + x] = Math.max(heights[z * SIZE + x], high[1] * SIZE);
                }
            }
        }
        return true;
    }

    /** All columns together: how much snow there is. */
    float amount() {
        float sum = 0;
        for (float height : heights) {
            sum += height;
        }
        return sum;
    }
}
