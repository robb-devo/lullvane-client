package com.lullvane.client.snow;

import com.lullvane.client.LullvaneClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/** Snow in the air: a haze that hangs for a moment, and crumbs that fall back. */
final class Powder {
    private static final ResourceLocation ATLAS = ResourceLocation.withDefaultNamespace("textures/atlas/particles.png");
    private static final int PUFFS = 3;
    private static final int CRUMBS = 2;
    /** New ones in a tick, however many run and fight. They live for a second at the most. */
    private static final int BUDGET = 40;
    private static final double SKIRT = 0.35;

    private static final RandomSource RANDOM = RandomSource.create();
    private static int left;

    private Powder() {
    }

    static void newTick() {
        left = switch (Minecraft.getInstance().options.particles().get()) {
            case ALL -> BUDGET;
            case DECREASED -> BUDGET / 2;
            case MINIMAL -> 0;
        };
    }

    /**
     * What a foot throws up.
     *
     * @param motion blocks a tick
     * @param weight 1 for a player
     */
    static void step(ClientLevel level, Vec3 foot, Vec3 motion, double weight) {
        double speed = motion.horizontalDistance();
        int amount = amount(speed * 42 * weight - 2);
        for (int i = 0; i < amount; i++) {
            // Forwards, more slowly than the foot, so that it stays behind
            Vec3 way = motion.scale(0.15 + RANDOM.nextDouble() * 0.45).add(scatter(0.03 + speed * 0.12));
            add(level, foot, SKIRT * 0.4 * weight, new Vec3(way.x, 0.03 + RANDOM.nextDouble() * speed * 0.55, way.z), weight, i % 3 != 0);
        }
    }

    /** A ring that runs outwards, from something that came down. */
    static void burst(ClientLevel level, Vec3 middle, double speed, double weight) {
        int amount = amount(speed * 45 * weight);
        double turn = RANDOM.nextDouble() * Mth.TWO_PI;
        for (int i = 0; i < amount; i++) {
            double angle = turn + (i + RANDOM.nextDouble() * 0.7) * Mth.TWO_PI / amount;
            double out = speed * (0.12 + RANDOM.nextDouble() * 0.2);
            Vec3 way = new Vec3(Math.cos(angle) * out, 0.02 + speed * (0.05 + RANDOM.nextDouble() * 0.28), Math.sin(angle) * out);
            add(level, middle.add(way.x * 2, 0, way.z * 2), SKIRT * 0.5 * weight, way, weight, i % 3 != 0);
        }
    }

    /** The wind of a blow over the snow in front of whoever strikes. */
    static void sweep(ClientLevel level, Vec3 middle, Vec3 towards, double weight) {
        int amount = amount(10 * weight);
        for (int i = 0; i < amount; i++) {
            double across = RANDOM.nextDouble() * 2 - 1;
            Vec3 side = new Vec3(-towards.z, 0, towards.x).scale(across);
            Vec3 way = towards.scale(0.06 + RANDOM.nextDouble() * 0.07).add(side.scale(0.05));
            add(level, middle.add(side.scale(0.7 * weight)), 0.1, new Vec3(way.x, 0.02 + RANDOM.nextDouble() * 0.05, way.z), weight, i % 4 != 0);
        }
    }

    private static int amount(double wanted) {
        return Mth.clamp((int) (wanted + RANDOM.nextDouble()), 0, left);
    }

    private static Vec3 scatter(double most) {
        return new Vec3((RANDOM.nextDouble() * 2 - 1) * most, 0, (RANDOM.nextDouble() * 2 - 1) * most);
    }

    private static void add(ClientLevel level, Vec3 place, double around, Vec3 way, double weight, boolean puff) {
        left--;
        String name = puff ? "snow_puff_" + RANDOM.nextInt(PUFFS) : "snow_crumb_" + RANDOM.nextInt(CRUMBS);
        TextureAtlas atlas = (TextureAtlas) Minecraft.getInstance().getTextureManager().getTexture(ATLAS);
        TextureAtlasSprite sprite = atlas.getSprite(LullvaneClient.id(name));
        Vec3 from = place.add(scatter(around));
        Minecraft.getInstance().particleEngine.add(new PowderParticle(level, from, way, sprite, puff, (float) Math.sqrt(weight)));
    }
}
