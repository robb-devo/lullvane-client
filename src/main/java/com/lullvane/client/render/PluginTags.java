package com.lullvane.client.render;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/**
 * The tags a server's plugins put on an item. Lullvane uses them to say what an item is for, so that the mod never has to
 * know items by their name.
 */
final class PluginTags {
    /** Where Paper keeps them inside the item's custom data. */
    private static final String KEY = "PublicBukkitValues";

    private PluginTags() {
    }

    static boolean has(ItemStack item, String tag) {
        return of(item).contains(tag);
    }

    /** Zero for an item without the tag. */
    static float number(ItemStack item, String tag) {
        return of(item).getFloat(tag);
    }

    /**
     * The tags themselves and no copy of them: riders and armour are asked for theirs in every frame, and nothing here
     * writes to them.
     */
    @SuppressWarnings("deprecation")
    private static CompoundTag of(ItemStack item) {
        return item.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).getUnsafe().getCompound(KEY);
    }
}
