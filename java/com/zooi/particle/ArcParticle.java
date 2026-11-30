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
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
public class ArcParticle extends TextureSheetParticle {
    private static class Strand {
        final List<Vec3> points = new ArrayList<>();
        final float width;       // 1 = main bolt, smaller = fork
        final boolean taperToTip; // forks thin out toward their end
        Strand(float width, boolean taperToTip) {
            this.width = width;
            this.taperToTip = taperToTip;
        }
    }
    private final Vec3 start;
    private final Vec3 end;
    private final float length;
    private final float[] tint;
    private final List<Strand> strands = new ArrayList<>();
    public ArcParticle(ClientLevel level, double x, double y, double z, double dx, double dy, double dz, SpriteSet sprites) {
        super(level, x, y, z);
        this.start = new Vec3(x, y, z);
        this.end = new Vec3(x + dx, y + dy, z + dz);
        this.length = (float) this.start.distanceTo(this.end);
        this.tint = PeripheryTint.nearest(level, x, y, z);
        this.lifetime = 4 + this.random.nextInt(4);
        this.hasPhysics = false;
        this.pickSprite(sprites);
        this.setBoundingBox(new AABB(this.start, this.end).inflate(2.0D));
        this.rebuild();
    }
    private Vec3 randomUnit() {
        Vec3 v;
        do {
            v = new Vec3(this.random.nextDouble() * 2.0D - 1.0D, this.random.nextDouble() * 2.0D - 1.0D, this.random.nextDouble() * 2.0D - 1.0D);
        } while (v.lengthSqr() < 0.01D || v.lengthSqr() > 1.0D);
        return v.normalize();
    }
    private void rebuild() {
        this.strands.clear();
        Vec3 dir = this.end.subtract(this.start);
        double len = dir.length();
        if (len < 0.05D) return;
        Vec3 axis = dir.scale(1.0D / len);
        Vec3 ref = Math.abs(axis.y) > 0.9D ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 side1 = axis.cross(ref).normalize();
        Vec3 side2 = axis.cross(side1);
        int segs = Mth.clamp((int) (len / 0.45D), 3, 30);
        double segLen = len / segs;
        double amplitude = segLen * 0.75D; // proportional to segment size = sharp angles, even on long bolts
        Strand main = new Strand(1.0f, false);
        main.points.add(this.start);
        for (int i = 1; i < segs; i++) {
            double t = i / (double) segs;
            double calm = Math.min(1.0D, Math.min(t, 1.0D - t) * 4.0D); // ends stay put
            double angle = this.random.nextDouble() * Math.PI * 2.0D;
            double r = amplitude * (0.35D + this.random.nextDouble() * 0.65D) * calm;
            Vec3 offset = side1.scale(Math.cos(angle) * r).add(side2.scale(Math.sin(angle) * r));
            main.points.add(this.start.add(dir.scale(t)).add(offset));
        }
        main.points.add(this.end);
        this.strands.add(main);
        for (int i = 1; i < main.points.size() - 1; i++) {
            if (this.random.nextFloat() > 0.28f) continue;
            Vec3 p = main.points.get(i);
            Vec3 branchDir = axis.scale(0.4D + this.random.nextDouble() * 0.6D).add(this.randomUnit().scale(0.9D)).normalize();
            Strand fork = new Strand(0.5f, true);
            fork.points.add(p);
            Vec3 cur = p;
            int forkSegs = 2 + this.random.nextInt(3);
            double forkLen = segLen * (0.6D + this.random.nextDouble() * 0.7D);
            for (int j = 0; j < forkSegs; j++) {
                branchDir = branchDir.add(this.randomUnit().scale(0.7D)).normalize();
                cur = cur.add(branchDir.scale(forkLen));
                fork.points.add(cur);
            }
            this.strands.add(fork);
        }
    }
    @Override
    public void tick() {
        if (this.age++ >= this.lifetime) {
            this.remove();
            return;
        }
        this.rebuild();
    }
    @Override
    public void render(@NotNull VertexConsumer buffer, @NotNull Camera camera, float partialTicks) {
        float life = (this.age + partialTicks) / this.lifetime;
        if (life >= 1.0f) return;
        float intensity = Mth.clamp((1.0f - life * life) * (0.55f + 0.45f * this.random.nextFloat()), 0.0f, 1.0f);
        float base = Mth.clamp(0.022f + this.length * 0.003f, 0.022f, 0.06f);
        Vec3 cam = camera.getPosition();
        float u0 = this.getU0(), u1 = this.getU1(), v0 = this.getV0(), v1 = this.getV1();
        for (Strand s : this.strands) {
            int n = s.points.size() - 1;
            for (int i = 0; i < n; i++) {
                Vec3 a = s.points.get(i).subtract(cam);
                Vec3 b = s.points.get(i + 1).subtract(cam);
                float ta = i / (float) n;
                float tb = (i + 1) / (float) n;
                float wa = base * s.width * taper(s, ta);
                float wb = base * s.width * taper(s, tb);
                ribbon(buffer, a, b, wa * 3.4f, wb * 3.4f, this.tint[0], this.tint[1], this.tint[2], intensity * 0.45f, u0, v0, u1, v1);
                ribbon(buffer, a, b, wa, wb, 1.0f, 1.0f, 1.0f, intensity, u0, v0, u1, v1);
            }
        }
        float flashSize = Mth.clamp(0.10f + this.length * 0.012f, 0.12f, 0.35f) * (0.6f + 0.4f * intensity);
        float cx = (float) (this.start.x - cam.x);
        float cy = (float) (this.start.y - cam.y);
        float cz = (float) (this.start.z - cam.z);
        Vector3f left = camera.getLeftVector();
        Vector3f up = camera.getUpVector();
        //billboard(buffer, cx, cy, cz, left, up, flashSize * 2.4f, this.tint[0], this.tint[1], this.tint[2], intensity * 0.5f, u0, v0, u1, v1);
        //billboard(buffer, cx, cy, cz, left, up, flashSize, 1.0f, 1.0f, 1.0f, intensity, u0, v0, u1, v1);
    }
    private static float taper(Strand s, float t) {
        return s.taperToTip ? (1.0f - 0.85f * t) : (0.6f + 0.4f * Mth.sin(Mth.PI * t));
    }
    private static void billboard(VertexConsumer buffer, float cx, float cy, float cz, Vector3f left, Vector3f up, float size,
                                  float r, float g, float b, float a, float u0, float v0, float u1, float v1) {
        int light = 15728880;
        float lx = left.x() * size, ly = left.y() * size, lz = left.z() * size;
        float ux = up.x() * size, uy = up.y() * size, uz = up.z() * size;

        buffer.vertex(cx + lx + ux, cy + ly + uy, cz + lz + uz).uv(u0, v0).color(r, g, b, a).uv2(light).endVertex();
        buffer.vertex(cx + lx - ux, cy + ly - uy, cz + lz - uz).uv(u0, v1).color(r, g, b, a).uv2(light).endVertex();
        buffer.vertex(cx - lx - ux, cy - ly - uy, cz - lz - uz).uv(u1, v1).color(r, g, b, a).uv2(light).endVertex();
        buffer.vertex(cx - lx + ux, cy - ly + uy, cz - lz + uz).uv(u1, v0).color(r, g, b, a).uv2(light).endVertex();
    }
    private static void ribbon(VertexConsumer buffer, Vec3 a, Vec3 b, float wa, float wb,float r, float g, float bl, float alpha,float u0, float v0, float u1, float v1) {
        Vec3 dir = b.subtract(a);
        Vec3 mid = a.add(b).scale(0.5D);
        Vec3 side = dir.cross(mid);
        if (side.lengthSqr() < 1.0E-10D) return;
        side = side.normalize();
        Vec3 a1 = a.subtract(side.scale(wa)), a2 = a.add(side.scale(wa));
        Vec3 b1 = b.add(side.scale(wb)), b2 = b.subtract(side.scale(wb));
        int light = 15728880;
        buffer.vertex(a1.x, a1.y, a1.z).uv(u0, v0).color(r, g, bl, alpha).uv2(light).endVertex();
        buffer.vertex(a2.x, a2.y, a2.z).uv(u1, v0).color(r, g, bl, alpha).uv2(light).endVertex();
        buffer.vertex(b1.x, b1.y, b1.z).uv(u1, v1).color(r, g, bl, alpha).uv2(light).endVertex();
        buffer.vertex(b2.x, b2.y, b2.z).uv(u0, v1).color(r, g, bl, alpha).uv2(light).endVertex();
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
        public Particle createParticle(SimpleParticleType type, ClientLevel level,double x, double y, double z,double dx, double dy, double dz) {
            return new ArcParticle(level, x, y, z, dx, dy, dz, this.sprites);
        }
    }
}
