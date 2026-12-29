package com.lullvane.client.gui.loading;

import com.lullvane.client.config.LullvaneConfig;
import com.lullvane.client.integration.OptionalMods;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.List;

/** One tip after the other. They go by the clock, so the next loading screen carries on where the last one stopped. */
final class Tips {
    private static final long SHOWN_MILLIS = 7000;
    private static final long FADE_MILLIS = 400;
    private static final List<String> KEYS = keys();

    private Tips() {
    }

    private static List<String> keys() {
        List<String> names = new ArrayList<>(List.of(
            "leaps", "deep", "graphics", "pets", "island", "fishing", "rooms", "farming", "shiny"));
        if (OptionalMods.IRIS) {
            names.add("shaders");
        }
        return names.stream().map(name -> "lullvane.tip." + name).toList();
    }

    /** Empty when the player wants none, and at the start of the game until the language files are there. */
    static Component current() {
        String key = KEYS.get((int) (Util.getMillis() / SHOWN_MILLIS % KEYS.size()));
        boolean shown = LullvaneConfig.get().loadingTips && Language.getInstance().has(key);
        return shown ? Component.translatable(key) : CommonComponents.EMPTY;
    }

    static float opacity() {
        long shown = Util.getMillis() % SHOWN_MILLIS;
        return Math.min(1, Math.min(shown, SHOWN_MILLIS - shown) / (float) FADE_MILLIS);
    }
}
