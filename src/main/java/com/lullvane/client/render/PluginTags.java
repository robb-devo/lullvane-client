package com.lullvane.client.render;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/** The tags a server's plugins put on an item. */
final class PluginTags {
    private static final String KEY = "PublicBukkitValues";

    private PluginTags() {
    }

    /** Empty for an item without any. */
    static CompoundTag of(ItemStack item) {
        CustomData data = item.get(DataComponents.CUSTOM_DATA);
        return data != null && data.contains(KEY) ? data.copyTag().getCompound(KEY) : new CompoundTag();
    }
}
