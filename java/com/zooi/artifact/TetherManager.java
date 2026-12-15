package com.zooi.wkartifacts.artifact;
import com.zooi.wkartifacts.WKArtifacts;
import com.zooi.wkartifacts.item.TetherItem;
import com.zooi.wkartifacts.network.NetworkHandler;
import com.zooi.wkartifacts.network.TetherSyncPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
@Mod.EventBusSubscriber(modid = WKArtifacts.MOD_ID)
public class TetherManager {
    // ======================= TUNING =======================
    public static final double RANGE = 48.0;          // how far you can place the hook
    public static final double LEASH = 80.0;          // the line snaps beyond this
    private static final float LINE_DAMAGE = 10.0f;
    private static final double LINE_THICKNESS = 0.7;
    private static final int PLACE_COOLDOWN = 10;
    private static final int PULL_COOLDOWN = 30;
    // Crouch-use launch
    private static final double LAUNCH_MIN_SPEED = 0.9;    // blocks per tick when the hook is close
    private static final double LAUNCH_PER_BLOCK = 0.08;   // extra speed per block of distance
    private static final double LAUNCH_MAX_SPEED = 14;
    private static final float LAUNCH_LINE_DAMAGE = 5.0f;
    private static final int LAUNCH_COOLDOWN = 25;
    private static final int LAUNCH_NO_FALL_TICKS = 45;
    // ======================================================
    private static class Tether {
        final ResourceKey<Level> dimension;
        final Vec3 hook;
        final BlockPos block;
        final Direction face;
        Tether(ResourceKey<Level> dimension, Vec3 hook, BlockPos block, Direction face) {
            this.dimension = dimension;
            this.hook = hook;
            this.block = block;
            this.face = face;
        }
    }
    private static final Map<UUID, Tether> TETHERS = new HashMap<>();
    // ------------------------------------------------------------------ using the item
    public static void onUse(ServerPlayer player, TetherItem item, ItemStack stack) {
        Tether t = TETHERS.get(player.getUUID());
        if (t == null) {
            place(player, item);
        } else if (player.isShiftKeyDown()) {
            launch(player, item, t);
        } else {
            pull(player, item, stack, t);
        }
    }
    public static void cancel(ServerPlayer player) {
        if (TETHERS.containsKey(player.getUUID())) {
            clear(player, "§7The tether is released.");
        }
    }
    private static void place(ServerPlayer player, TetherItem item) {
        ServerLevel level = player.serverLevel();
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(RANGE));
        BlockHitResult hit = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (hit.getType() != HitResult.Type.BLOCK) {
            player.displayClientMessage(Component.literal("§cNothing to hook onto."), true);
            player.getCooldowns().addCooldown(item, 5);
            return;
        }
        Tether t = new Tether(level.dimension(), hit.getLocation(), hit.getBlockPos(), hit.getDirection());
        TETHERS.put(player.getUUID(), t);
        sync(player, t);
        Vec3 h = t.hook;
        Vec3 n = new Vec3(t.face.getStepX(), t.face.getStepY(), t.face.getStepZ()).scale(0.6);
        level.sendParticles(WKArtifacts.DELTA_LINE_PARTICLE.get(), h.x, h.y, h.z, 0, n.x, n.y, n.z, 1.0);
        level.playSound(null, h.x, h.y, h.z, WKArtifacts.TETHER_HOOK.get(), SoundSource.PLAYERS, 1.0f, 1.0f);
        player.getCooldowns().addCooldown(item, PLACE_COOLDOWN);
    }
    private static boolean valid(ServerPlayer player, ServerLevel level, Tether t) {
        if (!t.dimension.equals(level.dimension())) {
            clear(player, null);
            return false;
        }
        if (level.getBlockState(t.block).isAir()) {
            clear(player, "§cThe hook came loose.");
            return false;
        }
        return true;
    }
    private static void lineDamage(ServerLevel level, ServerPlayer player, Vec3 start, Vec3 end, float damage) {
        if (damage <= 0.0f) return;
        DamageSource ds = WKArtifacts.nonAxial(level, player);
        AABB box = new AABB(start, end).inflate(LINE_THICKNESS + 1.0);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, x -> x != player && x.isAlive())) {
            if (e.getBoundingBox().inflate(LINE_THICKNESS).clip(start, end).isPresent()) {
                e.hurt(ds, damage);
            }
        }
    }
    private static void pull(ServerPlayer player, TetherItem item, ItemStack stack, Tether t) {
        ServerLevel level = player.serverLevel();
        if (!valid(player, level, t)) return;
        Vec3 dest = hookDestination(player, t);
        double halfHeight = player.getBbHeight() * 0.5;
        Vec3 start = player.position().add(0.0, halfHeight, 0.0);
        Vec3 end = dest.add(0.0, halfHeight, 0.0);
        lineDamage(level, player, start, end, LINE_DAMAGE);
        level.sendParticles(WKArtifacts.DELTA_ARC_PARTICLE.get(), start.x, start.y, start.z, 0,
                end.x - start.x, end.y - start.y, end.z - start.z, 1.0);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), WKArtifacts.BLINK_EYE_USE.get(), SoundSource.PLAYERS, 1.0f, 1.0f);
        player.teleportTo(dest.x, dest.y, dest.z);
        player.setDeltaMovement(Vec3.ZERO);
        player.hurtMarked = true;
        player.fallDistance = 0.0f;
        level.playSound(null, dest.x, dest.y, dest.z, WKArtifacts.BLINK_EYE_USE.get(), SoundSource.PLAYERS, 1.0f, 1.0f);
        int nextExhaustion = Mth.clamp(TetherItem.getExhaustion(stack) + 1, 0, TetherItem.EXHAUSTION_LIMIT);
        float exponent = 2.25f;
        float selfDamage = 1.5f + 1.25f * (float) Math.pow(Math.max(0, nextExhaustion - 1), exponent);
        TetherItem.addExhaustion(stack, 1);
        player.hurt(WKArtifacts.nonAxial(level, player), selfDamage);
        clear(player, null);
        player.getCooldowns().addCooldown(item, PULL_COOLDOWN);
    }
    private static void launch(ServerPlayer player, TetherItem item, Tether t) {
        ServerLevel level = player.serverLevel();
        if (!valid(player, level, t)) return;

        Vec3 toHook = t.hook.subtract(player.position());
        double dist = toHook.length();
        Vec3 dir = dist > 1.0E-4 ? toHook.scale(1.0 / dist) : player.getLookAngle().normalize();

        double speed = Mth.clamp(LAUNCH_MIN_SPEED + dist * LAUNCH_PER_BLOCK, LAUNCH_MIN_SPEED, LAUNCH_MAX_SPEED);
        double halfHeight = player.getBbHeight() * 0.5;
        Vec3 start = player.position().add(0.0, halfHeight, 0.0);
        Vec3 end = t.hook.add(0.0, halfHeight, 0.0);

        lineDamage(level, player, start, end, LAUNCH_LINE_DAMAGE);

        double arcBoost = player.onGround() ? Math.max(0.25, dir.y * 0.35 + 0.25) : Math.max(0.0, dir.y * 0.2);
        Vec3 impulse = new Vec3(dir.x * speed, dir.y * speed + arcBoost, dir.z * speed);
        player.setDeltaMovement(player.getDeltaMovement().scale(0.25).add(impulse));
        player.hurtMarked = true;
        player.fallDistance = 0.0f;
        player.getPersistentData().putInt("WKA_NFTicks", LAUNCH_NO_FALL_TICKS);

        level.sendParticles(WKArtifacts.DELTA_ARC_PARTICLE.get(),
                start.x, start.y, start.z, 0, end.x - start.x, end.y - start.y, end.z - start.z, 1.0);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), WKArtifacts.BLINK_EYE_USE.get(), SoundSource.PLAYERS, 0.8f, 0.6f);

        clear(player, null);
        player.getCooldowns().addCooldown(item, LAUNCH_COOLDOWN);
    }
    private static Vec3 hookDestination(ServerPlayer player, Tether t) {
        Vec3 hit = t.hook;
        double h = player.getBbHeight();
        double x = hit.x + t.face.getStepX() * 0.45;
        double z = hit.z + t.face.getStepZ() * 0.45;
        double y;
        if (t.face == Direction.UP) {
            y = hit.y + 0.01;
        } else if (t.face == Direction.DOWN) {
            y = hit.y - h - 0.01;
        } else {
            y = hit.y - 1.0;
        }
        return new Vec3(x, y, z);
    }
    // ------------------------------------------------------------------ syncing and cleanup
    private static void sync(ServerPlayer player, Tether t) {
        NetworkHandler.INSTANCE.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                new TetherSyncPacket(player.getId(), t != null, t != null ? t.hook.x : 0.0, t != null ? t.hook.y : 0.0, t != null ? t.hook.z : 0.0));
    }
    private static void clear(ServerPlayer player, String message) {
        TETHERS.remove(player.getUUID());
        sync(player, null);
        if (message != null) {
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), WKArtifacts.TETHER_BREAKOFF.get(), SoundSource.PLAYERS, 1.0f, 1.0f);
            player.displayClientMessage(Component.literal(message), true);
        }
    }
    private static boolean hasTetherItem(Player p) {
        for (ItemStack s : p.getInventory().items) {
            if (s.getItem() instanceof TetherItem) return true;
        }
        for (ItemStack s : p.getInventory().offhand) {
            if (s.getItem() instanceof TetherItem) return true;
        }
        return false;
    }
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer p)) return;
        if (p.tickCount % 10 != 0) return;
        Tether t = TETHERS.get(p.getUUID());
        if (t == null) return;
        ServerLevel level = p.serverLevel();
        if (!t.dimension.equals(level.dimension())) {
            clear(p, null);
        } else if (level.getBlockState(t.block).isAir()) {
            clear(p, "§cThe hook came loose.");
        } else if (p.position().distanceTo(t.hook) > LEASH) {
            clear(p, "§cThe line snapped.");
        } else if (!hasTetherItem(p)) {
            clear(p, null);
        }
    }
    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer target && event.getEntity() instanceof ServerPlayer viewer) {
            Tether t = TETHERS.get(target.getUUID());
            if (t != null) {
                NetworkHandler.INSTANCE.send(PacketDistributor.PLAYER.with(() -> viewer),
                        new TetherSyncPacket(target.getId(), true, t.hook.x, t.hook.y, t.hook.z));
            }
        }
    }
    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        TETHERS.remove(event.getEntity().getUUID());
    }
    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) clear(p, null);
    }
    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) clear(p, null);
    }
}