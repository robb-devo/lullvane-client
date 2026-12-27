package com.lullvane.client.snow;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.phys.Vec3;

/** A puff grows and fades while the air holds it. A crumb falls, and is gone where it came from. */
final class PowderParticle extends TextureSheetParticle {
    private final boolean puff;
    private final float size;
    private final float strength;
    private final double ground;

    PowderParticle(ClientLevel level, Vec3 from, Vec3 way, TextureAtlasSprite sprite, boolean puff, float scale) {
        super(level, from.x, from.y, from.z);
        this.puff = puff;
        setSprite(sprite);
        xd = way.x;
        yd = way.y;
        zd = way.z;
        ground = from.y - 0.1;
        hasPhysics = false;
        friction = puff ? 0.86F : 0.95F;
        gravity = puff ? 0.04F : 0.75F;
        lifetime = puff ? 10 + random.nextInt(11) : 20;
        size = scale * (puff ? 0.06F + random.nextFloat() * 0.08F : 0.025F + random.nextFloat() * 0.03F);
        strength = puff ? 0.45F + random.nextFloat() * 0.25F : 1;
        roll = puff ? random.nextInt(4) * (float) (Math.PI / 2) : 0;
        oRoll = roll;
        alpha = strength;
        quadSize = size;
    }

    @Override
    public void tick() {
        super.tick();
        if (!puff && y < ground) {
            remove();
        }
        float part = Math.min(1, (float) age / lifetime);
        alpha = puff ? strength * (1 - part * part) : 1;
    }

    @Override
    public float getQuadSize(float partialTick) {
        return puff ? size * (1 + 1.1F * Math.min(1, (age + partialTick) / lifetime)) : size;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }
}
