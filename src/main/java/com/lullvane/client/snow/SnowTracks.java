package com.lullvane.client.snow;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** The tracks near the player. They cost nothing until somebody walks: then the section they lie in is built again. */
final class SnowTracks {
    /** Blocks with tracks at once. Each takes half a kilobyte. */
    private static final int MOST = 1024;
    /** Ticks between two rounds of building, and sections in each. */
    private static final int BUILD_EVERY = 3;
    private static final int BUILD_AT_ONCE = 5;
    private static final int SECOND = 20;
    /** While it snows they fill so many times as fast, like the server's. */
    private static final int SNOWING = 3;
    /** A neighbour's surface reaches one column over. */
    private static final int EDGE = 1;

    private final Map<Long, Track> tracks = new ConcurrentHashMap<>();
    private final Set<Long> sections = new LinkedHashSet<>();
    private int now;

    @Nullable
    Track at(long block) {
        return tracks.get(block);
    }

    int count() {
        return tracks.size();
    }

    void clear() {
        tracks.clear();
        sections.clear();
    }

    /** Presses a shape into the snow that lies at this height. */
    void press(ClientLevel level, Vec3 middle, Shape shape) {
        int y = Mth.floor(middle.y + 0.05);
        double reach = shape.reach();
        int fromX = Mth.floor((middle.x - reach) * SnowLook.SIZE) - EDGE;
        int toX = Mth.floor((middle.x + reach) * SnowLook.SIZE) + EDGE;
        int fromZ = Mth.floor((middle.z - reach) * SnowLook.SIZE) - EDGE;
        int toZ = Mth.floor((middle.z + reach) * SnowLook.SIZE) + EDGE;
        for (int blockZ = fromZ >> 4; blockZ <= toZ >> 4; blockZ++) {
            for (int blockX = fromX >> 4; blockX <= toX >> 4; blockX++) {
                BlockPos block = new BlockPos(blockX, y, blockZ);
                SnowLook look = SnowLook.of(level.getBlockState(block));
                if (look == null) {
                    continue;
                }
                Track track = tracks.computeIfAbsent(block.asLong(), key -> new Track(look.amount()));
                track.renew();
                boolean changed = false;
                for (int z = Math.max(fromZ, blockZ << 4); z <= Math.min(toZ, (blockZ << 4) + 15); z++) {
                    for (int x = Math.max(fromX, blockX << 4); x <= Math.min(toX, (blockX << 4) + 15); x++) {
                        double awayX = (x + 0.5) / SnowLook.SIZE - middle.x;
                        double awayZ = (z + 0.5) / SnowLook.SIZE - middle.z;
                        changed |= track.press((z & 15) * SnowLook.SIZE + (x & 15), shape.change(awayX, awayZ), shape.known(awayX, awayZ));
                    }
                }
                if (changed) {
                    sections.add(SectionPos.blockToSection(block.asLong()));
                }
            }
        }
    }

    void tick(Minecraft minecraft, ClientLevel level) {
        now++;
        if (now % SECOND == 0) {
            age(level);
            thinOut(minecraft.gameRenderer.getMainCamera().getPosition());
        }
        if (now % BUILD_EVERY == 0) {
            Iterator<Long> waiting = sections.iterator();
            for (int i = 0; i < BUILD_AT_ONCE && waiting.hasNext(); i++) {
                long section = waiting.next();
                waiting.remove();
                minecraft.levelRenderer.setSectionDirty(SectionPos.x(section), SectionPos.y(section), SectionPos.z(section));
            }
        }
    }

    private void age(ClientLevel level) {
        int seconds = level.isRaining() ? SNOWING : 1;
        for (Iterator<Map.Entry<Long, Track>> all = tracks.entrySet().iterator(); all.hasNext(); ) {
            Map.Entry<Long, Track> entry = all.next();
            BlockPos block = BlockPos.of(entry.getKey());
            Track track = entry.getValue();
            SnowLook look = SnowLook.of(level.getBlockState(block));
            if (look == null) {
                all.remove();
                continue;
            }
            boolean changed = track.serverShows(look.amount()) | track.grow(seconds);
            // A full one stays as long as the server still shows a track there, or that would come back
            if (track.open() <= 0 && !look.trodden()) {
                all.remove();
                changed = true;
            }
            if (changed) {
                sections.add(SectionPos.blockToSection(block.asLong()));
            }
        }
    }

    /** Too many: the farthest go first. */
    private void thinOut(Vec3 camera) {
        int over = tracks.size() - MOST;
        if (over <= 0) {
            return;
        }
        List<Long> farthest = tracks.keySet().stream()
            .sorted(Comparator.comparingDouble(block -> -BlockPos.of(block).distToCenterSqr(camera))).limit(over).toList();
        for (long block : farthest) {
            tracks.remove(block);
            sections.add(SectionPos.blockToSection(block));
        }
    }
}
