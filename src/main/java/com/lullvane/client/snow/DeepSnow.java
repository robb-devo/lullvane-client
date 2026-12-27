package com.lullvane.client.snow;

import com.lullvane.client.config.LullvaneConfig;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelModifier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Snow that gives way. The server lays it and decides where it lies; everything here is only drawn, from what the client sees
 * anyway, and no server hears of it.
 */
public final class DeepSnow {
    private static final Walkers WALKERS = new Walkers();
    @Nullable
    private static ClientLevel level;

    private DeepSnow() {
    }

    public static void register() {
        ModelLoadingPlugin.register(context -> context.modifyModelAfterBake().register(ModelModifier.WRAP_PHASE, (model, details) ->
            model != null && details.topLevelId() != null && SnowLook.isSnow(model) ? new SnowModel(model) : model));
        ClientTickEvents.END_CLIENT_TICK.register(DeepSnow::tick);
    }

    static boolean isSnow(BlockState state) {
        return Minecraft.getInstance().getBlockRenderer().getBlockModel(state) instanceof SnowModel;
    }

    private static void tick(Minecraft minecraft) {
        if (minecraft.level != level) {
            level = minecraft.level;
            WALKERS.clear();
        }
        if (level == null || minecraft.isPaused() || !LullvaneConfig.get().deepSnow) {
            return;
        }
        Powder.newTick();
        WALKERS.tick(minecraft, level);
    }
}
