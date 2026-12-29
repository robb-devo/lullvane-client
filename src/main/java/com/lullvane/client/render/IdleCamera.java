package com.lullvane.client.render;

import com.lullvane.client.config.LullvaneConfig;
import com.lullvane.client.network.IdleCameraPayload;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Goes slowly round the player while they stand still. The server says when that is fine, because only it knows about fights;
 * the camera ends at the first key, click or turn of the mouse without asking. It only changes what is seen: the player, their aim
 * and everything the server hears stay as they are.
 *
 * <p>A place of the camera is a yaw and a pitch it looks along, and a distance from the player's eyes. Minecraft's own views are
 * of the same kind, first person with a distance of 0, so the camera leaves from whichever is on and flies back to it.
 */
public final class IdleCamera {
    private static final double NANOS = 1.0E9;
    /** Seconds until the camera is on its way round, and back in the eyes. */
    private static final double WAY_OUT = 4.0;
    private static final double WAY_BACK = 0.35;
    /** The camera rises over the head before it draws back, and comes down again. */
    private static final double RISE = 1.5;
    private static final double LIFT = 0.75;
    private static final double DRAW_BACK_AFTER = 0.5;
    /** Nearer to the eyes than this, the camera is inside the head. */
    private static final double HEAD = 0.55;
    /** The camera looks at the chest rather than the eyes, by this share of the eyes' height. */
    private static final double LOWER = 0.1;
    private static final double[] PITCHES = {14, 8, 22, 30};
    /** Kept between the camera and a wall. */
    private static final double AIR = 0.3;
    private static final double CORNER = 0.12;
    /** Blocks a second at which the camera goes nearer when something comes into the way, and back again. */
    private static final double DODGE = 1.5;
    /** From farther round than this the way back would be a blur: the view changes at once. */
    private static final double LONGEST_TURN_BACK = 90;
    private static final double MOVED = 0.05;

    /** A place of the camera, seen from the eyes. */
    private record Place(double yaw, double pitch, double distance, double lift) {
        Place towards(Place other, double part) {
            return new Place(yaw + Mth.wrapDegrees(other.yaw - yaw) * part, Mth.lerp(part, pitch, other.pitch),
                Mth.lerp(part, distance, other.distance), Mth.lerp(part, lift, other.lift));
        }

        Vec3 position(Vec3 eyes) {
            return eyes.add(0, lift, 0).subtract(Vec3.directionFromRotation((float) pitch, (float) yaw).scale(distance));
        }
    }

    /** What the camera is to do in this frame. */
    public record View(Vec3 position, float yaw, float pitch, boolean detached) {
    }

    private enum State { OFF, STARTING, ROUND, BACK }

    private static State state = State.OFF;
    private static long since;
    private static long lastFrame;
    private static OrbitPath path;
    private static double pathPitch;
    private static double lift;
    private static double free;
    private static Place from;
    private static Place last;

    private static LocalPlayer player;
    private static Entity vehicle;
    private static Vec3 stood;
    private static CameraType type;

    private IdleCamera() {
    }

