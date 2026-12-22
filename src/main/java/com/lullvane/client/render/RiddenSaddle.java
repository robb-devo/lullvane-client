package com.lullvane.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Transformation;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Keeps riders in the saddle of a mount that is drawn with displays. Minecraft draws every passenger upright, even while the
 * mount leans, climbs or rolls over. On Lullvane the display with the saddle carries the tag {@code lullvane:saddle} on its
 * item, and whoever sits on the same vehicle is drawn the way that display moves and turns.
 */
public final class RiddenSaddle {
    /** Where a server puts a plugin's tags on an item. */
    private static final String PLUGIN_TAGS = "PublicBukkitValues";
    private static final String SADDLE = "lullvane:saddle";

    private RiddenSaddle() {
    }

    /** Moves and turns a rider with the saddle. The pose is still level and has its origin at the rider's feet. */
    public static void follow(Entity rider, PoseStack pose, float scale, float partialTick) {
        Display.ItemDisplay saddle = under(rider);
        Transformation transformation = saddle == null ? null : transformation(saddle, partialTick);
        if (transformation == null) {
            return;
        }
        Vec3 seat = saddle.position().subtract(rider.position()).scale(1.0 / scale);
        Vector3f moved = transformation.getTranslation().div(scale);
        pose.translate(seat.x + moved.x, seat.y + moved.y, seat.z + moved.z);
        pose.mulPose(tilt(transformation.getLeftRotation()));
        pose.translate(-seat.x, -seat.y, -seat.z);
    }

    /** How far the view of this rider is tilted right now, in radians for the camera. */
    public static float viewRoll(Entity rider, float partialTick) {
        Display.ItemDisplay saddle = under(rider);
        Transformation transformation = saddle == null ? null : transformation(saddle, partialTick);
        return transformation == null ? 0.0F : viewRoll(transformation.getLeftRotation());
    }

    /** The turn of a saddle without its heading: the rider's own body already looks that way. */
    static Quaternionf tilt(Quaternionf saddle) {
        return new Quaternionf(saddle).rotateY(-angles(saddle).y);
    }

    /**
     * A roll takes the view all the way round, while the lean of a turn leaves it almost level: 30 degrees of the saddle are
     * one of the view, 180 are 180.
     */
    static float viewRoll(Quaternionf saddle) {
        float roll = angles(saddle).z;
        return (float) Math.sin(roll) - roll;
    }

    /** Pitch, heading and roll, as x, y and z. */
    private static Vector3f angles(Quaternionf rotation) {
        return rotation.getEulerAnglesYXZ(new Vector3f());
    }

    private static @Nullable Display.ItemDisplay under(Entity rider) {
        Entity vehicle = rider.getVehicle();
        if (vehicle != null) {
            for (Entity passenger : vehicle.getPassengers()) {
                if (passenger instanceof Display.ItemDisplay display && isSaddle(display)) {
                    return display;
                }
            }
        }
        return null;
    }

    private static boolean isSaddle(Display.ItemDisplay display) {
        Display.ItemDisplay.ItemRenderState state = display.itemRenderState();
        CustomData data = state == null ? null : state.itemStack().get(DataComponents.CUSTOM_DATA);
        return data != null && data.contains(PLUGIN_TAGS) && data.copyTag().getCompound(PLUGIN_TAGS).contains(SADDLE);
    }

    private static @Nullable Transformation transformation(Display display, float partialTick) {
        Display.RenderState state = display.renderState();
        return state == null ? null : state.transformation().get(display.calculateInterpolationProgress(partialTick));
    }
}
