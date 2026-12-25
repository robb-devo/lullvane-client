package com.lullvane.client.render;

import com.lullvane.client.config.LullvaneConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Slows the mouse down while a weapon with sights is held to the eye, as Minecraft does for a spyglass. Lullvane marks such a
 * weapon with the tag {@code lullvane:zoom}, which says how many times nearer the world looks.
 */
public final class AimedWeapon {
    private static final String ZOOM = "lullvane:zoom";

    /** The item looked at last: the mouse asks many times a second. */
    @Nullable
    private static ItemStack lastItem;
    private static float lastZoom = 1.0F;

    private AimedWeapon() {
    }

    /** What the mouse's way is multiplied with. */
    public static double mouseSpeed(Minecraft minecraft) {
        if (minecraft.player == null || !LullvaneConfig.get().aimMouse) {
            return 1.0;
        }
        ItemStack item = minecraft.player.getMainHandItem();
        if (item != lastItem) {
            lastItem = item;
            lastZoom = PluginTags.of(item).getFloat(ZOOM);
        }
        return mouseSpeed(lastZoom, minecraft.options.fovEffectScale().get().floatValue());
    }

    /** Whoever turns Minecraft's FOV effects down sees less of the zoom, and the mouse goes along with that. */
    static float mouseSpeed(float zoom, float fovEffects) {
        return zoom <= 1.0F ? 1.0F : Mth.lerp(fovEffects, 1.0F, 1.0F / zoom);
    }
}
