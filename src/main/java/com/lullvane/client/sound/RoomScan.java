package com.lullvane.client.sound;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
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

    private static final Set<ResourceKey<BlockSoundSet>> SOFT = Set.of(BlockSoundSets.WOOL, BlockSoundSets.SNOW, BlockSoundSets.POWDER_SNOW, BlockSoundSets.GRASS,
        BlockSoundSets.GRAVEL, BlockSoundSets.SAND, BlockSoundSets.MOSS, BlockSoundSets.MUD, BlockSoundSets.ROOTED_DIRT, BlockSoundSets.SOUL_SAND, BlockSoundSets.SOUL_SOIL,
        BlockSoundSets.WART_BLOCK, BlockSoundSets.SPONGE, BlockSoundSets.WET_SPONGE, BlockSoundSets.SLIME_BLOCK, BlockSoundSets.HONEY_BLOCK);
    private static final Set<ResourceKey<BlockSoundSet>> WOODEN = Set.of(BlockSoundSets.WOOD, BlockSoundSets.CHERRY_WOOD, BlockSoundSets.BAMBOO_WOOD, BlockSoundSets.NETHER_WOOD,
        BlockSoundSets.STEM, BlockSoundSets.PACKED_MUD);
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
            if (block.getY() >= level.getMaxY() + 1) {
                return;
            }
            BlockState state = level.getBlockState(block);
            if (!state.isAir() && isWall(level, state)) {
                distances[index] = step;
                hardness[index] = state.getSounds().map(RoomScan::hardness).orElse(1.0F);
                return;
            }
        }
    }

    /** Whole blocks, and the slabs and stairs that many roofs are made of. Leaves, glass and barriers hold no sound. */
    private boolean isWall(Level level, BlockState state) {
        return state.canOcclude() && (state.isCollisionShapeFullBlock(level, block)
            || state.getBlock() instanceof SlabBlock || state.getBlock() instanceof StairBlock);
    }

    private static float hardness(ResourceKey<BlockSoundSet> sound) {
        return SOFT.contains(sound) ? SOFT_HARDNESS : WOODEN.contains(sound) ? WOODEN_HARDNESS : 1.0F;
    }
}
