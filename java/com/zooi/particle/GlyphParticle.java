package com.zooi.wkartifacts.particle;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.*;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.NotNull;
public class GlyphParticle extends TextureSheetParticle {
    private final int ownerId;
    private float angle;
    private float relY;
    private final float radius;
    private final float spin;
    private final float rise;
    public GlyphParticle(ClientLevel level,double x,double y,double z,int ownerId,float angle,float radius,SpriteSet sprites) {
        super(level, x, y, z);
        this.ownerId = ownerId;
        this.angle = angle;
        this.radius = radius;
        Entity owner = ownerId >= 0 ? level.getEntity(ownerId) : null;
        this.relY = owner != null ? (float) (y - owner.getY()) : 0.5f;
        this.spin = (this.random.nextBoolean() ? 1.0f : -1.0f) * (0.03f + this.random.nextFloat() * 0.04f);
        this.rise = 0.008f + this.random.nextFloat() * 0.012f;
        this.lifetime = 30 + this.random.nextInt(25);
        this.quadSize = 0.09f + this.random.nextFloat() * 0.06f;
        this.hasPhysics = false;
        this.gravity = 0.0f;
        this.rCol = 1.0f;
        this.gCol = 0.12f;
        this.bCol = 0.10f;
        this.alpha = 0.0f;
        if (ownerId == -1) {
            float outwardSpeed = radius;
            this.xd = Mth.cos(angle) * outwardSpeed;
            this.yd = 0.045 + this.random.nextDouble() * 0.075;
            this.zd = Mth.sin(angle) * outwardSpeed;
        }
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
        if (this.ownerId == -1) {
            this.setPos(this.x + this.xd,this.y + this.yd,this.z + this.zd
            );
            this.xd *= 0.96;
            this.zd *= 0.96;
            this.yd *= 0.97;
        } else {
            Entity owner = this.level.getEntity(this.ownerId);
            if (owner == null) {
                this.remove();
                return;
            }
            this.angle += this.spin;
            this.relY += this.rise;
            this.setPos(owner.getX() + Mth.cos(this.angle) * this.radius,owner.getY() + this.relY,owner.getZ() + Mth.sin(this.angle) * this.radius);
        }
        // Fade in during the first 20%, out during the last 40%.
        float p = (float) this.age / this.lifetime;
        this.alpha = Math.min(1.0f, p / 0.2f) * Math.min(1.0f, (1.0f - p) / 0.4f) * 0.9f;
    }
    @Override
    public @NotNull ParticleRenderType getRenderType() {
        return GlowParticleRenderType.INSTANCE;
    }
    @Override
    public int getLightColor(float partialTick) {return 15728880;}
    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;
        public Provider(SpriteSet sprites) {this.sprites = sprites;}
        @Override
        public Particle createParticle(SimpleParticleType type,ClientLevel level,double x,double y,double z,double ownerId,double angle,double radius) {
            return new GlyphParticle(level,x, y, z,(int) ownerId,(float) angle,(float) radius,this.sprites);
        }
    }
}