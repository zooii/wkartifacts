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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
public class FractureBeaconParticle extends TextureSheetParticle {
    private static final int LIFETIME = 10;
    private final float scale;
    private FractureBeaconParticle(ClientLevel level,double x, double y, double z,float scale,SpriteSet sprites) {
        super(level, x, y, z);
        this.scale = Mth.clamp(scale, 0.7f, 1.4f);
        this.lifetime = LIFETIME;
        this.hasPhysics = false;
        this.pickSprite(sprites);
        // Large enough to prevent premature particle culling.
        double radius = 2.2 * this.scale;
        this.setBoundingBox(new AABB(
                x - radius, y - radius - 1.8, z - radius,
                x + radius, y + radius + 1.8, z + radius
        ));
    }
    @Override
    public void tick() {
        if (++this.age >= this.lifetime) {this.remove();}
    }
    @Override
    public void render(@NotNull VertexConsumer buffer,@NotNull Camera camera,float partialTicks) {
        float t = this.age + partialTicks;
        float fade = Mth.clamp(Math.min(t / 2.0f, (LIFETIME - t) / 2.0f), 0.0f, 1.0f);
        if (fade <= 0) return;
        float s = this.scale;
        float time = t;
        Vec3 cam = camera.getPosition();
        Vec3 center = new Vec3(this.x, this.y, this.z).subtract(cam);
        float u0 = this.getU0();
        float u1 = this.getU1();
        float v0 = this.getV0();
        float v1 = this.getV1();
        // CENTRAL CORE
        billboard(buffer, camera, center, 0.85f * s, 1.0f, 0.025f, 0.015f, fade * 0.24f, u0, u1, v0, v1);
        billboard(buffer, camera, center, 0.42f * s, 1.0f, 0.12f, 0.08f, fade * 0.75f, u0, u1, v0, v1);
        billboard(buffer, camera, center, 0.18f * s, 1.0f, 0.85f, 0.75f, fade, u0, u1, v0, v1);
        // HORIZONTAL ACCRETION RING
        drawRing(buffer, center, new Vec3(1, 0, 0), new Vec3(0, 0, 1), 1.15f * s, 0.55f * s, time * 0.105f, 0.045f * s, 48, fade * 0.85f, u0, u1, v0, v1);
        // TILTED SECOND RING
        float tilt = 0.85f;
        drawRing(buffer, center, new Vec3((float) Math.cos(tilt), (float) Math.sin(tilt), 0), new Vec3(0, 0, 1), 1.35f * s, 0.48f * s, -time * 0.075f, 0.035f * s, 48, fade * 0.65f, u0, u1, v0, v1);
        // THREE INWARD SPIRAL STREAMS
        for (int strand = 0; strand < 3; strand++) {
            Vec3 previous = null;
            for (int i = 0; i <= 28; i++) {
                float progress = i / 28.0f;
                float angle = progress * 7.0f + time * 0.12f + strand * (Mth.TWO_PI / 3.0f);
                float radius = Mth.lerp(progress, 1.35f, 0.12f) * s;
                float px = (float) Math.cos(angle) * radius;
                float pz = (float) Math.sin(angle) * radius;
                float py = (float) Math.sin(angle * 1.5f + time * 0.08f) * 0.48f * s;
                Vec3 current = center.add(px, py, pz);
                if (previous != null) {
                    float brightness = 0.45f + progress * 0.55f;
                    ribbon(buffer, previous, current, 0.035f * s, 1.0f, brightness * 0.16f, brightness * 0.12f, fade * 0.85f, u0, u1, v0, v1);
                }
                previous = current;
            }
        }
        // VERTICAL ENERGY COLUMN / FLOATING SPARKS
        for (int i = 0; i < 11; i++) {
            float phase = i * 1.73f + time * 0.16f;
            float height = ((i / 10.0f) - 0.5f) * 3.2f * s;
            float radius = (0.12f + 0.08f * (float) Math.sin(phase)) * s;
            float px = (float) Math.cos(phase) * radius;
            float pz = (float) Math.sin(phase) * radius;
            float alpha = fade * (0.25f + 0.25f * (float) Math.sin(phase * 2.0f));
            Vec3 spark = center.add(px, height, pz);
            billboard(buffer, camera, spark, 0.075f * s, 1.0f, 0.12f, 0.08f, alpha, u0, u1, v0, v1);
        }
    }
    // GEOMETRY HELPERS
    private static void drawRing(VertexConsumer buffer,Vec3 center,Vec3 axisA,Vec3 axisB,float radiusA,float radiusB, float rotation,float width,int segments, float alpha, float u0, float u1,float v0, float v1 ) {
        Vec3 previous = null;
        for (int i = 0; i <= segments; i++) {
            float angle = (i / (float)segments) * Mth.TWO_PI + rotation;
            Vec3 current = center.add(axisA.scale(Math.cos(angle) * radiusA)).add(axisB.scale(Math.sin(angle) * radiusB));
            if (previous != null) {
                ribbon(buffer, previous, current,width,1.0f, 0.12f, 0.07f,alpha,u0, u1, v0, v1);
            }
            previous = current;
        }
    }
    static void ribbon(VertexConsumer buffer,Vec3 a, Vec3 b,float width, float r, float g, float bl,float alpha,float u0, float u1, float v0, float v1) {
        Vec3 dir = b.subtract(a);
        if (dir.lengthSqr() < 1.0E-8) return;
        Vec3 mid = a.add(b).scale(0.5);
        Vec3 side = dir.cross(mid);
        if (side.lengthSqr() < 1.0E-10) return;
        side = side.normalize();
        Vec3 a1 = a.subtract(side.scale(width));
        Vec3 a2 = a.add(side.scale(width));
        Vec3 b1 = b.add(side.scale(width));
        Vec3 b2 = b.subtract(side.scale(width));
        int light = 15728880;
        buffer.vertex(a1.x, a1.y, a1.z).uv(u0, v0).color(r, g, bl, alpha).uv2(light).endVertex();
        buffer.vertex(a2.x, a2.y, a2.z).uv(u1, v0).color(r, g, bl, alpha).uv2(light).endVertex();
        buffer.vertex(b1.x, b1.y, b1.z).uv(u1, v1).color(r, g, bl, alpha).uv2(light).endVertex();
        buffer.vertex(b2.x, b2.y, b2.z).uv(u0, v1).color(r, g, bl, alpha).uv2(light).endVertex();
    }

