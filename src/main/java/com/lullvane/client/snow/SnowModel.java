package com.lullvane.client.snow;

import net.fabricmc.fabric.api.renderer.v1.model.ForwardingBakedModel;
import net.minecraft.client.resources.model.BakedModel;
import org.jetbrains.annotations.Nullable;

/** The pack's model of a block of snow, which also knows how high the snow stands in it. */
final class SnowModel extends ForwardingBakedModel {
    @Nullable
    private final SnowLook look;

    SnowModel(BakedModel model) {
        wrapped = model;
        look = SnowLook.read(model);
    }

    @Nullable
    SnowLook look() {
        return look;
    }
}
