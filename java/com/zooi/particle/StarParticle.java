package com.zooi.wkartifacts.particle;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import org.jetbrains.annotations.NotNull;
/** A small spinning star. Its color is picked at random from a Delta-like palette. */
public class StarParticle extends TextureSheetParticle {
    private static final int[] PALETTE = {
            0x4FFFD3, // Delta teal
            0x87E0C8, // mint
            0x66D8B8, // sea green
            0xCDFFF1, // ice
            0x5ED6FF, // sky blue
            0x9AFFE8, // pale aqua
            0xFFFFFF  // white
    };
    private final float spin;
    public StarParticle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites) {
        super(level, x, y, z);
        this.xd = vx;
        this.yd = vy;
        this.zd = vz;
        this.lifetime = 12 + this.random.nextInt(10);
        this.quadSize = 0.07f + this.random.nextFloat() * 0.09f;
        this.hasPhysics = false;
        this.gravity = 0.0f;
        int c = PALETTE[this.random.nextInt(PALETTE.length)];
        this.rCol = ((c >> 16) & 0xFF) / 255.0f;
        this.gCol = ((c >> 8) & 0xFF) / 255.0f;
        this.bCol = (c & 0xFF) / 255.0f;
        this.roll = this.oRoll = this.random.nextFloat() * 6.28f;
        this.spin = (this.random.nextFloat() - 0.5f) * 0.5f;
        this.pickSprite(sprites);
    }
    @Override
    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        if (this.age++ >= this.lifetime) {
            this.remove();
            return;
        }
        this.move(this.xd, this.yd, this.zd);
        this.xd *= 0.9D;
        this.yd *= 0.9D;
        this.zd *= 0.9D;
        this.oRoll = this.roll;
        this.roll += this.spin;
        float p = (float) this.age / this.lifetime;
        this.alpha = 1.0f - p * p;
        this.quadSize *= 0.96f;
    }
    @Override
    public @NotNull ParticleRenderType getRenderType() {
        return GlowParticleRenderType.INSTANCE;
    }
    @Override
    public int getLightColor(float partialTick) {
        return 15728880;
    }
    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;
        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level,double x, double y, double z,double vx, double vy, double vz) {
            return new StarParticle(level, x, y, z, vx, vy, vz, this.sprites);
        }
    }
}