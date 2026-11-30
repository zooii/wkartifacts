package com.zooi.wkartifacts.aura;

import com.zooi.wkartifacts.WKArtifacts;
import com.zooi.wkartifacts.item.GloveItem;
import com.zooi.wkartifacts.particle.LineParticle;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.tunamods.customglint.common.CustomGlint;
import net.tunamods.customglint.common.client.EntityGlintRender;

import java.util.HashMap;
import java.util.Map;

@Mod.EventBusSubscriber(modid = WKArtifacts.MOD_ID, value = Dist.CLIENT)
public class AuraClient {
    // ======================= TUNING =======================
    private static final double RANGE = 48.0;
    private static final boolean SHOW_ON_SELF_IN_FIRST_PERSON = false;

    // Delta aura & teleport scaling
    private static final int STRAND_COUNT = 3;
    private static final int STRAND_LIFETIME = 6;
    private static final double BOX_WIDTH = 1.4;
    private static final double MIN_HOP = 0.55;
    private static final double MAX_HOP = 1.8;
    private static final double TELEPORT_THRESHOLD = 2.5;
    private static final int TELEPORT_BEAM_COUNT = 5;

    // Rho glyphs
    private static final float GLYPH_CHANCE = 0.35f;

    // Theta glow colors (Glint & Glamour)
    private static final int[] THETA_GLOW_COLORS = new int[]{0xFF372F77, 0xFF5A5496};
    // ======================================================

    private static class State {
        boolean delta, rho, theta;
        final Vec3[] strandOffsets = new Vec3[STRAND_COUNT];
        final int[] strandCooldowns = new int[STRAND_COUNT];
        Vec3 lastWorldPos = null;
        int missing = 0;

        State() {
            for (int i = 0; i < STRAND_COUNT; i++) {
                strandOffsets[i] = new Vec3(0.0, 1.0, 0.0);
                strandCooldowns[i] = i * (STRAND_LIFETIME / STRAND_COUNT);
            }
        }
    }

    private static final Map<Integer, State> STATES = new HashMap<>();

    public static void apply(int entityId, int bits) {
        if (bits == 0) {
            STATES.remove(entityId);
            clearThetaGlow(entityId);
            return;
        }
        State s = STATES.computeIfAbsent(entityId, k -> new State());
        s.delta = (bits & AuraManager.BIT_DELTA) != 0;
        s.rho = (bits & AuraManager.BIT_RHO) != 0;
        s.theta = (bits & AuraManager.BIT_THETA) != 0;
        if (!s.theta) {
            clearThetaGlow(entityId);
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.player == null || mc.isPaused()) return;

        STATES.entrySet().removeIf(entry -> {
            State st = entry.getValue();
            Entity e = level.getEntity(entry.getKey());
            if (!(e instanceof Player p)) {
                return ++st.missing > 100;
            }
            st.missing = 0;
            if (p.isInvisible() || p.isSpectator()) {
                if (st.theta) clearThetaGlow(p);
                st.lastWorldPos = p.position();
                return false;
            }
            if (p.distanceToSqr(mc.player) > RANGE * RANGE) {
                if (st.theta) clearThetaGlow(p);
                st.lastWorldPos = p.position();
                return false;
            }
            if (p == mc.player && mc.options.getCameraType().isFirstPerson() && !SHOW_ON_SELF_IN_FIRST_PERSON) {
                if (st.theta) clearThetaGlow(p);
                st.lastWorldPos = p.position();
                return false;
            }

            if (st.delta) tickDelta(mc, level, p, st);
            if (st.rho) tickRho(level, p);
            if (st.theta) tickTheta(p);
            tickGloves(mc, level);
            st.lastWorldPos = p.position();
            return false;
        });
    }

    // ---- Theta: colored outline glow via Glint & Glamour ----
    private static void tickTheta(Player p) {
        if (!CustomGlint.tagGlowing(CustomGlint.entityGlintTag(p))) {
            CustomGlint.setEntityGlowColors(p, THETA_GLOW_COLORS);
            CustomGlint.setEntityGlowing(p, true);
            EntityGlintRender.refreshClientCache(p);
        }
    }

