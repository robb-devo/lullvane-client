package com.lullvane.client.sound;

import net.minecraft.sounds.SoundSource;

import java.util.List;
import java.util.Set;

/** Tells the sounds of the place, a step or a blow, from those that are only for the player: music, menus and signals. */
final class PlaceSounds {
    private static final Set<SoundSource> DRY_SOURCES = Set.of(SoundSource.MASTER, SoundSource.MUSIC, SoundSource.RECORDS, SoundSource.WEATHER);
    /** Beginnings of names, in Minecraft and in Lullvane's resource pack: what is played to the player and not by the place. */
    private static final List<String> DRY_NAMES = List.of("ui.", "music.", "amb.", "ambient.", "tune.", "npc.", "quest.", "stash.",
        "block.note_block.", "entity.experience_orb.", "entity.player.levelup");

    private PlaceSounds() {
    }

    static boolean isOne(SoundSource source, String name) {
        return !DRY_SOURCES.contains(source) && DRY_NAMES.stream().noneMatch(name::startsWith);
    }
}
