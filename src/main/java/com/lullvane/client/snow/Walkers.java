package com.lullvane.client.snow;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/** Watches whoever walks, lands and strikes on snow near the camera, with nothing but what every client sees of them. */
final class Walkers {
    private static final double SIGHT = 28;
    /** The most of them at once, in the order Minecraft has them. */
    private static final int MOST = 48;
    /** Farther than this in a tick is no step. */
    private static final double JUMPED = 1.5;
    /** Blocks a tick: a jump on the spot comes down with a little more than the first, a fall from three blocks with the second. */
    private static final double LANDING = 0.3;
    private static final double HARD_LANDING = 0.6;
    private static final double SLOWEST = 0.02;
    private static final double PLAYER_WIDTH = 0.6;

    /** What is remembered of one of them from tick to tick. */
    private static final class Walker {
        private Vec3 last;
        private double sinceStep;
        private double falling;
        private boolean onGround = true;
        private int swing;
        private int hurt;
        private int seen;

        private Walker(Vec3 position) {
            last = position;
        }
    }

    private final Map<Integer, Walker> walkers = new HashMap<>();
    private int now;

    void clear() {
        walkers.clear();
    }

    void tick(Minecraft minecraft, ClientLevel level) {
        now++;
        Vec3 camera = minecraft.gameRenderer.getMainCamera().getPosition();
        int count = 0;
        for (Entity entity : level.entitiesForRendering()) {
            if (count < MOST && entity instanceof LivingEntity living && leavesTracks(living) && living.distanceToSqr(camera) < SIGHT * SIGHT) {
                count++;
                follow(level, living, walkers.computeIfAbsent(living.getId(), id -> new Walker(living.position())));
            }
        }
        walkers.values().removeIf(walker -> walker.seen != now);
    }

    private static boolean leavesTracks(LivingEntity entity) {
        return !(entity instanceof ArmorStand) && !entity.isInvisible() && !entity.isSpectator() && !entity.isPassenger();
    }

    private void follow(ClientLevel level, LivingEntity entity, Walker walker) {
        walker.seen = now;
        Vec3 position = entity.position();
        Vec3 motion = position.subtract(walker.last);
        walker.last = position;
        boolean landed = entity.onGround() && !walker.onGround;
        walker.onGround = entity.onGround();
        if (motion.lengthSqr() > JUMPED * JUMPED) {
            walker.falling = 0;
            return;
        }
        double fall = walker.falling = Math.max(walker.falling, -motion.y);
        if (walker.onGround) {
            walker.falling = 0;
        }
        int swing = entity.swinging ? entity.swingTime + 1 : 0;
        boolean strikes = swing > 0 && (walker.swing == 0 || swing < walker.swing) && !entity.getMainHandItem().isEmpty();
        walker.swing = swing;
        boolean hurt = entity.hurtTime > walker.hurt;
        walker.hurt = entity.hurtTime;

        if (!walker.onGround || !isSnow(level, position)) {
            return;
        }
        double width = entity.getBbWidth();
        double weight = Math.clamp(width / PLAYER_WIDTH, 0.4, 4);
        Vec3 top = position.add(0, 0.25, 0);
        if (landed && fall > LANDING) {
            Powder.burst(level, top, fall, weight);
        } else if (hurt) {
            Powder.burst(level, top, LANDING, weight);
        }
        if (strikes) {
            Vec3 towards = Vec3.directionFromRotation(0, entity.getYRot());
            Vec3 middle = top.add(towards.scale(0.8 + width));
            if (isSnow(level, middle.subtract(0, 0.25, 0))) {
                Powder.sweep(level, middle, towards, weight);
            }
        }
        double speed = motion.horizontalDistance();
        if (speed < SLOWEST) {
            return;
        }
        walker.sinceStep += speed;
        if (walker.sinceStep >= stride(width, speed)) {
            walker.sinceStep = 0;
            Powder.step(level, top, motion, weight);
        }
    }

    /** From one footprint to the next: longer for the large and the fast. */
    static double stride(double width, double speed) {
        return 0.45 + width * 0.35 + Math.min(speed, 0.6);
    }

    private static boolean isSnow(ClientLevel level, Vec3 feet) {
        BlockPos block = BlockPos.containing(feet.x, feet.y + 0.05, feet.z);
        BlockState state = level.getBlockState(block);
        if (!state.isAir()) {
            return state.is(Blocks.SNOW) || DeepSnow.isSnow(state);
        }
        BlockState ground = level.getBlockState(block.below());
        return ground.is(Blocks.SNOW_BLOCK) || ground.is(Blocks.SNOW);
    }
}