    public static void register() {
        PayloadTypeRegistry.clientboundPlay().register(IdleCameraPayload.TYPE, IdleCameraPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(IdleCameraPayload.TYPE, IdleCameraPayload.CODEC);
        ClientPlayNetworking.registerGlobalReceiver(IdleCameraPayload.TYPE, (payload, context) -> {
            if (!payload.active()) {
                state = State.OFF;
            } else if (LullvaneConfig.get().idleCamera && !isOn()) {
                start(context.client());
            }
        });
        ClientTickEvents.END_CLIENT_TICK.register(minecraft -> {
            if (isOn() && !mayGoOn(minecraft)) {
                stop();
            }
        });
        ClientPlayConnectionEvents.DISCONNECT.register((listener, minecraft) -> {
            state = State.OFF;
            player = null;
            vehicle = null;
        });
    }

    /** The camera is out: nothing lies over the picture. */
    public static boolean isOn() {
        return state == State.STARTING || state == State.ROUND;
    }

    /** The view is not the one from the player's eyes, or not yet again. */
    public static boolean hidesHand() {
        return state != State.OFF;
    }

    private static void start(Minecraft minecraft) {
        player = minecraft.player;
        if (player == null) {
            return;
        }
        vehicle = player.getVehicle();
        stood = player.position();
        type = minecraft.options.getCameraType();
        // The path needs the view of the next frame
        state = State.STARTING;
        if (!mayGoOn(minecraft)) {
            stop();
        }
    }

    private static boolean mayGoOn(Minecraft minecraft) {
        return minecraft.player != null && minecraft.player == player && minecraft.getCameraEntity() == player
            && LullvaneConfig.get().idleCamera
            && (minecraft.gui.screen() == null || minecraft.gui.screen() instanceof PauseScreen)
            && minecraft.options.getCameraType() == type
            && player.isAlive() && player.hurtTime == 0 && !player.isSleeping() && !player.isUsingItem()
            && player.getVehicle() == vehicle && player.position().distanceToSqr(stood) < MOVED * MOVED;
    }

    /** At once, for something the player has to see. */
    private static void stop() {
        state = State.OFF;
        tellServer();
    }

    /** The player is back: a key, a click or the mouse. */
    public static void wake() {
        if (!isOn() || Minecraft.getInstance().gui.screen() != null) {
            return;
        }
        if (state == State.STARTING) {
            stop();
            return;
        }
        state = State.BACK;
        since = Util.getNanos();
        from = last;
        tellServer();
    }

    private static void tellServer() {
        if (ClientPlayNetworking.canSend(IdleCameraPayload.TYPE)) {
            ClientPlayNetworking.send(new IdleCameraPayload(false));
        }
    }

    /**
     * Called in every frame with the view Minecraft has chosen.
     *
     * @return null to leave it at that
     */
    @Nullable
    public static View view(Entity entity, Vec3 position, float yaw, float pitch, boolean detached, float partialTick) {
        if (state == State.OFF) {
            return null;
        }
        if (entity != player) {
            stop();
            return null;
        }
        Vec3 eyes = player.getEyePosition(partialTick);
        Place own = new Place(yaw, pitch, detached ? position.distanceTo(eyes) : 0, 0);
        if (state == State.STARTING && !findPath(eyes, own)) {
            stop();
            return null;
        }
        long now = Util.getNanos();
        double seconds = (now - since) / NANOS;
        if (state == State.BACK) {
            double part = 1 - Math.pow(1 - Math.min(1, seconds / WAY_BACK), 3);
            if (part >= 1 || Math.abs(Mth.wrapDegrees(from.yaw - own.yaw)) > LONGEST_TURN_BACK) {
                state = State.OFF;
                return null;
            }
            return show(from.towards(own, part), eyes, detached);
        }
        Place place = place(seconds);
        // Whatever has come into the way since the room was measured
        double wall = freeDistance(eyes.add(0, place.lift, 0), place.yaw, place.pitch, Math.max(OrbitPath.FAR, from.distance));
        double step = DODGE * (now - lastFrame) / NANOS;
        free = Math.min(Math.clamp(wall, free - step, free + step), wall + AIR / 2);
        lastFrame = now;
        last = new Place(place.yaw, place.pitch, Math.min(place.distance, free), place.lift);
        return show(last, eyes, detached);
    }

    private static View show(Place place, Vec3 eyes, boolean detached) {
        Vec3 position = place.position(eyes);
        return new View(position, (float) place.yaw, (float) place.pitch, detached || position.distanceTo(eyes) > HEAD);
    }

    private static Place place(double seconds) {
        double out = OrbitPath.ease((seconds - DRAW_BACK_AFTER) / (WAY_OUT - DRAW_BACK_AFTER));
        double yaw = path.yaw(seconds);
        // Where the camera cannot begin behind the player, it goes round to where it can on the way out
        double detour = Mth.wrapDegrees(from.yaw - path.yaw(0)) * (1 - out);
        double up = lift * OrbitPath.ease(seconds / RISE) * (1 - OrbitPath.ease((seconds - RISE) / (WAY_OUT - RISE)));
        return new Place(yaw + detour, Mth.lerp(out, from.pitch, pathPitch), Mth.lerp(out, from.distance, path.distance(yaw)),
            up - LOWER * player.getEyeHeight() * out);
    }

    private static boolean findPath(Vec3 eyes, Place own) {
        Vec3 middle = eyes.add(0, -LOWER * player.getEyeHeight(), 0);
        for (double tilt : PITCHES) {
            double[] room = new double[OrbitPath.RAYS];
            for (int i = 0; i < room.length; i++) {
                room[i] = freeDistance(middle, i * 360.0 / room.length, tilt, OrbitPath.FAR);
            }
            path = OrbitPath.find(room, own.yaw);
            if (path != null) {
                pathPitch = tilt;
                // Straight up, which is the way a camera looking straight down draws back
                lift = own.distance > HEAD ? 0 : freeDistance(eyes, 0, 90, LIFT);
                from = own;
                last = own;
                free = Math.max(OrbitPath.FAR, own.distance);
                since = Util.getNanos();
                lastFrame = since;
                state = State.ROUND;
                return true;
            }
        }
        return false;
    }

    /** How far a camera that looks along this way can draw back from a point. */
    private static double freeDistance(Vec3 point, double yaw, double pitch, double most) {
        Vec3 back = Vec3.directionFromRotation((float) pitch, (float) yaw).scale(-(most + AIR));
        double nearest = most;
        for (int i = 0; i < 8; i++) {
            Vec3 corner = point.add((i & 1) == 0 ? CORNER : -CORNER, (i & 2) == 0 ? CORNER : -CORNER, (i & 4) == 0 ? CORNER : -CORNER);
            HitResult hit = player.level().clip(new ClipContext(corner, corner.add(back), ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, player));
            if (hit.getType() != HitResult.Type.MISS) {
                nearest = Math.min(nearest, hit.getLocation().distanceTo(corner) - AIR);
            }
        }
        return Math.max(0, nearest);
    }
}
