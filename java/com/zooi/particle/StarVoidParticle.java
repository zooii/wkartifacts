package com.zooi.wkartifacts.particle;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.*;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;
public class StarVoidParticle extends TextureSheetParticle {
    private final SpriteSet sprites;
    public StarVoidParticle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites) {
        super(level, x, y, z, vx, vy, vz);
        this.sprites = sprites;
        this.lifetime = 6;
        this.quadSize = 0.1f;
        this.gravity = 0.0f;
        this.setSpriteFromAge(sprites);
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
        float progress = (float) this.age / (float) this.lifetime;
        float maxScale = 2.5f;
        if (progress < 0.3f) {
            this.quadSize = Mth.lerp(progress / 0.3f, 0.1f, maxScale);
        } else {
            this.quadSize = Mth.lerp((progress - 0.3f) / 0.7f, maxScale, 0.0f);
        }
        this.setSpriteFromAge(this.sprites);
    }
    @Override
    public @NotNull ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }
    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;
        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed) {
            return new StarVoidParticle(level, x, y, z, xSpeed, ySpeed, zSpeed, this.sprites);
        }
    }
}