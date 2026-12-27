package com.lullvane.client.sound;

import com.lullvane.client.LullvaneClient;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.AL11;
import org.lwjgl.openal.ALC10;
import org.lwjgl.openal.EXTEfx;

/**
 * One reverb of OpenAL's effects extension (EFX), which every sound of the world is sent to. While it is silent it has no effect
 * loaded, and the sound card has nothing to do for it.
 */
final class Reverb {
    /** The answer to a blow is 10 to 13 decibels quieter than the blow, all in all. */
    private static final float LOUDNESS = 0.32F;
    private static final float REFLECTIONS = 0.35F;
    private static final float TAIL = 1.0F;
    /** Rock keeps the high tones for itself, which makes the answer dark and soft. */
    private static final float HIGH_TONES = 0.55F;
    private static final float HIGH_TONES_DECAY = 0.6F;

    private final int slot;
    private final int effect;
    private float gain;

    private Reverb(int slot, int effect) {
        this.slot = slot;
        this.effect = effect;
    }

    /** For the sound device that has just been opened, or null if it has no such effects. */
    static Reverb create() {
        long device = ALC10.alcGetContextsDevice(ALC10.alcGetCurrentContext());
        if (!ALC10.alcIsExtensionPresent(device, "ALC_EXT_EFX") || ALC10.alcGetInteger(device, EXTEfx.ALC_MAX_AUXILIARY_SENDS) < 1) {
            LullvaneClient.LOGGER.info("The sound device has no effects, so there is no echo in caves");
            return null;
        }
        AL10.alGetError();
        int slot = EXTEfx.alGenAuxiliaryEffectSlots();
        int effect = EXTEfx.alGenEffects();
        EXTEfx.alEffecti(effect, EXTEfx.AL_EFFECT_TYPE, EXTEfx.AL_EFFECT_EAXREVERB);
        EXTEfx.alEffectf(effect, EXTEfx.AL_EAXREVERB_GAIN, LOUDNESS);
        EXTEfx.alEffectf(effect, EXTEfx.AL_EAXREVERB_GAINHF, HIGH_TONES);
        EXTEfx.alEffectf(effect, EXTEfx.AL_EAXREVERB_DECAY_HFRATIO, HIGH_TONES_DECAY);
        EXTEfx.alEffectf(effect, EXTEfx.AL_EAXREVERB_REFLECTIONS_GAIN, REFLECTIONS);
        EXTEfx.alEffectf(effect, EXTEfx.AL_EAXREVERB_LATE_REVERB_GAIN, TAIL);
        EXTEfx.alAuxiliaryEffectSlotf(slot, EXTEfx.AL_EFFECTSLOT_GAIN, 0.0F);
        int error = AL10.alGetError();
        if (error != AL10.AL_NO_ERROR) {
            LullvaneClient.LOGGER.warn("No echo in caves: the sound device refused the effect ({})", AL10.alGetString(error));
            return null;
        }
        return new Reverb(slot, effect);
    }

    /** Lets a sound through to the reverb. It gets quieter with the distance as the sound itself does. */
    void hear(int source) {
        AL11.alSource3i(source, EXTEfx.AL_AUXILIARY_SEND_FILTER, slot, 0, EXTEfx.AL_FILTER_NULL);
        AL10.alSourcef(source, EXTEfx.AL_ROOM_ROLLOFF_FACTOR, 1.0F);
        // Minecraft would report it as an error of its own.
        AL10.alGetError();
    }

    void room(EchoRoom room) {
        EXTEfx.alEffectf(effect, EXTEfx.AL_EAXREVERB_DECAY_TIME, room.decay());
        EXTEfx.alEffectf(effect, EXTEfx.AL_EAXREVERB_REFLECTIONS_DELAY, room.delay());
        EXTEfx.alEffectf(effect, EXTEfx.AL_EAXREVERB_LATE_REVERB_DELAY, room.delay());
        // The slot takes a copy, so it has to be told again.
        EXTEfx.alAuxiliaryEffectSloti(slot, EXTEfx.AL_EFFECTSLOT_EFFECT, effect);
        AL10.alGetError();
    }

    float gain() {
        return gain;
    }

    void setGain(float gain) {
        this.gain = gain;
        EXTEfx.alAuxiliaryEffectSlotf(slot, EXTEfx.AL_EFFECTSLOT_GAIN, gain);
        if (gain == 0.0F) {
            EXTEfx.alAuxiliaryEffectSloti(slot, EXTEfx.AL_EFFECTSLOT_EFFECT, EXTEfx.AL_EFFECT_NULL);
        }
        AL10.alGetError();
    }
}
