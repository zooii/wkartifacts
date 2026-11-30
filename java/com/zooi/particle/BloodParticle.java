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
public class BloodParticle extends TextureSheetParticle {
    // How fast the blood flies out. Raise for a bigger splatter.
    private static final double VELOCITY_SCALE = 0.65D;
    // Speed (blocks per tick) at which the streak reaches its maximum stretch.
    private static final float FULL_SPEED = 0.25f;
    // Below this speed the particle shrinks to nothing (it vanishes when it stops).
    private static final float VANISH_SPEED = 0.03f;
    // Length of the streak: slow = MIN_LENGTH, fast = MAX_LENGTH (multiples of the particle size).
    private static final float MIN_LENGTH = 0.6f;
    private static final float MAX_LENGTH = 3.0f;
    // Thickness of the streak: slow = MIN_WIDTH, fast = 1.0 (multiple of the particle size).
    private static final float MIN_WIDTH = 0.4f;
    private final SpriteSet sprites;
    private float lastAngle = 0.0f;
    public BloodParticle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites) {
        super(level, x, y, z, vx, vy, vz);
        this.sprites = sprites;
        this.xd = vx * VELOCITY_SCALE;
        this.yd = vy * VELOCITY_SCALE;
        this.zd = vz * VELOCITY_SCALE;
        this.lifetime = 30 + this.random.nextInt(7);
        this.quadSize = 0.05f + this.random.nextFloat() * 0.09f;
        this.gravity = 1.2f;
        this.rCol = 0.45f + this.random.nextFloat() * 0.15f;
        this.gCol = 0.01f;
        this.bCol = 0.015f;
        this.hasPhysics = true;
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
        this.yd -= 0.04D * this.gravity;
        this.move(this.xd, this.yd, this.zd);
//        this.xd *= 0.96D;
//        this.zd *= 0.96D;
//        this.yd *= 0.98D;
        if (this.onGround) {
            this.yd = 0.0D;
            this.xd *= 0.6D;
            this.zd *= 0.6D;
        }
        float progress = (float) this.age / this.lifetime;
        if (progress > 0.65f) {
            this.quadSize *= 0.94f;
        }
        this.setSpriteFromAge(this.sprites);
    }
    @Override
    public void render(@NotNull VertexConsumer buffer, @NotNull Camera camera, float partialTicks) {
        // --- 1. Which way is it moving on screen? ---
        Vector3f left = camera.getLeftVector();
        Vector3f up = camera.getUpVector();
        float screenX = -(float) (this.xd * left.x() + this.yd * left.y() + this.zd * left.z());
        float screenY = (float) (this.xd * up.x() + this.yd * up.y() + this.zd * up.z());
        if (screenX * screenX + screenY * screenY > 1.0E-6f) {
            this.lastAngle = (float) -Math.atan2(screenY, screenX);
        }
        // --- 2. How fast is it moving? ---
        float speed = (float) Math.sqrt(this.xd * this.xd + this.yd * this.yd + this.zd * this.zd);
        float fast = Mth.clamp(speed / FULL_SPEED, 0.0f, 1.0f);      // 0 = slow, 1 = full speed
        float vanish = Mth.clamp(speed / VANISH_SPEED, 0.0f, 1.0f);  // 0 = stopped, 1 = clearly moving
        float size = this.getQuadSize(partialTicks);
        float halfLength = size * Mth.lerp(fast, MIN_LENGTH, MAX_LENGTH) * vanish;
        float halfWidth = size * Mth.lerp(fast, MIN_WIDTH, 1.0f) * vanish;
        if (halfLength <= 0.0f || halfWidth <= 0.0f) return;
        // --- 3. Build the rotated, stretched rectangle ---
        Vec3 camPos = camera.getPosition();
        float px = (float) (Mth.lerp(partialTicks, this.xo, this.x) - camPos.x());
        float py = (float) (Mth.lerp(partialTicks, this.yo, this.y) - camPos.y());
        float pz = (float) (Mth.lerp(partialTicks, this.zo, this.z) - camPos.z());
        Quaternionf rotation = new Quaternionf(camera.rotation());
        rotation.rotateZ(this.lastAngle);
        Vector3f[] corners = new Vector3f[]{
                new Vector3f(-halfLength, -halfWidth, 0.0f),
                new Vector3f(-halfLength, halfWidth, 0.0f),
                new Vector3f(halfLength, halfWidth, 0.0f),
                new Vector3f(halfLength, -halfWidth, 0.0f)
        };
        for (Vector3f corner : corners) {
            corner.rotate(rotation);
            corner.add(px, py, pz);
        }
        float u0 = this.getU0();
        float u1 = this.getU1();
        float v0 = this.getV0();
        float v1 = this.getV1();
        int light = this.getLightColor(partialTicks);
        buffer.vertex(corners[0].x(), corners[0].y(), corners[0].z()).uv(u1, v1).color(this.rCol, this.gCol, this.bCol, this.alpha).uv2(light).endVertex();
        buffer.vertex(corners[1].x(), corners[1].y(), corners[1].z()).uv(u1, v0).color(this.rCol, this.gCol, this.bCol, this.alpha).uv2(light).endVertex();
        buffer.vertex(corners[2].x(), corners[2].y(), corners[2].z()).uv(u0, v0).color(this.rCol, this.gCol, this.bCol, this.alpha).uv2(light).endVertex();
        buffer.vertex(corners[3].x(), corners[3].y(), corners[3].z()).uv(u0, v1).color(this.rCol, this.gCol, this.bCol, this.alpha).uv2(light).endVertex();
    }
    @Override
    public @NotNull ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_OPAQUE;
    }
    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;
        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level,double x, double y, double z,double xSpeed, double ySpeed, double zSpeed) {
            return new BloodParticle(level, x, y, z, xSpeed, ySpeed, zSpeed, this.sprites);
        }
    }
}