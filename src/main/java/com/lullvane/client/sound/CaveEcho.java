package com.lullvane.client.sound;

import com.lullvane.client.config.LullvaneConfig;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Caves, mines and halls answer to what sounds in them, the longer the larger they are. It works everywhere and asks no server.
 * Music, menus and everything else that is not a sound of the place stays as it is.
 */
public final class CaveEcho {
    /** Mods that bring an echo of their own. Two at once would be a bath. */
    private static final List<String> OTHER_ECHOES = List.of("sound_physics_remastered", "soundphysics", "dsurround");

    /** The part of the way to the new level that it goes in each tick: about a second from cave to daylight. */
    private static final float GLIDE = 0.14F;
    private static final float SILENCE = 0.004F;

    private static final RoomScan SCAN = new RoomScan();
    /** Sounds start on a thread of their own. */
    @Nullable
    private static volatile Reverb reverb;
    private static EchoRoom applied = EchoRoom.OPEN;

    private CaveEcho() {
    }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(CaveEcho::tick);
    }

    /** Minecraft has opened a sound device: at the start, and again when the player chooses another one. */
    public static void deviceOpened() {
        applied = EchoRoom.OPEN;
        reverb = OTHER_ECHOES.stream().anyMatch(FabricLoader.getInstance()::isModLoaded) ? null : Reverb.create();
    }

    /** What belongs to the device goes with it. */
    public static void deviceClosing() {
        reverb = null;
    }

    /** A sound is about to start. */
    public static void starting(SoundInstance sound, int source) {
        Reverb reverb = CaveEcho.reverb;
        if (reverb != null && isOfThePlace(sound)) {
            reverb.hear(source);
        }
    }

    private static boolean isOfThePlace(SoundInstance sound) {
        return !sound.isRelative() && sound.getAttenuation() != SoundInstance.Attenuation.NONE
            && PlaceSounds.isOne(sound.getSource(), sound.getLocation().getPath());
    }

    /** Whether the sound device can do it. */
    public static boolean isAvailable() {
        return reverb != null;
    }

    /** How loud it is right now, 0 in the open. */
    public static float level() {
        Reverb reverb = CaveEcho.reverb;
        return reverb == null ? 0.0F : reverb.gain();
    }

    private static void tick(Minecraft minecraft) {
        Reverb reverb = CaveEcho.reverb;
        if (reverb == null || minecraft.isPaused()) {
            return;
        }
        EchoRoom room = room(minecraft);
        float gain = reverb.gain();
        float target = room.level();
        if (target > 0.0F && (gain == 0.0F || !room.soundsLike(applied))) {
            reverb.room(room);
            applied = room;
        }
        if (gain != target) {
            float next = gain + (target - gain) * GLIDE;
            reverb.setGain(Math.abs(target - next) < SILENCE ? target : next);
        }
    }

    private static EchoRoom room(Minecraft minecraft) {
        Camera ear = minecraft.gameRenderer.getMainCamera();
        if (minecraft.level == null || !ear.isInitialized() || !LullvaneConfig.get().caveEcho) {
            SCAN.clear();
            return EchoRoom.OPEN;
        }
        return SCAN.tick(minecraft.level, ear.getPosition());
    }
}