    private static void clearThetaGlow(int entityId) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null && level.getEntity(entityId) instanceof Player p) {
            clearThetaGlow(p);
        }
    }

    private static void clearThetaGlow(Player p) {
        if (CustomGlint.tagGlowing(CustomGlint.entityGlintTag(p))) {
            CustomGlint.setEntityGlowing(p, false);
            CustomGlint.clearEntityGlowColors(p);
            CustomGlint.removeEntity(p);
            EntityGlintRender.refreshClientCache(p);
        }
    }
    // ---- Delta: 3 continuous, staggered scaling lines + teleport trails ----
    private static void tickDelta(Minecraft mc, ClientLevel level, Player p, State st) {
        RandomSource r = level.random;
        double h = p.getBbHeight();
        SpriteSet sprites = LineParticle.Provider.getSprites();

        // 1. Teleport burst
        if (st.lastWorldPos != null && sprites != null) {
            double distSq = p.position().distanceToSqr(st.lastWorldPos);
            if (distSq >= TELEPORT_THRESHOLD * TELEPORT_THRESHOLD && distSq <= RANGE * RANGE) {
                for (int i = 0; i < TELEPORT_BEAM_COUNT; i++) {
                    Vec3 startOffset = new Vec3(
                            (r.nextDouble() - 0.5) * BOX_WIDTH,
                            r.nextDouble() * h,
                            (r.nextDouble() - 0.5) * BOX_WIDTH
                    );
                    Vec3 endOffset = new Vec3(
                            (r.nextDouble() - 0.5) * BOX_WIDTH,
                            r.nextDouble() * h,
                            (r.nextDouble() - 0.5) * BOX_WIDTH
                    );
                    Vec3 worldStart = st.lastWorldPos.add(startOffset);
                    mc.particleEngine.add(new LineParticle(level, worldStart, p, endOffset, 8, sprites));
                }
            }
        }

        // 2. Update all 3 independent strands
        for (int i = 0; i < STRAND_COUNT; i++) {
            if (--st.strandCooldowns[i] > 0) continue;

            Vec3 currentOffset = st.strandOffsets[i];
            Vec3 next = currentOffset;
            for (int tries = 0; tries < 10; tries++) {
                Vec3 cand = new Vec3(
                        (r.nextDouble() - 0.5) * BOX_WIDTH,
                        r.nextDouble() * h,
                        (r.nextDouble() - 0.5) * BOX_WIDTH
                );
                next = cand;
                double d = cand.distanceTo(currentOffset);
                if (d >= MIN_HOP && d <= MAX_HOP) break;
            }

            Vec3 worldStart = p.position().add(currentOffset);
            if (sprites != null) {
                mc.particleEngine.add(new LineParticle(level, worldStart, p, next, STRAND_LIFETIME, sprites));
            } else {
                Vec3 worldEnd = p.position().add(next);
                level.addParticle(WKArtifacts.DELTA_LINE_PARTICLE.get(),
                        worldStart.x, worldStart.y, worldStart.z,
                        worldEnd.x - worldStart.x, worldEnd.y - worldStart.y, worldEnd.z - worldStart.z);
            }

            st.strandOffsets[i] = next;
            // Spawn the next segment 3 ticks BEFORE this one expires so there is never an empty gap
            st.strandCooldowns[i] = STRAND_LIFETIME - 3;
        }
    }

    // ---- Rho: glyphs orbiting and drifting up around the player ----
    private static void tickRho(ClientLevel level, Player p) {
        RandomSource r = level.random;
        if (r.nextFloat() >= GLYPH_CHANCE) return;
        double angle = r.nextDouble() * Math.PI * 2.0;
        double radius = 0.7 + r.nextDouble() * 0.5;
        double y = p.getY() + 0.1 + r.nextDouble() * p.getBbHeight();
        level.addParticle(WKArtifacts.GLYPH_PARTICLE.get(),
                p.getX() + Math.cos(angle) * radius, y, p.getZ() + Math.sin(angle) * radius,
                p.getId(), angle, radius);
    }
    // ---- Glove: trails around the glove while it's switched on ----
    private static final Map<Integer, Vec3> GLOVE_LAST = new HashMap<>();

    private static boolean gloveOn(ItemStack s) {
        return s.getItem() instanceof GloveItem && s.hasTag() && s.getTag().getBoolean("Active");
    }

    private static void tickGloves(Minecraft mc, ClientLevel level) {
        SpriteSet sprites = LineParticle.Provider.getSprites();
        if (sprites == null) return;
        RandomSource r = level.random;

        for (Player p : level.players()) {
            boolean mainOn = gloveOn(p.getMainHandItem());
            boolean offOn = !mainOn && gloveOn(p.getOffhandItem());
            if (!mainOn && !offOn) {
                GLOVE_LAST.remove(p.getId());
                continue;
            }
            if (mc.player != null && p.distanceToSqr(mc.player) > 48 * 48) continue;

            boolean rightSide = (p.getMainArm() == HumanoidArm.RIGHT) != offOn;
            Vec3 look = p.getViewVector(1.0F);
            Vec3 right = look.cross(new Vec3(0.0, 1.0, 0.0));
            right = right.lengthSqr() > 1.0E-4 ? right.normalize() : Vec3.ZERO;
            // roughly where the glove is on screen: in front, off to one side, a bit low
            Vec3 hand = p.getEyePosition().add(look.scale(0.55)).add(right.scale(rightSide ? 0.32 : -0.32)).add(0.0, -0.30, 0.0);

            // a line from last tick's hand position to this one: the trail
            Vec3 last = GLOVE_LAST.put(p.getId(), hand);
            if (last != null) {
                double d = last.distanceTo(hand);
                if (d > 0.02 && d < 3.0) {
                    mc.particleEngine.add(new LineParticle(level, last.x, last.y, last.z, hand.x - last.x, hand.y - last.y, hand.z - last.z,
                            sprites, LineParticle.DELTA_BLEND));
                }
            }
            // a couple of short wisps off the hand
            for (int i = 0; i < 2; i++) {
                Vec3 dir = new Vec3(r.nextDouble() * 2 - 1, r.nextDouble() * 2 - 1, r.nextDouble() * 2 - 1);
                if (dir.lengthSqr() < 0.01) continue;
                dir = dir.normalize().scale(0.2 + r.nextDouble() * 0.35);
                Vec3 s = hand.add(dir.scale(0.3));
                mc.particleEngine.add(new LineParticle(level, s.x, s.y, s.z, dir.x, dir.y, dir.z, sprites, LineParticle.DELTA_BLEND));
            }
        }
    }
}
