package com.zooi.wkartifacts.event;

import com.zooi.wkartifacts.WKArtifacts;
import com.zooi.wkartifacts.aura.AuraManager;
import com.zooi.wkartifacts.artifact.ArtifactFx;
import com.zooi.wkartifacts.network.NetworkHandler;
import com.zooi.wkartifacts.network.S2CAbsencePhasePacket;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

@Mod.EventBusSubscriber(modid = "wkartifacts")
public class AbsencePhaseEvents {

    private static final String PHASED = "WKAbsencePhased";
    private static final String PHASE_TICKS = "WKAbsencePhaseTicks";
    private static final String WAS_INVISIBLE = "WKAbsenceWasInvisible";

    public static final int PHASE_DURATION = 200;  // 10 seconds. Set this to match your sound (20 ticks per second)
    public static final int PHASE_COOLDOWN = 400;  // 20 seconds of waiting AFTER the phase ends

    private static final int END_NATURAL = 0; // the timer ran out
    private static final int END_ABORT = 1;   // cut short (death): the client stops the sound
    private static final int END_SILENT = 2;  // logout/login cleanup: no effects, no packets

    public static boolean isPhased(Player player) {
        return player.getPersistentData().getBoolean(PHASED);
    }

    // ------------------------------------------------------------------ start and end

    public static void activate(ServerPlayer player, Item item) {
        if (isPhased(player) || player.getCooldowns().isOnCooldown(item)) {
            return;
        }

        CompoundTag data = player.getPersistentData();
        data.putBoolean(PHASED, true);
        data.putInt(PHASE_TICKS, PHASE_DURATION);
        data.putBoolean(WAS_INVISIBLE, player.isInvisible());

        player.setInvisible(true);
        player.stopUsingItem();
        // the item stays on cooldown for the whole phase plus the wait afterwards
        player.getCooldowns().addCooldown(item, PHASE_DURATION + PHASE_COOLDOWN);

        ServerLevel level = player.serverLevel();
        Vec3 c = center(player);
        level.sendParticles(ParticleTypes.PORTAL, c.x, c.y, c.z, 45, 0.35, 0.65, 0.35, 0.15);
        rays(level, c, 28, 1.2, 3.2);
        // placeholder for what others hear: swap for your own
        level.playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.7F, 0.65F);