    static void billboard(VertexConsumer buffer,Camera camera,Vec3 center,float size,float r, float g, float b,float alpha,float u0, float u1,float v0, float v1) {
        Vec3 right = new Vec3(camera.getLeftVector().x(),camera.getLeftVector().y(),camera.getLeftVector().z()).scale(size);
        Vec3 up = new Vec3(camera.getUpVector().x(),camera.getUpVector().y(),camera.getUpVector().z()).scale(size);
        Vec3 a = center.subtract(right).subtract(up);
        Vec3 b1 = center.subtract(right).add(up);
        Vec3 c = center.add(right).add(up);
        Vec3 d = center.add(right).subtract(up);
        int light = 15728880;
        buffer.vertex(a.x, a.y, a.z).uv(u0, v1).color(r, g, b, alpha).uv2(light).endVertex();
        buffer.vertex(b1.x, b1.y, b1.z).uv(u0, v0).color(r, g, b, alpha).uv2(light).endVertex();
        buffer.vertex(c.x, c.y, c.z).uv(u1, v0).color(r, g, b, alpha).uv2(light).endVertex();
        buffer.vertex(d.x, d.y, d.z).uv(u1, v1).color(r, g, b, alpha).uv2(light).endVertex();
    }
    @Override
    public @NotNull ParticleRenderType getRenderType() {
        return GlowParticleRenderType.INSTANCE;
    }
    @Override
    public int getLightColor(float partialTick) {
        return 15728880;
    }
    // PROVIDER
    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;
        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }
        @Override
        public Particle createParticle(SimpleParticleType type,ClientLevel level, double x, double y, double z, double dx, double dy, double dz) {
            return new FractureBeaconParticle(level, x, y, z,(float)dx,this.sprites);
        }
    }
}