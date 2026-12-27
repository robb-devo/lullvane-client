package com.lullvane.client.snow;

import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

/**
 * The surface of one block of snow: the server's look with its steps rounded off, and the mod's own tracks in it. A height
 * belongs to a corner between four columns and is the middle of them, also of those of the next block, so two blocks always meet.
 */
final class SnowSurface {
    static final int SIZE = SnowLook.SIZE;
    static final int CORNERS = SIZE + 1;
    /** Columns of the next blocks that count: two for the shade, and one more to round them off. */
    private static final int MARGIN = 2;
    private static final int WIDE = SIZE + 2 * MARGIN;
    /** How high the server's snow lies where nobody has walked. */
    private static final float UNTOUCHED = 6;
    /** How far it sinks where somebody has waded through, beside the footprints. */
    private static final float TROUGH = 1.7F;
    /** How much the columns farther away count, or slopes would be stairs. */
    private static final float SOFT = 0.4F;
    private static final float LOWEST = 0.4F;
    private static final float HIGHEST = 15.9F;
    /** Heights are rounded to this part of a pixel, so that level snow is exactly level. */
    private static final float ROUND = 64;
    /** Pieces are joined where the ground could not even shine through the seam: in pixels, and in shares of the light. */
    private static final float SAME_HEIGHT = 0.02F;
    private static final float SAME_SHADE = 0.02F;
    private static final int LARGEST = 8;

    /** The block and the eight round it, by {@code (z + 1) * 3 + x + 1}. */
    interface Surroundings {
        @Nullable
        SnowLook look(int x, int z);

        @Nullable
        Track track(int x, int z);
    }

    interface Pieces {
        void piece(int x, int z, int size);
    }

    private final SnowLook[] looks = new SnowLook[9];
    private final Track[] tracks = new Track[9];
    private final float[] columns = new float[WIDE * WIDE];
    /** How far below the untouched snow each column is. */
    private final float[] depths = new float[WIDE * WIDE];
    private final float[] heights = new float[CORNERS * CORNERS];
    private final float[] shades = new float[CORNERS * CORNERS];

    SnowSurface(Surroundings surroundings) {
        for (int z = -1; z <= 1; z++) {
            for (int x = -1; x <= 1; x++) {
                looks[(z + 1) * 3 + x + 1] = surroundings.look(x, z);
                tracks[(z + 1) * 3 + x + 1] = surroundings.track(x, z);
            }
        }
        for (int z = 0; z < WIDE; z++) {
            for (int x = 0; x < WIDE; x++) {
                fill(z * WIDE + x, x - MARGIN, z - MARGIN);
            }
        }
        for (int z = 0; z < CORNERS; z++) {
            for (int x = 0; x < CORNERS; x++) {
                heights[z * CORNERS + x] = Math.round(Mth.lerp(SOFT, middle(columns, x, z, 1), middle(columns, x, z, 2)) * ROUND) / ROUND;
                shades[z * CORNERS + x] = shadeAt(x, z);
            }
        }
    }

    private static int block(int x, int z) {
        return ((z >> 4) + 1) * 3 + (x >> 4) + 1;
    }

    private static int cell(int x, int z) {
        return (z & 15) * SIZE + (x & 15);
    }

    /** What the server shows, NaN where no snow lies. */
    private float shown(int x, int z) {
        SnowLook look = looks[block(x, z)];
        return look == null ? Float.NaN : look.heights()[cell(x, z)];
    }

    private void fill(int column, int x, int z) {
        SnowLook look = looks[block(x, z)];
        if (look == null) {
            columns[column] = Float.NaN;
            depths[column] = Float.NaN;
            return;
        }
        float height = look.heights()[cell(x, z)];
        float before = height;
        if (look.trodden()) {
            before = UNTOUCHED;
            float sum = 0;
            int count = 0;
            for (int nearZ = z - 1; nearZ <= z + 1; nearZ++) {
                for (int nearX = x - 1; nearX <= x + 1; nearX++) {
                    float near = shown(nearX, nearZ);
                    if (!Float.isNaN(near)) {
                        sum += near;
                        count++;
                    }
                }
            }
            height = sum / count;
        }
        Track track = tracks[block(x, z)];
        if (track != null) {
            float seen = track.seen(cell(x, z));
            height = Mth.lerp(seen, height, before - TROUGH * seen * seen * track.open()) + track.change(cell(x, z));
        }
        columns[column] = Math.clamp(height, LOWEST, HIGHEST);
        depths[column] = Math.max(0, before - columns[column]);
    }

