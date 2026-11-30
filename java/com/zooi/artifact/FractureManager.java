package com.zooi.wkartifacts.artifact;

import com.zooi.wkartifacts.WKArtifacts;
import com.zooi.wkartifacts.network.SledgeFractureSyncPacket;
import com.zooi.wkartifacts.network.NetworkHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = WKArtifacts.MOD_ID)
public class FractureManager {

    // ======================= TUNING =======================
    // Timing (the client animation reads these too). 27 ticks = 1.35 s = when the big glass break happens in your sound
    public static final int TEAR_TICKS = 27;
    public static final int OPEN_TICKS = 100;   // 5 seconds
    public static final int CLOSE_TICKS = 10;
    public static final int TOTAL_TICKS = TEAR_TICKS + OPEN_TICKS + CLOSE_TICKS;
    public static final int[] CRACK_TICKS = {0, 3, 6, 21}; // the minor glass cracks (0, 0.13, 0.31, 1.07 s)
    private static final double ENTER_RADIUS = 1.1;        // how close you must be to the entrance to go through
    private static final double ENTER_HALF_HEIGHT = 1.4;
    private static final int RE_ENTER_COOLDOWN = 40;       // so nobody ping-pongs
    private static final boolean ALLOW_MOBS = false;       // true = mobs can use the rift too
    private static final boolean PULL_SMASHER = false;      // true = the user is pulled through at the break without having to walk in
    private static final double SMASHER_PULL_RANGE = 12.0; // ...but only if they are within this many blocks of the entrance
    private static final int AIR_NO_FALL_TICKS = 100;      // fall grace when the exit is higher than GROUND_SNAP
    // ======================================================