        NetworkHandler.INSTANCE.send(PacketDistributor.PLAYER.with(() -> player), new S2CAbsencePhasePacket(true, PHASE_DURATION));
        AuraManager.sync(player); // other clients hide this player right away
    }

    private static void endPhase(ServerPlayer player, int mode) {
        CompoundTag data = player.getPersistentData();
        if (!data.getBoolean(PHASED)) {
            return;
        }

        player.setInvisible(data.getBoolean(WAS_INVISIBLE));
        data.remove(PHASED);
        data.remove(PHASE_TICKS);
        data.remove(WAS_INVISIBLE);

        if (mode == END_SILENT) {
            return;
        }

        ServerLevel level = player.serverLevel();
        Vec3 c = center(player);
        level.sendParticles(ParticleTypes.POOF, c.x, c.y, c.z, 12, 0.3, 0.5, 0.3, 0.04);
        rays(level, c, 20, 1.0, 2.6);
        level.playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.5F, 1.3F);

        NetworkHandler.INSTANCE.send(PacketDistributor.PLAYER.with(() -> player),
                new S2CAbsencePhasePacket(false, mode == END_ABORT ? -1 : 0));
        AuraManager.sync(player);
    }

    // ------------------------------------------------------------------ effects (the dragon-death style light rays, scaled down)

    private static Vec3 center(ServerPlayer player) {
        return new Vec3(player.getX(), player.getY() + player.getBbHeight() * 0.5, player.getZ());
    }

    private static Vec3 randomDir(ServerLevel level) {
        Vec3 v;
        do {
            v = new Vec3(level.random.nextDouble() * 2.0 - 1.0, level.random.nextDouble() * 2.0 - 1.0, level.random.nextDouble() * 2.0 - 1.0);
        } while (v.lengthSqr() < 0.05 || v.lengthSqr() > 1.0);
        return v.normalize();
    }

    private static void rays(ServerLevel level, Vec3 c, int count, double minLen, double maxLen) {
        for (int i = 0; i < count; i++) {
            Vec3 d = randomDir(level);
            double len = minLen + level.random.nextDouble() * (maxLen - minLen);
            ArtifactFx.line(level, WKArtifacts.THETA_LINE_PARTICLE.get(), c.add(d.scale(0.3)), c.add(d.scale(len)));
        }
    }

    // rays being pulled back in: the last moments before you return
    private static void converge(ServerLevel level, Vec3 c, int remaining) {
        double r = 0.5 + remaining * 0.3;
        for (int i = 0; i < 5; i++) {
            Vec3 d = randomDir(level);
            ArtifactFx.line(level, WKArtifacts.THETA_LINE_PARTICLE.get(), c.add(d.scale(r)), c.add(d.scale(r * 0.3)));
        }
    }

    // ------------------------------------------------------------------ ticking

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) {
            return;
        }
        if (!isPhased(player)) {
            return;
        }
        if (!player.isAlive()) {
            endPhase(player, END_ABORT);
            return;
        }

        CompoundTag data = player.getPersistentData();
        int remaining = data.getInt(PHASE_TICKS) - 1;
        data.putInt(PHASE_TICKS, remaining);
        int elapsed = PHASE_DURATION - remaining;

        ServerLevel level = player.serverLevel();
        Vec3 c = center(player);

        // mobs forget you
        if (player.tickCount % 5 == 0) {
            for (Mob m : level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(32.0), m -> m.getTarget() == player)) {
                m.setTarget(null);
            }
        }

        if (elapsed <= 8) {
            rays(level, c, 5, 0.8 + elapsed * 0.3, 1.6 + elapsed * 0.4); // opening burst keeps growing for a few ticks
        }
        if (remaining > 0 && remaining <= 8) {
            converge(level, c, remaining);
        }
        // others can't see you, but the air around you flickers
        if (player.tickCount % 3 == 0) {
            level.sendParticles(ParticleTypes.PORTAL, c.x, c.y, c.z, 2, 0.25, 0.45, 0.25, 0.02);
        }

        if (remaining <= 0) {
            endPhase(player, END_NATURAL);
        }
    }

    // A logout or a server crash mid-phase must not leave you invisible next time
    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) endPhase(p, END_SILENT);
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) endPhase(p, END_SILENT);
    }

    // ------------------------------------------------------------------ what a phased player can't do, and what can't touch them

    @SubscribeEvent
    public static void onChangeTarget(LivingChangeTargetEvent event) {
        if (event.getNewTarget() instanceof Player player && isPhased(player)) {
            event.setCanceled(true);
        }
    }

    // Attack (not Hurt): this stops knockback and the hurt animation too. It also stops /kill and the void
    @SubscribeEvent
    public static void onLivingAttack(LivingAttackEvent event) {
        if (event.getEntity() instanceof Player player && isPhased(player)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onProjectileImpact(ProjectileImpactEvent event) {
        if (event.getRayTraceResult() instanceof EntityHitResult hit
                && hit.getEntity() instanceof Player player
                && isPhased(player)) {
            event.setImpactResult(ProjectileImpactEvent.ImpactResult.SKIP_ENTITY);
        }
    }

    @SubscribeEvent
    public static void onAttackEntity(AttackEntityEvent event) {
        if (isPhased(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onBreakBlock(BlockEvent.BreakEvent event) {
        if (isPhased(event.getPlayer())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (isPhased(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (isPhased(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (isPhased(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (isPhased(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onEntityInteractSpecific(PlayerInteractEvent.EntityInteractSpecific event) {
        if (isPhased(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onPickup(EntityItemPickupEvent event) {
        if (isPhased(event.getEntity())) event.setCanceled(true);
    }
}