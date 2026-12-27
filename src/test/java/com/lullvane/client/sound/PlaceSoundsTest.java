package com.lullvane.client.sound;

import net.minecraft.sounds.SoundSource;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlaceSoundsTest {
    @Test
    void whatHappensInThePlaceHasAnEcho() {
        assertTrue(PlaceSounds.isOne(SoundSource.BLOCKS, "block.stone.break"));
        assertTrue(PlaceSounds.isOne(SoundSource.PLAYERS, "combat.heavy"));
        assertTrue(PlaceSounds.isOne(SoundSource.HOSTILE, "boss.impact"));
    }

    @Test
    void musicAndMenusHaveNone() {
        assertFalse(PlaceSounds.isOne(SoundSource.MASTER, "combat.heavy"));
        assertFalse(PlaceSounds.isOne(SoundSource.MUSIC, "anything"));
        assertFalse(PlaceSounds.isOne(SoundSource.PLAYERS, "ui.click"));
        assertFalse(PlaceSounds.isOne(SoundSource.AMBIENT, "amb.lullveins"));
        assertFalse(PlaceSounds.isOne(SoundSource.NEUTRAL, "npc.key.oak"));
    }
}
