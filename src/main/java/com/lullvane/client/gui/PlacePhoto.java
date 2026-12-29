package com.lullvane.client.gui;

import com.lullvane.client.LullvaneClient;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.util.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/** A photo from the network on the way there. Every trip shows another place. */
public final class PlacePhoto {
    static final List<String> PLACES = List.of("hub", "skywater", "capital", "skyreach", "harbour", "colosseum");
    private static final Identifier TEXTURE = LullvaneClient.id("place_photo");
    private static final long FADE_IN_MILLIS = 350;
    /** Joining goes through several screens. A longer pause between two of them means that a new trip has begun. */
    private static final long SAME_TRIP_MILLIS = 5000;

    private static int place = ThreadLocalRandom.current().nextInt(PLACES.size());
    @Nullable
    private static PhotoTexture photo;
    /** The one Minecraft has, also while the next one is being read. */
    @Nullable
    private static PhotoTexture shown;
    private static long photoSince;
    private static long lastShown = -SAME_TRIP_MILLIS;

    private PlacePhoto() {
    }

    /** Fills the window as soon as the photo is read; until then, whatever is there stays visible. */
    public static void render(GuiGraphicsExtractor graphics, int width, int height) {
        long now = Util.getMillis();
        if (now - lastShown > SAME_TRIP_MILLIS) {
            startTrip();
        }
        lastShown = now;
        if (photo == null) {
            return;
        }
        // The largest part of the photo that has the shape of the window
        float scale = Math.max(width / (float) photo.width(), height / (float) photo.height());
        int visibleWidth = Math.round(width / scale);
        int visibleHeight = Math.round(height / scale);
        graphics.blit(GuiPipeline.TEXTURED, TEXTURE, 0, 0, (photo.width() - visibleWidth) / 2F, (photo.height() - visibleHeight) / 2F,
            width, height, visibleWidth, visibleHeight, photo.width(), photo.height(), Palette.fade(Palette.WHITE, opacity()));
    }

    public static float opacity() {
        return photo == null ? 0 : Math.clamp((Util.getMillis() - photoSince) / (float) FADE_IN_MILLIS, 0, 1);
    }

    /** The name of the place in the photo. */
    public static Component caption() {
        return Component.translatable("lullvane.place." + PLACES.get(place));
    }

    private static void startTrip() {
        place = (place + 1) % PLACES.size();
        photo = null;
        Identifier file = LullvaneClient.id("textures/gui/place/" + PLACES.get(place) + ".jpg");
        PhotoTexture.read(file).whenComplete((texture, error) -> {
            if (error == null) {
                // Takes the place of the last photo
                Minecraft.getInstance().getTextureManager().registerProvider(TEXTURE, texture.provider());
                if (shown != null) {
                    shown.close();
                }
                shown = texture;
                photo = texture;
                photoSince = Util.getMillis();
            } else {
                LullvaneClient.LOGGER.error("Could not read {}", file, error);
            }
        });
    }
}
