package com.lullvane.client.sound;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.Arrays;
import java.util.Set;

/** Feels its way round the listener, a few directions in each tick, so that it never costs a frame anything. */
final class RoomScan {
    /** In blocks. The far end of the largest halls. */
    private static final int REACH = 64;
    private static final int LOOKS_PER_TICK = 3;
    /** Whoever moves further than this in one tick has been teleported. */
    private static final double JUMP = 8.0;

    private static final Set<SoundType> SOFT = Set.of(SoundType.WOOL, SoundType.SNOW, SoundType.POWDER_SNOW, SoundType.GRASS,
        SoundType.GRAVEL, SoundType.SAND, SoundType.MOSS, SoundType.MUD, SoundType.ROOTED_DIRT, SoundType.SOUL_SAND, SoundType.SOUL_SOIL,
        SoundType.WART_BLOCK, SoundType.SPONGE, SoundType.WET_SPONGE, SoundType.SLIME_BLOCK, SoundType.HONEY_BLOCK);
    private static final Set<SoundType> WOODEN = Set.of(SoundType.WOOD, SoundType.CHERRY_WOOD, SoundType.BAMBOO_WOOD, SoundType.NETHER_WOOD,
        SoundType.STEM, SoundType.PACKED_MUD);
    private static final float SOFT_HARDNESS = 0.05F;
    private static final float WOODEN_HARDNESS = 0.5F;

    private final float[] distances = new float[EchoRoom.DIRECTIONS.length];
    private final float[] hardness = new float[EchoRoom.DIRECTIONS.length];
    private final BlockPos.MutableBlockPos block = new BlockPos.MutableBlockPos();
    private Vec3 last = Vec3.ZERO;
    private int next;
    private EchoRoom room = EchoRoom.OPEN;

    RoomScan() {
        clear();
    }

    void clear() {
        Arrays.fill(distances, EchoRoom.NO_WALL);
        next = 0;
        room = EchoRoom.OPEN;
        last = Vec3.ZERO;
    }

    EchoRoom tick(Level level, Vec3 ear) {
        boolean jumped = ear.distanceToSqr(last) > JUMP * JUMP;
        last = ear;
        int looks = jumped ? EchoRoom.DIRECTIONS.length : LOOKS_PER_TICK;
        for (int i = 0; i < looks; i++) {
            look(level, ear, next);
            next = (next + 1) % EchoRoom.DIRECTIONS.length;
        }
        if (jumped || next == 0) {
            room = EchoRoom.of(distances, hardness);
        }
        return room;
    }

    private void look(Level level, Vec3 ear, int index) {
        float[] direction = EchoRoom.DIRECTIONS[index];
        distances[index] = EchoRoom.NO_WALL;
        for (int step = 1; step <= REACH; step++) {
            block.set(Mth.floor(ear.x + direction[0] * step), Mth.floor(ear.y + direction[1] * step), Mth.floor(ear.z + direction[2] * step));
            if (block.getY() >= level.getMaxBuildHeight()) {
                return;
            }
            BlockState state = level.getBlockState(block);
            if (!state.isAir() && isWall(level, state)) {
                distances[index] = step;
                hardness[index] = hardness(state.getSoundType());
                return;
            }
        }
    }

    /** Whole blocks, and the slabs and stairs that many roofs are made of. Leaves, glass and barriers hold no sound. */
    private boolean isWall(Level level, BlockState state) {
        return state.canOcclude() && (state.isCollisionShapeFullBlock(level, block)
            || state.getBlock() instanceof SlabBlock || state.getBlock() instanceof StairBlock);
    }

    private static float hardness(SoundType sound) {
        return SOFT.contains(sound) ? SOFT_HARDNESS : WOODEN.contains(sound) ? WOODEN_HARDNESS : 1.0F;
    }
}
