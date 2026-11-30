package com.zooi.wkartifacts.particle;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.zooi.wkartifacts.entity.RemoteNodeEntity;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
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
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/** The Remote's orb: a wavy ring of static that always faces you, a hot red core and a few red spikes. */
public class RemoteNodeParticle extends TextureSheetParticle {

    private final RemoteNodeEntity owner;

    private RemoteNodeParticle(ClientLevel level, RemoteNodeEntity owner, SpriteSet sprites) {
        super(level, owner.getX(), owner.getY() + 0.5, owner.getZ());
        this.owner = owner;
        this.hasPhysics = false;
        this.lifetime = 1_000_000; // it removes itself when the node goes away
        this.pickSprite(sprites);
        this.setBoundingBox(new AABB(owner.getX(), owner.getY() + 0.5, owner.getZ(), owner.getX(), owner.getY() + 0.5, owner.getZ()).inflate(3.0));
    }

    public static void spawnFor(RemoteNodeEntity node) {
        if (Provider.cachedSprites == null || !(node.level() instanceof ClientLevel level)) return;
        Minecraft.getInstance().particleEngine.add(new RemoteNodeParticle(level, node, Provider.cachedSprites));
    }

    @Override
    public void tick() {
        if (this.owner.isRemoved() || !this.owner.isAlive()) {
            this.remove();
            return;
        }
        this.age++;
    }

    // a stable random number from two inputs (the "static" changes every couple of ticks)
    private static float hash(int a, int b) {
        int h = a * 374761393 + b * 668265263;
        h = (h ^ (h >>> 13)) * 1274126177;
        h ^= h >>> 16;
        return (h & 0xFFFF) / 65535.0f;
    }
    @Override
    public void render(@NotNull VertexConsumer buffer, @NotNull Camera camera, float partialTicks) {
        float t = this.age + partialTicks;
        float life = Mth.clamp(this.owner.getNodeAge() / (float) RemoteNodeEntity.MAX_LIFETIME, 0.0f, 1.0f);
        float fade = Mth.clamp(t / 6.0f, 0.0f, 1.0f) * Mth.clamp((1.0f - life) / 0.08f, 0.0f, 1.0f);
        if (fade <= 0.0f) return;

        Vec3 cam = camera.getPosition();
        Vec3 c = new Vec3(Mth.lerp(partialTicks, this.owner.xo, this.owner.getX()),
                Mth.lerp(partialTicks, this.owner.yo, this.owner.getY()) + 0.5,
                Mth.lerp(partialTicks, this.owner.zo, this.owner.getZ())).subtract(cam);

        Vector3f l = camera.getLeftVector();
        Vector3f u = camera.getUpVector();
        Vec3 axisA = new Vec3(l.x(), l.y(), l.z());
        Vec3 axisB = new Vec3(u.x(), u.y(), u.z());

        float u0 = this.getU0(), u1 = this.getU1(), v0 = this.getV0(), v1 = this.getV1();
        int step = (int) (t / 2.0f); // the static re-rolls every 2 ticks

        // ---- core: pulsing red glow with a bright center ----
        float pulse = 0.85f + 0.15f * Mth.sin(t * 0.35f);
        FractureBeaconParticle.billboard(buffer, camera, c, 0.55f * pulse, 1.0f, 0.02f, 0.02f, fade * 0.22f, u0, u1, v0, v1);
        FractureBeaconParticle.billboard(buffer, camera, c, 0.30f * pulse, 1.0f, 0.12f, 0.10f, fade * 0.70f, u0, u1, v0, v1);
        FractureBeaconParticle.billboard(buffer, camera, c, 0.14f, 1.0f, 0.80f, 0.75f, fade, u0, u1, v0, v1);

        // ---- the ring: white at first, reddening as the node ages ----
        float rr = 1.0f;
        float rg = 1.0f - 0.85f * life;
        float rb = 1.0f - 0.85f * life;

        final int segments = 56;
        final float baseRadius = 0.85f;
        Vec3 prev = null;
        for (int i = 0; i <= segments; i++) {
            float theta = (i / (float) segments) * Mth.TWO_PI;
            float wave = 0.14f * Mth.sin(3.0f * theta + t * 0.18f)
                    + 0.09f * Mth.sin(5.0f * theta - t * 0.27f)
                    + 0.05f * Mth.sin(9.0f * theta + t * 0.50f);
            float radius = baseRadius * (1.0f + wave) + (hash(i, step) - 0.5f) * 0.07f;
            Vec3 cur = c.add(axisA.scale(Mth.cos(theta) * radius)).add(axisB.scale(Mth.sin(theta) * radius));
            if (prev != null) {
                float width = 0.055f * (0.6f + 0.8f * hash(i, step + 17));
                float flicker = 0.55f + 0.45f * hash(i + 91, step);
                FractureBeaconParticle.ribbon(buffer, prev, cur, width, rr, rg, rb, fade * 0.9f * flicker, u0, u1, v0, v1);
            }
            // bright glints along the ring
            if (hash(i, step + 53) > 0.88f) {
                FractureBeaconParticle.billboard(buffer, camera, cur, 0.05f, 1.0f, 1.0f, 1.0f, fade, u0, u1, v0, v1);
            }
            prev = cur;
        }
        // ---- red spikes shooting out from the core ----
        int spikeStep = (int) (t / 3.0f);
        for (int k = 0; k < 4; k++) {
            float ang = hash(k, spikeStep) * Mth.TWO_PI;
            float len = 0.7f + 0.6f * hash(k + 7, spikeStep);
            Vec3 tip = c.add(axisA.scale(Mth.cos(ang) * len)).add(axisB.scale(Mth.sin(ang) * len));
            FractureBeaconParticle.ribbon(buffer, c, tip, 0.03f, 1.0f, 0.10f, 0.08f, fade * 0.8f, u0, u1, v0, v1);
        }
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
        static SpriteSet cachedSprites;
        public Provider(SpriteSet sprites) {
            cachedSprites = sprites;
        }
        @Nullable
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double dx, double dy, double dz) {
            return null;
        }
    }
}