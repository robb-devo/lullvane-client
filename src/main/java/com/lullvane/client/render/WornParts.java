package com.lullvane.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Armour parts in 3D: shoulder plates, spikes, wings. Lullvane hangs them on an unseen armour stand that rides the player who
 * wears them, and marks the item with the tag {@code lullvane:worn}. Minecraft draws a rider nearly where the body under it is;
 * here the parts get its exact turn, and its lean in the saddle.
 */
public final class WornParts {
    private static final String PLUGIN_TAGS = "PublicBukkitValues";
    private static final String WORN = "lullvane:worn";

    private WornParts() {
    }

    /** Who wears the parts on this stand. */
    public static @Nullable AbstractClientPlayer wearer(ArmorStand stand) {
        if (!stand.isMarker() || !(stand.getVehicle() instanceof AbstractClientPlayer player)) {
            return null;
        }
        CustomData data = stand.getItemBySlot(EquipmentSlot.HEAD).get(DataComponents.CUSTOM_DATA);
        return data != null && data.contains(PLUGIN_TAGS) && data.copyTag().getCompound(PLUGIN_TAGS).contains(WORN) ? player : null;
    }

    /** The way Minecraft turns this player's body in the frame it draws. */
    public static float bodyYaw(AbstractClientPlayer player, float partialTick) {
        float body = Mth.rotLerp(partialTick, player.yBodyRotO, player.yBodyRot);
        if (!(player.getVehicle() instanceof LivingEntity mount)) {
            return body;
        }
        float head = Mth.rotLerp(partialTick, player.yHeadRotO, player.yHeadRot);
        return ridingBodyYaw(Mth.rotLerp(partialTick, mount.yBodyRotO, mount.yBodyRot), head);
    }

    /** A rider looks along with the mount and turns a little further when the head looks far aside. */
    static float ridingBodyYaw(float mount, float head) {
        float aside = Mth.clamp(Mth.wrapDegrees(head - mount), -85.0F, 85.0F);
        return head - aside + (aside * aside > 2500.0F ? aside * 0.2F : 0.0F);
    }

    /** Takes the parts along when their wearer leans or rolls with a saddle. The pose has its origin at the stand's feet. */
    public static void follow(ArmorStand stand, AbstractClientPlayer wearer, PoseStack pose, float scale, float partialTick) {
        Vec3 feet = wearer.getPosition(partialTick).subtract(stand.getPosition(partialTick)).scale(1.0 / scale);
        pose.translate(feet.x, feet.y, feet.z);
        RiddenSaddle.follow(wearer, pose, scale, partialTick);
        pose.translate(-feet.x, -feet.y, -feet.z);
    }
}
