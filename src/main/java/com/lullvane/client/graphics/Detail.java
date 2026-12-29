package com.lullvane.client.graphics;

import net.minecraft.client.Options;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

import java.util.Locale;

/**
 * Leaves with holes, rain far around and darker corners, or none of that. Minecraft had one setting for these three once,
 * and has one for each now.
 */
public enum Detail {
    FAST(false, 5),
    FANCY(true, 10);

    private final boolean fancy;
    private final int weatherRadius;

    Detail(boolean fancy, int weatherRadius) {
        this.fancy = fancy;
        this.weatherRadius = weatherRadius;
    }

    public void apply(Options options) {
        options.cutoutLeaves().set(fancy);
        options.vignette().set(fancy);
        options.weatherRadius().set(weatherRadius);
        // The slowest setting of all, which none of ours asks for
        options.improvedTransparency().set(false);
    }

    /** Null when the player has mixed them. */
    @Nullable
    public static Detail of(Options options) {
        for (Detail detail : values()) {
            if (options.cutoutLeaves().get() == detail.fancy && options.vignette().get() == detail.fancy
                && options.weatherRadius().get() == detail.weatherRadius && !options.improvedTransparency().get()) {
                return detail;
            }
        }
        return null;
    }

    public Component displayName() {
        return Component.translatable("options.graphics." + name().toLowerCase(Locale.ROOT));
    }
}