    private static final BlockParticleOption GLASS = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.GLASS.defaultBlockState());

    private static class Rift {
        final int id;
        final ResourceKey<Level> dim;
        final Vec3 entrance;   // center of the entrance rift
        final Vec3 exitFeet;   // where feet land
        final boolean airborne;
        final long start;
        final UUID owner;
        final Map<UUID, Long> lastUse = new HashMap<>();

        Rift(int id, ResourceKey<Level> dim, Vec3 entrance, Vec3 exitFeet, boolean airborne, long start, UUID owner) {
            this.id = id;
            this.dim = dim;
            this.entrance = entrance;
            this.exitFeet = exitFeet;
            this.airborne = airborne;
            this.start = start;
            this.owner = owner;
        }

        Vec3 exitCenter() {
            return exitFeet.add(0.0, 1.0, 0.0);
        }
    }

    private record Exit(Vec3 feet, boolean airborne) {}

    private static final List<Rift> RIFTS = new ArrayList<>();
    private static int nextId = 1;

    // ------------------------------------------------------------------ finding the exit

    private static boolean fits(ServerLevel level, Entity e, Vec3 feet) {
        if (!level.hasChunkAt(BlockPos.containing(feet))) return false;
        AABB box = e.getBoundingBox().move(feet.x - e.getX(), feet.y - e.getY(), feet.z - e.getZ());
        return level.noCollision(e, box);
    }


    @Nullable
    private static Exit computeExit(ServerLevel level, ServerPlayer player, double distance) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 far = eye.add(look.scale(distance));

        // Stop at the first solid block, otherwise use the full camera distance.
        BlockHitResult hit = level.clip(new ClipContext(
                eye, far,
                ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE,
                player
        ));
        Vec3 target = hit.getType() == HitResult.Type.BLOCK
                ? hit.getLocation().subtract(look.scale(0.7))
                : far;
        // Convert camera position into player feet position.
        Vec3 spot = target.subtract(0.0, player.getEyeHeight(), 0.0);
        // Still require enough room for the player to fit.
        if (!fits(level, player, spot)) return null;
        return new Exit(spot, true);
    }


    /** Where you would land, or null. Used for the landing marker while charging. */
    @Nullable
    public static Vec3 previewExit(ServerLevel level, ServerPlayer player, double distance) {
        Exit e = computeExit(level, player, distance);
        return e == null ? null : e.feet();
    }

    // The entrance opens in front of you, at body height
    private static Vec3 computeEntrance(ServerLevel level, ServerPlayer player) {
        Vec3 feet = player.position();
        Vec3 flat = Vec3.directionFromRotation(0.0f, player.getYRot());
        for (double d : new double[]{2.6, 2.0, 1.4, 0.9}) {
            Vec3 c = feet.add(flat.scale(d));
            if (fits(level, player, c)) return c.add(0.0, 1.0, 0.0);
        }
        return feet.add(0.0, 1.0, 0.0);
    }

    // ------------------------------------------------------------------ opening

    public static boolean open(ServerLevel level, ServerPlayer player, double distance) {
        Exit exit = computeExit(level, player, distance);
        if (exit == null) {
            player.displayClientMessage(Component.literal("§cThe fracture finds nothing to land on."), true);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), WKArtifacts.PCR_ERROR.get(), SoundSource.PLAYERS, 1.0f, 1.0f);
            return false;
        }

        Vec3 entrance = computeEntrance(level, player);
        Rift r = new Rift(nextId++, level.dimension(), entrance, exit.feet(), exit.airborne(), level.getGameTime(), player.getUUID());
        RIFTS.add(r);

        Vec3 ec = r.exitCenter();
        NetworkHandler.INSTANCE.send(PacketDistributor.DIMENSION.with(() -> level.dimension()),
                new SledgeFractureSyncPacket(r.id, entrance.x, entrance.y, entrance.z, ec.x, ec.y, ec.z, r.start));

        level.playSound(null, entrance.x, entrance.y, entrance.z, WKArtifacts.SLEDGEHAMMER_HIT_FRACTURE.get(), SoundSource.PLAYERS, 1.4f, 1.0f);
        level.playSound(null, entrance.x, entrance.y, entrance.z, WKArtifacts.SLEDGEHAMMER_RIFT_TEAR.get(), SoundSource.PLAYERS, 1.2f, 1.0f);
        return true;
    }

    // ------------------------------------------------------------------ ticking

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level) || RIFTS.isEmpty()) return;

        long now = level.getGameTime();
        Iterator<Rift> it = RIFTS.iterator();
        while (it.hasNext()) {
            Rift r = it.next();
            if (!r.dim.equals(level.dimension())) continue;

            long age = now - r.start;
            if (age >= TOTAL_TICKS) {
                it.remove();
                continue;
            }

            for (int c : CRACK_TICKS) {
                if (age == c) crackFx(level, r.entrance, 3);
            }
            if (age == TEAR_TICKS) {
                breakFx(level, r.entrance);
                breakFx(level, r.exitCenter());
                if (PULL_SMASHER) pullSmasher(level, r);
            }
            if (age >= TEAR_TICKS && age < TEAR_TICKS + OPEN_TICKS) {
                pullEntities(level, r, now);
            }
        }
    }
    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        RIFTS.clear();
    }
    private static void pullSmasher(ServerLevel level, Rift r) {
        ServerPlayer owner = level.getServer().getPlayerList().getPlayer(r.owner);
        if (owner == null || owner.level() != level || !owner.isAlive()) return;
        if (owner.position().distanceTo(r.entrance) > SMASHER_PULL_RANGE) return;
        teleport(level, owner, r);
        r.lastUse.put(owner.getUUID(), level.getGameTime());
    }
    private static void pullEntities(ServerLevel level, Rift r, long now) {
        Vec3 c = r.entrance;
        AABB box = new AABB(c.x - ENTER_RADIUS, c.y - ENTER_HALF_HEIGHT, c.z - ENTER_RADIUS,
                c.x + ENTER_RADIUS, c.y + ENTER_HALF_HEIGHT, c.z + ENTER_RADIUS);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, x -> x.isAlive() && !x.isSpectator())) {
            if (!(e instanceof ServerPlayer) && !ALLOW_MOBS) continue;
            Long last = r.lastUse.get(e.getUUID());
            if (last != null && now - last < RE_ENTER_COOLDOWN) continue;
            teleport(level, e, r);
            r.lastUse.put(e.getUUID(), now);
        }
    }
    private static void teleport(ServerLevel level, Entity e, Rift r) {
        Vec3 spot = r.exitFeet;
        // spread arrivals out a little so people don't stack in one spot
        for (int i = 0; i < 6; i++) {
            Vec3 c = i == 0 ? spot : r.exitFeet.add((level.random.nextDouble() - 0.5) * 1.6, 0.0, (level.random.nextDouble() - 0.5) * 1.6);
            if (fits(level, e, c)) {
                spot = c;
                break;
            }
        }
        Vec3 from = e.position().add(0.0, 1.0, 0.0);
        e.teleportTo(spot.x, spot.y, spot.z);
        e.setDeltaMovement(Vec3.ZERO);
        e.fallDistance = 0.0f;
        e.hurtMarked = true;
        if (r.airborne) {
            e.getPersistentData().putInt("WKA_NFTicks", AIR_NO_FALL_TICKS);
        }
        level.playSound(null, from.x, from.y, from.z, WKArtifacts.SLEDGEHAMMER_RIFT_TRAVERSE.get(), SoundSource.PLAYERS, 1.0f, 1.0f);
        level.playSound(null, spot.x, spot.y, spot.z, WKArtifacts.SLEDGEHAMMER_RIFT_TRAVERSE.get(), SoundSource.PLAYERS, 1.0f, 1.0f);
    }

    // ------------------------------------------------------------------ effects

    private static Vec3 randomDir(ServerLevel level) {
        Vec3 v;
        do {
            v = new Vec3(level.random.nextDouble() * 2.0 - 1.0, level.random.nextDouble() * 2.0 - 1.0, level.random.nextDouble() * 2.0 - 1.0);
        } while (v.lengthSqr() < 0.05 || v.lengthSqr() > 1.0);
        return v.normalize();
    }

    // A few shards and short red cracks (matches the minor glass cracks in the sound)
    private static void crackFx(ServerLevel level, Vec3 c, int lines) {
        level.sendParticles(GLASS, c.x, c.y, c.z, 10, 0.3, 0.6, 0.3, 0.08);
        for (int i = 0; i < lines; i++) {
            Vec3 d = randomDir(level).scale(0.8 + level.random.nextDouble() * 0.9);
            level.sendParticles(WKArtifacts.RHO_LINE_PARTICLE.get(), c.x, c.y, c.z, 0, d.x, d.y, d.z, 1.0);
        }
    }

    // The big break: a burst of glass and red lines flying outward
    private static void breakFx(ServerLevel level, Vec3 c) {
        level.sendParticles(GLASS, c.x, c.y, c.z, 70, 0.5, 0.9, 0.5, 0.15);
        level.sendParticles(ParticleTypes.FLASH, c.x, c.y, c.z, 1, 0.0, 0.0, 0.0, 0.0);
        for (int i = 0; i < 14; i++) {
            Vec3 d = randomDir(level).scale(4.0 + level.random.nextDouble() * 4.0);
            level.sendParticles(WKArtifacts.RHO_LINE_PARTICLE.get(), c.x, c.y, c.z, 0, d.x, d.y, d.z, 1.0);
        }
    }
}