    /** The middle of the columns round a corner, so many to each side. NaN where no snow lies. */
    private static float middle(float[] columns, int x, int z, int reach) {
        float sum = 0;
        int count = 0;
        for (int nearZ = z - reach; nearZ < z + reach; nearZ++) {
            for (int nearX = x - reach; nearX < x + reach; nearX++) {
                float near = columns[(nearZ + MARGIN) * WIDE + nearX + MARGIN];
                if (!Float.isNaN(near)) {
                    sum += near;
                    count++;
                }
            }
        }
        return count == 0 ? Float.NaN : sum / count;
    }

    /**
     * Light from one side and dimness in hollows, painted on like the pack paints it, because Minecraft without a shader pack
     * gives every slope the same light. Level snow gets 1, as bright as the snow beside it.
     */
    private float shadeAt(int x, int z) {
        float height = heights[z * CORNERS + x];
        float hollow = Math.clamp(middle(columns, x, z, 2) - height, 0, 3);
        float next = middle(columns, x + 1, z + 1, 1);
        float rise = Float.isNaN(next) ? 0 : Math.clamp(next - height, -3, 2);
        return Math.clamp(1 - 0.05F * middle(depths, x, z, 1) - 0.07F * hollow + 0.06F * rise, 0.5F, 1);
    }

    float height(int x, int z) {
        return heights[z * CORNERS + x];
    }

    float shade(int x, int z) {
        return shades[z * CORNERS + x];
    }

    /** Whether the snow beside it leaves some of this side bare. */
    boolean showsSide(int stepX, int stepZ) {
        int beside = (stepZ + 1) * 3 + stepX + 1;
        if (looks[beside] == null) {
            return true;
        }
        if (looks[beside].trodden() || tracks[beside] != null) {
            return false;
        }
        for (int i = 0; i < SIZE; i++) {
            int x = stepX == 0 ? i : stepX < 0 ? -1 : SIZE;
            int z = stepZ == 0 ? i : stepZ < 0 ? -1 : SIZE;
            int cornerX = stepX > 0 ? SIZE : stepX < 0 ? 0 : i;
            int cornerZ = stepZ > 0 ? SIZE : stepZ < 0 ? 0 : i;
            if (Math.max(height(cornerX, cornerZ), height(cornerX + (stepX == 0 ? 1 : 0), cornerZ + (stepZ == 0 ? 1 : 0))) > shown(x, z) + SAME_HEIGHT) {
                return true;
            }
        }
        return false;
    }

    /** The surface in as few pieces as it takes. */
    void pieces(Pieces out) {
        for (int z = 0; z < SIZE; z += LARGEST) {
            for (int x = 0; x < SIZE; x += LARGEST) {
                split(x, z, LARGEST, out);
            }
        }
    }

    private void split(int x, int z, int size, Pieces out) {
        if (size == 1 || isEven(heights, x, z, size, SAME_HEIGHT) && isEven(shades, x, z, size, SAME_SHADE)) {
            out.piece(x, z, size);
            return;
        }
        int half = size / 2;
        split(x, z, half, out);
        split(x + half, z, half, out);
        split(x, z + half, half, out);
        split(x + half, z + half, half, out);
    }

    private static boolean isEven(float[] values, int x, int z, int size, float most) {
        float a = values[z * CORNERS + x];
        float b = values[z * CORNERS + x + size];
        float c = values[(z + size) * CORNERS + x];
        float d = values[(z + size) * CORNERS + x + size];
        for (int i = 0; i <= size; i++) {
            for (int j = 0; j <= size; j++) {
                float across = (float) j / size;
                float expected = Mth.lerp((float) i / size, Mth.lerp(across, a, b), Mth.lerp(across, c, d));
                if (Math.abs(values[(z + i) * CORNERS + x + j] - expected) > most) {
                    return false;
                }
            }
        }
        return true;
    }
}
