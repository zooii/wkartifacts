package com.zooi.wkartifacts.particle;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.joml.Quaternionf;
import org.joml.Vector3f;
public class SparkParticle extends TextureSheetParticle {
    private static final float FULL_SPEED = 0.35f; // blocks per tick at which the streak is longest
    private static final float MIN_LENGTH = 1.0f;
    private static final float MAX_LENGTH = 5.0f;
    private final float[] tint;
    private float lastAngle = 0.0f;
    public SparkParticle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites) {
        super(level, x, y, z);
        this.xd = vx;
        this.yd = vy;
        this.zd = vz;
        this.lifetime = 10 + this.random.nextInt(11);
        this.quadSize = 0.03f + this.random.nextFloat() * 0.045f;
        this.gravity = 0.25f;
        this.hasPhysics = true;
        this.tint = PeripheryTint.nearest(level, x, y, z);
        this.pickSprite(sprites);
        this.updateColor(0.0f);
    }
    private void updateColor(float progress) {
        float cool = Mth.clamp(progress * 2.0f, 0.0f, 1.0f);
        this.rCol = Mth.lerp(cool, 1.0f, this.tint[0]);
        this.gCol = Mth.lerp(cool, 1.0f, this.tint[1]);
        this.bCol = Mth.lerp(cool, 1.0f, this.tint[2]);
        this.alpha = 1.0f - progress * progress;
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
        this.yd -= 0.04D * this.gravity;
        double fall = this.yd;
        this.move(this.xd, this.yd, this.zd);
        this.xd *= 0.95D;
        this.yd *= 0.95D;
        this.zd *= 0.95D;
        if (this.onGround) {
            if (fall < -0.04D) {
                this.yd = -fall * 0.45D; // bounce
            }
            this.xd *= 0.7D;
            this.zd *= 0.7D;
        }
        this.updateColor((float) this.age / this.lifetime);
    }
    @Override
    public void render(@NotNull VertexConsumer buffer, @NotNull Camera camera, float partialTicks) {
        Vector3f left = camera.getLeftVector();
        Vector3f up = camera.getUpVector();
        float screenX = -(float) (this.xd * left.x() + this.yd * left.y() + this.zd * left.z());
        float screenY = (float) (this.xd * up.x() + this.yd * up.y() + this.zd * up.z());
        if (screenX * screenX + screenY * screenY > 1.0E-6f) {
            this.lastAngle = (float) -Math.atan2(screenY, screenX);
        }
        float speed = (float) Math.sqrt(this.xd * this.xd + this.yd * this.yd + this.zd * this.zd);
        float fast = Mth.clamp(speed / FULL_SPEED, 0.0f, 1.0f);
        float halfLength = this.quadSize * Mth.lerp(fast, MIN_LENGTH, MAX_LENGTH);
        float halfWidth = this.quadSize * 0.6f;
        Vec3 camPos = camera.getPosition();
        float px = (float) (Mth.lerp(partialTicks, this.xo, this.x) - camPos.x());
        float py = (float) (Mth.lerp(partialTicks, this.yo, this.y) - camPos.y());
        float pz = (float) (Mth.lerp(partialTicks, this.zo, this.z) - camPos.z());
        Quaternionf rotation = new Quaternionf(camera.rotation());
        rotation.rotateZ(this.lastAngle);
        Vector3f[] c = new Vector3f[]{
                new Vector3f(-halfLength, -halfWidth, 0.0f),
                new Vector3f(-halfLength, halfWidth, 0.0f),
                new Vector3f(halfLength, halfWidth, 0.0f),
                new Vector3f(halfLength, -halfWidth, 0.0f)
        };
        for (Vector3f v : c) {
            v.rotate(rotation);
            v.add(px, py, pz);
        }
        float a = this.alpha * (0.75f + 0.25f * this.random.nextFloat()); // flicker
        float u0 = this.getU0(), u1 = this.getU1(), v0 = this.getV0(), v1 = this.getV1();
        int light = 15728880;
        buffer.vertex(c[0].x(), c[0].y(), c[0].z()).uv(u1, v1).color(this.rCol, this.gCol, this.bCol, a).uv2(light).endVertex();
        buffer.vertex(c[1].x(), c[1].y(), c[1].z()).uv(u1, v0).color(this.rCol, this.gCol, this.bCol, a).uv2(light).endVertex();
        buffer.vertex(c[2].x(), c[2].y(), c[2].z()).uv(u0, v0).color(this.rCol, this.gCol, this.bCol, a).uv2(light).endVertex();
        buffer.vertex(c[3].x(), c[3].y(), c[3].z()).uv(u0, v1).color(this.rCol, this.gCol, this.bCol, a).uv2(light).endVertex();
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
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed) {
            return new SparkParticle(level, x, y, z, xSpeed, ySpeed, zSpeed, this.sprites);
        }
    }
}