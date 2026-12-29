package com.lullvane.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Armour parts in 3D: shoulder plates, spikes, wings. Lullvane hangs them on an unseen armour stand that rides the player who
 * wears them, and marks the item with the tag {@code lullvane:worn}. Minecraft draws a rider nearly where the body under it is;
 * here the parts get its exact turn, and its lean in the saddle.
 */
public final class WornParts {
    private static final String WORN = "lullvane:worn";
    /** Minecraft's own numbers for a player on an animal, from {@code LivingEntityRenderer}. */
    private static final float MAX_HEAD_TURN = 85.0F;
    private static final float FREE_HEAD_TURN = 50.0F;
    private static final float BODY_SHARE = 0.2F;

    private WornParts() {
    }

    /** Who wears the parts on this stand. */
    @Nullable
    private static AbstractClientPlayer wearer(ArmorStand stand) {
        if (!stand.isMarker() || !(stand.getVehicle() instanceof AbstractClientPlayer player)) {
            return null;
        }
        return PluginTags.has(stand.getItemBySlot(EquipmentSlot.HEAD), WORN) ? player : null;
    }

    /** The way Minecraft turns this player's body in the frame it draws. */
    private static float bodyYaw(AbstractClientPlayer player, float partialTick) {
        float body = Mth.rotLerp(partialTick, player.yBodyRotO, player.yBodyRot);
        if (!(player.getVehicle() instanceof LivingEntity mount)) {
            return body;
        }
        float head = Mth.rotLerp(partialTick, player.yHeadRotO, player.yHeadRot);
        return ridingBodyYaw(Mth.rotLerp(partialTick, mount.yBodyRotO, mount.yBodyRot), head);
    }

    /** A rider looks along with the mount and turns a little further when the head looks far aside. */
    static float ridingBodyYaw(float mount, float head) {
        float aside = Math.clamp(Mth.wrapDegrees(head - mount), -MAX_HEAD_TURN, MAX_HEAD_TURN);
        return head - aside + (Math.abs(aside) > FREE_HEAD_TURN ? aside * BODY_SHARE : 0.0F);
    }

    /** How the parts hang on their wearer in the frame Minecraft draws, or null when this stand carries none. */
    @Nullable
    public static Hold hold(ArmorStand stand, float partialTick) {
        AbstractClientPlayer wearer = wearer(stand);
        return wearer == null ? null : new Hold(bodyYaw(wearer, partialTick),
            wearer.getPosition(partialTick).subtract(stand.getPosition(partialTick)), RiddenSaddle.seat(wearer, partialTick));
    }

    /**
     * @param bodyYaw the way the wearer's body is turned
     * @param feet    from the stand's feet to the wearer's
     * @param seat    how the wearer sits, or null when they don't
     */
    public record Hold(float bodyYaw, Vec3 feet, RiddenSaddle.@Nullable Seat seat) {
        /** Takes the parts along when their wearer leans or rolls with a saddle. The pose has its origin at the stand's feet. */
        public void apply(PoseStack pose, float scale) {
            if (seat != null) {
                Vec3 feet = this.feet.scale(1.0 / scale);
                pose.translate(feet.x, feet.y, feet.z);
                seat.apply(pose, scale);
                pose.translate(-feet.x, -feet.y, -feet.z);
            }
        }
    }
}
