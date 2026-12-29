package com.lullvane.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Transformation;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

/**
 * Keeps riders in the saddle of a mount that is drawn with displays. Minecraft draws every passenger upright, even while the
 * mount leans, climbs or rolls over. On Lullvane the display with the saddle carries the tag {@code lullvane:saddle} on its
 * item, and whoever sits on the same vehicle is drawn the way that display moves and turns.
 */
public final class RiddenSaddle {
    private static final String SADDLE = "lullvane:saddle";

    private RiddenSaddle() {
    }

    /**
     * How a rider sits in one frame.
     *
     * @param seat  from the rider's feet to where the saddle turns
     * @param moved how far the saddle has moved from there
     * @param tilt  how far it leans, climbs or rolls
     */
    public record Seat(Vec3 seat, Vector3fc moved, Quaternionfc tilt) {
        /** Moves and turns a rider with the saddle. The pose is still level and has its origin at the rider's feet. */
        public void apply(PoseStack pose, float scale) {
            Vec3 seat = this.seat.scale(1.0 / scale);
            pose.translate(seat.x + moved.x() / scale, seat.y + moved.y() / scale, seat.z + moved.z() / scale);
            pose.rotate(tilt);
            pose.translate(-seat.x, -seat.y, -seat.z);
        }
    }

    /** Null for whoever sits in no saddle of ours. */
    @Nullable
    public static Seat seat(Entity rider, float partialTick) {
        Display.ItemDisplay saddle = under(rider);
        Transformation transformation = saddle == null ? null : transformation(saddle, partialTick);
        return transformation == null ? null : new Seat(saddle.position().subtract(rider.position()),
            new Vector3f(transformation.translation()), tilt(transformation.leftRotation()));
    }

    /** How far the view of this rider is tilted right now, in radians for the camera. */
    public static float viewRoll(Entity rider, float partialTick) {
        Display.ItemDisplay saddle = under(rider);
        Transformation transformation = saddle == null ? null : transformation(saddle, partialTick);
        return transformation == null ? 0.0F : viewRoll(transformation.leftRotation());
    }

    /** The turn of a saddle without its heading: the rider's own body already looks that way. */
    static Quaternionf tilt(Quaternionfc saddle) {
        return new Quaternionf(saddle).rotateY(-angles(saddle).y);
    }

    /**
     * A roll takes the view all the way round, while the lean of a turn leaves it almost level: 30 degrees of the saddle are
     * one of the view, 180 are 180.
     */
    static float viewRoll(Quaternionfc saddle) {
        float roll = angles(saddle).z;
        return (float) Math.sin(roll) - roll;
    }

    /** Pitch, heading and roll, as x, y and z. */
    private static Vector3f angles(Quaternionfc rotation) {
        return rotation.getEulerAnglesYXZ(new Vector3f());
    }

    private static Display.@Nullable ItemDisplay under(Entity rider) {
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
        return state != null && PluginTags.has(state.itemStack(), SADDLE);
    }

    @Nullable
    private static Transformation transformation(Display display, float partialTick) {
        Display.RenderState state = display.renderState();
        return state == null ? null : state.transformation().get(display.calculateInterpolationProgress(partialTick));
    }
}
