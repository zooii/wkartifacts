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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** A clean glowing line between two points. The colors and behavior come from a Style. */
public class LineParticle extends TextureSheetParticle {

    /** glow2 (optional): each particle blends randomly between glow and glow2.
     *  extend: 0 = the whole line appears at once (trails, rings). 0.35 = it stretches out over the first 35% of its life. */
    public record Style(float[] glow, float[] glow2, float[] core, int lifetime, float extend, float width) {}

    public static final Style DELTA = new Style(new float[]{0.40f, 0.95f, 0.85f}, null, new float[]{0.80f, 1.00f, 0.97f}, 5, 0.35f, 0.016f);
    public static final Style RHO = new Style(new float[]{1.00f, 0.14f, 0.10f}, null, new float[]{1.00f, 0.78f, 0.72f}, 5, 0.0f, 0.02f);
    public static final Style THETA = new Style(new float[]{0.55f, 0.50f, 0.95f}, null, new float[]{0.86f, 0.84f, 1.00f}, 5, 0.35f, 0.016f);
    public static final Style WHITE = new Style(new float[]{0.80f, 0.82f, 0.90f}, null, new float[]{1.00f, 1.00f, 1.00f}, 5, 0.0f, 0.016f);
    public static final Style PINK = new Style(new float[]{1.00f, 0.32f, 0.43f}, null, new float[]{1.00f, 0.64f, 0.68f}, 5, 0.0f, 0.028f);
    public static final Style DELTA_BLEND = new Style(new float[]{0.40f, 0.95f, 0.85f}, new float[]{0.40f, 0.50f, 1.00f}, new float[]{0.80f, 1.00f, 0.97f}, 5, 0.0f, 0.016f);

    private static final float GLOW_WIDTH_MULT = 3.2f;

    private final Vec3 start;
    private Vec3 end;
    @Nullable
    private final Entity owner;
    private final Vec3 endOffset;
    private final Style style;
    private final float mix;

    private LineParticle(ClientLevel level, Vec3 start, Vec3 end, @Nullable Entity owner, Vec3 endOffset,
                         Style style, int lifetime, SpriteSet sprites) {
        super(level, start.x, start.y, start.z);
        this.start = start;
        this.end = end;
        this.owner = owner;
        this.endOffset = endOffset;
        this.style = style;
        this.mix = this.random.nextFloat();
        this.lifetime = lifetime;
        this.hasPhysics = false;
        this.pickSprite(sprites);
        this.setBoundingBox(new AABB(start, end).inflate(4.0D));
    }

    public LineParticle(ClientLevel level, double x, double y, double z, double dx, double dy, double dz, SpriteSet sprites, Style style) {
        this(level, new Vec3(x, y, z), new Vec3(x + dx, y + dy, z + dz), null, Vec3.ZERO, style, style.lifetime(), sprites);
    }

    public LineParticle(ClientLevel level, double x, double y, double z, double dx, double dy, double dz, SpriteSet sprites) {
        this(level, x, y, z, dx, dy, dz, sprites, DELTA);
    }

    /** Entity-anchored: the start stays put and the end follows the entity. */
    public LineParticle(ClientLevel level, Vec3 start, Entity owner, Vec3 endOffset, int lifetime, SpriteSet sprites, Style style) {
        this(level, start, owner.position().add(endOffset), owner, endOffset, style, lifetime, sprites);
    }

    public LineParticle(ClientLevel level, Vec3 start, Entity owner, Vec3 endOffset, int lifetime, SpriteSet sprites) {
        this(level, start, owner, endOffset, lifetime, sprites, DELTA);
    }

    @Override
    public void tick() {
        if (this.age++ >= this.lifetime) {
            this.remove();
            return;
        }
        if (this.owner != null && this.owner.isAlive()) {
            this.end = this.owner.position().add(this.endOffset);
            this.setBoundingBox(new AABB(this.start, this.end).inflate(4.0D));
        }
    }

    @Override
    public void render(@NotNull VertexConsumer buffer, @NotNull Camera camera, float partialTicks) {
        float life = (this.age + partialTicks) / this.lifetime;
        if (life >= 1.0f) return;

        float intensity = 1.0f - (life * life);
        Vec3 cam = camera.getPosition();

        Vec3 liveEnd = (this.owner != null && this.owner.isAlive())
                ? this.owner.getPosition(partialTicks).add(this.endOffset)
                : this.end;

        float extend = this.style.extend() <= 0.0f ? 1.0f : Mth.clamp(life / this.style.extend(), 0.0f, 1.0f);
        Vec3 currentEnd = this.start.lerp(liveEnd, extend);

        Vec3 a = this.start.subtract(cam);
        Vec3 b = currentEnd.subtract(cam);
        float u0 = this.getU0(), u1 = this.getU1(), v0 = this.getV0(), v1 = this.getV1();

        float[] g = this.style.glow();
        float[] g2 = this.style.glow2();
        float gr = g2 == null ? g[0] : Mth.lerp(this.mix, g[0], g2[0]);
        float gg = g2 == null ? g[1] : Mth.lerp(this.mix, g[1], g2[1]);
        float gb = g2 == null ? g[2] : Mth.lerp(this.mix, g[2], g2[2]);
        float[] c = this.style.core();
        float w = this.style.width();

        ribbon(buffer, a, b, w * GLOW_WIDTH_MULT, gr, gg, gb, intensity * 0.55f, u0, v0, u1, v1);
        ribbon(buffer, a, b, w, c[0], c[1], c[2], intensity, u0, v0, u1, v1);
    }

    private static void ribbon(VertexConsumer buffer, Vec3 a, Vec3 b, float w,
                               float r, float g, float bl, float alpha,
                               float u0, float v0, float u1, float v1) {
        Vec3 dir = b.subtract(a);
        if (dir.lengthSqr() < 1.0E-8D) return;
        Vec3 mid = a.add(b).scale(0.5D);
        Vec3 side = dir.cross(mid);
        if (side.lengthSqr() < 1.0E-10D) return;
        side = side.normalize();

        Vec3 a1 = a.subtract(side.scale(w)), a2 = a.add(side.scale(w));
        Vec3 b1 = b.add(side.scale(w)), b2 = b.subtract(side.scale(w));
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
        private static SpriteSet cachedSprites;
        private final SpriteSet sprites;
        private final Style style;

        public Provider(SpriteSet sprites) {
            this(sprites, DELTA);
        }

        public Provider(SpriteSet sprites, Style style) {
            this.sprites = sprites;
            this.style = style;
            cachedSprites = sprites;
        }

        public static SpriteSet getSprites() {
            return cachedSprites;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level,
                                       double x, double y, double z,
                                       double dx, double dy, double dz) {
            return new LineParticle(level, x, y, z, dx, dy, dz, this.sprites, this.style);
        }
    }
}