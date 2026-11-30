package com.zooi.wkartifacts.item;
import com.zooi.wkartifacts.WKArtifacts;
import com.zooi.wkartifacts.artifact.FractureManager;
import com.zooi.wkartifacts.event.PeripheryEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ToolAction;
import net.minecraftforge.common.ToolActions;
import net.tunamods.customglint.common.CustomGlint;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class SledgehammerItem extends SwordItem {

    // ======================= TUNING: slam (stand, hold right-click) =======================
    public static final int SLAM_FULL_TICKS = 38;                         // hold time for a full charge (the client animation uses it)
    private static final int[] SLAM_TIER_TICKS = {8, 22, SLAM_FULL_TICKS};
    private static final float[] SLAM_DAMAGE = {6.0f, 11.0f, 18.0f};      // at the center of the impact
    private static final float[] SLAM_RADIUS = {2.5f, 3.8f, 5.5f};
    private static final float[] SLAM_KNOCKBACK = {0.5f, 0.9f, 1.4f};
    private static final double[] SLAM_RECOIL = {1.2, 2.0, 3.4};          // how hard the slam kicks you away from where you look
    private static final int[] SLAM_COOLDOWN = {6, 14, 20};
    private static final int SLAM_HIT_DELAY_TICKS = 4;
    private static final double SLAM_REACH = 3.5;
    private static final float POUND_PITCH = 55.0f;                       // looking down at least this far while falling = no fall damage
    private static final int FLING_NO_FALL_TICKS = 30;                    // same "WKA_NFTicks" grace the spear uses
    // ======================= TUNING: fracture (crouch, hold right-click) =======================
    public static final int FRACTURE_FULL_TICKS = 50;
    private static final int[] FRACTURE_TIER_TICKS = {10, 24, FRACTURE_FULL_TICKS};
    private static final double[] FRACTURE_DISTANCE = {10.0, 24.0, 40.0}; // blocks, by charge tier
    private static final int FRACTURE_COOLDOWN = 300;                     // 15 seconds
    private static final int FRACTURE_FAIL_COOLDOWN = 20;
    private static final int PREVIEW_INTERVAL = 2;                        // how often the landing marker refreshes (ticks)
    private static final java.util.Map<java.util.UUID, PendingSlam> PENDING_SLAMS = new java.util.HashMap<>();
    private record PendingSlam(
            net.minecraft.resources.ResourceKey<Level> dimension,
            long executeGameTime,
            int tier,
            Vec3 impact,
            Vec3 lookSnapshot,
            boolean wasFallingPound,
            boolean wasOnGround
    ) {}
    // ===========================================================================================
    public SledgehammerItem(Tier tier, int attackDamageModifier, float attackSpeedModifier, Properties properties) {
        super(tier, attackDamageModifier, attackSpeedModifier, properties);
    }
    // ------------------------------------------------------------------ glint
    public static void updateChargeGlint(ItemStack stack, float factor) {
        factor = Mth.clamp(factor, 0.0f, 1.0f);
        int tier = Mth.clamp((int) (factor * 32.0f), 0, 31);
        int currentTier = stack.getOrCreateTag().getInt("GlintTier");
        if (!CustomGlint.has(stack) || currentTier != tier) {
            stack.getOrCreateTag().putInt("GlintTier", tier);
            int primaryColor;
            int secondaryColor;
            if (factor < 0.25f) {
                float t = factor / 0.25f;
                primaryColor   = lerpColor(0xFFFF6600, 0xFFFF3B00, t);
                secondaryColor = lerpColor(0xFFFF7519, 0xFFFF4B19, t);
            } else if (factor < 0.50f) {
                float t = (factor - 0.25f) / 0.25f;
                primaryColor   = lerpColor(0xFFFF3B00, 0xFFFF0004, t);
                secondaryColor = lerpColor(0xFFFF4B19, 0xFFF40004, t);
            } else if (factor < 0.75f) {
                float t = (factor - 0.50f) / 0.25f;
                primaryColor   = lerpColor(0xFFFF0004, 0xFFD80003, t);
                secondaryColor = lerpColor(0xFFF40004, 0xFFCC0003, t);
            } else {
                float t = (factor - 0.75f) / 0.25f;
                primaryColor   = lerpColor(0xFFD80003, 0xFF910002, t);
                secondaryColor = lerpColor(0xFFCC0003, 0xFF700001, t);
            }
            int[] colors = new int[]{primaryColor, secondaryColor};
            CustomGlint.write(stack, new CustomGlint.Layer[]{
                    new CustomGlint.Layer(CustomGlint.AURORA, colors, 1.2f, true, 1.0f, false)
            });
            CustomGlint.setGlowColors(stack, colors);
        }
    }
    private static int lerpColor(int colorA, int colorB, float delta) {
        int aA = (colorA >> 24) & 0xFF, rA = (colorA >> 16) & 0xFF, gA = (colorA >> 8) & 0xFF, bA = colorA & 0xFF;
        int aB = (colorB >> 24) & 0xFF, rB = (colorB >> 16) & 0xFF, gB = (colorB >> 8) & 0xFF, bB = colorB & 0xFF;
        int a = (int) Mth.lerp(delta, aA, aB);
        int r = (int) Mth.lerp(delta, rA, rB);
        int g = (int) Mth.lerp(delta, gA, gB);
        int b = (int) Mth.lerp(delta, bA, bB);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }
    // ------------------------------------------------------------------ helpers
    /** The tag is set when use starts, so the client knows which animation to play. */
    public static boolean isFractureMode(ItemStack stack) {
        return stack.hasTag() && stack.getTag().getBoolean("Fracture");
    }
    private static int tierOf(int ticks, int[] thresholds) {
        if (ticks >= thresholds[2]) return 2;
        if (ticks >= thresholds[1]) return 1;
        if (ticks >= thresholds[0]) return 0;
        return -1;
    }
    private static void sound(ServerLevel level, double x, double y, double z, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, x, y, z, sound, SoundSource.PLAYERS, volume, pitch + (level.random.nextFloat() - 0.5f) * 0.1f);
    }
    // ------------------------------------------------------------------ item basics
    @Override
    public boolean canPerformAction(@NotNull ItemStack stack, @NotNull ToolAction toolAction) {
        if (toolAction == ToolActions.SWORD_SWEEP) return false;
        return super.canPerformAction(stack, toolAction);
    }
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        if (slotChanged) return true;
        return oldStack.getItem() != newStack.getItem(); // the "Fracture" tag changing must not make the item re-equip
    }
    @Override
    public @NotNull UseAnim getUseAnimation(@NotNull ItemStack stack) {return UseAnim.NONE;}
    @Override
    public int getUseDuration(@NotNull ItemStack stack) {return 72000;}
    @Override
    public @NotNull Component getName(@NotNull ItemStack stack) {
        return Component.translatable(this.getDescriptionId(stack)).withStyle(WKArtifacts.RhoStyle);
    }
    @Override
    public void appendHoverText(@NotNull ItemStack stack, Level level, List<Component> tooltip, @NotNull TooltipFlag flag) {
        tooltip.add(Component.translatable("item.wkartifacts.RhoPeriphery").withStyle(WKArtifacts.RhoStyle)
                .append(Component.literal("  ").append(Component.translatable("item.wkartifacts.sledgehammer.designation")).withStyle(WKArtifacts.RhoStyle)));
        tooltip.add(Component.translatable("item.wkartifacts.sledgehammer.desc"));
        super.appendHoverText(stack, level, tooltip, flag);
    }
    @Override
    public boolean isEnchantable(@NotNull ItemStack stack) {return false;}
    @Override
    public boolean isBookEnchantable(ItemStack stack, ItemStack book) {return false;}
    @Override
    public boolean canApplyAtEnchantingTable(ItemStack stack, net.minecraft.world.item.enchantment.Enchantment enchantment) { return false; }
    @Override
    public boolean canBeDepleted() {return false;}
    @Override
    public @NotNull ItemStack getDefaultInstance() {
        ItemStack stack = super.getDefaultInstance();
        updateChargeGlint(stack, 0.0f);
        return stack;
    }
    @Override
    public void inventoryTick(@NotNull ItemStack stack, @NotNull Level level, @NotNull Entity entity, int slot, boolean selected) {
        if (!level.isClientSide && entity instanceof ServerPlayer p) {
            boolean charging = selected && p.isUsingItem() && p.getUseItem().getItem() == this;
            if (!charging) {
                updateChargeGlint(stack, 0.0f);
            }
            if (level instanceof ServerLevel serverLevel) {
                PendingSlam pending = PENDING_SLAMS.get(p.getUUID());
                if (pending != null && serverLevel.getGameTime() >= pending.executeGameTime()) {
                    PENDING_SLAMS.remove(p.getUUID());
                    if (serverLevel.dimension().equals(pending.dimension())) {
                        executeSlamImpact(serverLevel, p, pending);
                    }
                }
            }
        }
        super.inventoryTick(stack, level, entity, slot, selected);
    }
    // ------------------------------------------------------------------ use
    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, Player player, @NotNull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (PeripheryEvents.peripheryCheck(player, PeripheryEvents.Periphery.RHO)) {
            if (level.isClientSide) {
                player.displayClientMessage(Component.literal("§4NOTHING TO FRACTURE BUT YOURSELF."), true);
            }
            return InteractionResultHolder.fail(stack);
        } else if (PeripheryEvents.peripheryCheck(player, PeripheryEvents.Periphery.values())) {
            if (level.isClientSide) {
                player.displayClientMessage(Component.literal("§cA strange force prevents you from using this."), true);
            }
            return InteractionResultHolder.fail(stack);
        }
        // Crouching when you start decides the mode
        stack.getOrCreateTag().putBoolean("Fracture", player.isShiftKeyDown());
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }
    @Override
    public void onUseTick(@NotNull Level level, @NotNull LivingEntity entity, @NotNull ItemStack stack, int count) {
        if (!(entity instanceof ServerPlayer player) || !(level instanceof ServerLevel serverLevel)) return;
        int ticks = player.getTicksUsingItem();
        if (!isFractureMode(stack)) {
            updateChargeGlint(stack,Mth.clamp((float) ticks / SLAM_FULL_TICKS, 0.0f, 1.0f));
            return;
        }
        updateChargeGlint(stack, Mth.clamp((float) ticks / FRACTURE_FULL_TICKS, 0.0f, 1.0f));
        int tier = tierOf(ticks, FRACTURE_TIER_TICKS);
        if (tier >= 0 && ticks % PREVIEW_INTERVAL == 0) {
            Vec3 exit = FractureManager.previewExit(serverLevel, player, FRACTURE_DISTANCE[tier]);
            if (exit != null) {
                float scale = switch (tier) {
                    case 0 -> 0.8f;
                    case 1 -> 1.0f;
                    default -> 1.3f;
                };
                serverLevel.sendParticles(player,WKArtifacts.FRACTURE_BEACON_PARTICLE.get(),true,exit.x, exit.y, exit.z,0,scale, 0.0, 0.0,0.0);
            }
        }
    }
    @Override
    public void releaseUsing(@NotNull ItemStack stack, @NotNull Level level, @NotNull LivingEntity entity, int timeLeft) {
        if (level.isClientSide || !(entity instanceof ServerPlayer player) || !(level instanceof ServerLevel serverLevel)) return;
        int ticks = this.getUseDuration(stack) - timeLeft;
        if (isFractureMode(stack)) {
            doFracture(serverLevel, player, ticks);
        } else {
            doSlam(serverLevel, player, ticks);
        }
        updateChargeGlint(stack, 0.0f);
    }
    // ------------------------------------------------------------------ fracture
    private void doFracture(ServerLevel level, ServerPlayer player, int ticks) {
        int tier = tierOf(ticks, FRACTURE_TIER_TICKS);
        if (tier < 0) {
            player.getCooldowns().addCooldown(this, 4); // let go too early: nothing happens
            return;
        }

        sound(level, player.getX(), player.getY(), player.getZ(), WKArtifacts.SLEDGEHAMMER_SWING.get(), 1.0f, 1.0f);

        if (FractureManager.open(level, player, FRACTURE_DISTANCE[tier])) {
            player.getCooldowns().addCooldown(this, FRACTURE_COOLDOWN);
        } else {
            player.getCooldowns().addCooldown(this, FRACTURE_FAIL_COOLDOWN);
        }
    }

    // ------------------------------------------------------------------ slam

    private void doSlam(ServerLevel level, ServerPlayer player, int ticks) {
        int tier = tierOf(ticks, SLAM_TIER_TICKS);
        if (tier < 0) {
            player.getCooldowns().addCooldown(this, 2); // let go too early: nothing happens
            return;
        }

        // Where does it land? Require a solid block hit or ground beneath the target point
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        BlockHitResult hit = level.clip(new ClipContext(eye, eye.add(look.scale(SLAM_REACH + 0.5)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));

        Vec3 impact;
        boolean ground;
        if (hit.getType() == HitResult.Type.BLOCK) {
            impact = hit.getLocation();
            ground = true;
        } else {
            Vec3 flat = new Vec3(look.x, 0.0, look.z);
            flat = flat.lengthSqr() > 1.0E-4 ? flat.normalize() : Vec3.ZERO;
            Vec3 ahead = eye.add(flat.scale(SLAM_REACH));
            BlockHitResult down = level.clip(new ClipContext(ahead, ahead.add(0.0, -6.0, 0.0),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
            ground = down.getType() == HitResult.Type.BLOCK;
            impact = ground ? down.getLocation() : null;
        }

        sound(level, player.getX(), player.getY(), player.getZ(), WKArtifacts.SLEDGEHAMMER_SWING.get(), 1.0f, 1.0f);

        // Do not allow slamming against mid-air
        if (!ground) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.literal("§7No ground to slam against."), true);
            }
            player.getCooldowns().addCooldown(this, 6);
            return;
        }

        boolean wasFallingPound = player.fallDistance >= 2.0f && player.getXRot() >= POUND_PITCH;
        boolean wasOnGround = player.onGround();

        player.getCooldowns().addCooldown(this, SLAM_COOLDOWN[tier] + SLAM_HIT_DELAY_TICKS);
        PENDING_SLAMS.put(player.getUUID(), new PendingSlam(
                level.dimension(),
                level.getGameTime() + SLAM_HIT_DELAY_TICKS,
                tier,
                impact,
                look,
                wasFallingPound,
                wasOnGround
        ));
    }

    private void executeSlamImpact(ServerLevel level, ServerPlayer player, PendingSlam slam) {
        int tier = slam.tier();
        Vec3 impact = slam.impact();
        float radius = SLAM_RADIUS[tier];

        // Damage and shove everything in the blast
        AABB box = new AABB(impact, impact).inflate(radius, radius * 0.6, radius);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, x -> x != player && x.isAlive())) {
            double dist = e.position().distanceTo(impact);
            if (dist > radius) continue;
            float f = 1.0f - (float) (dist / radius);
            if (e.hurt(level.damageSources().playerAttack(player), SLAM_DAMAGE[tier] * (0.4f + 0.6f * f))) {
                Vec3 away = new Vec3(e.getX() - impact.x, 0.0, e.getZ() - impact.z);
                away = away.lengthSqr() > 1.0E-4 ? away.normalize() : Vec3.ZERO;
                e.push(away.x * SLAM_KNOCKBACK[tier] * f, 0.35 + 0.4 * f, away.z * SLAM_KNOCKBACK[tier] * f);
                e.hurtMarked = true;
            }
        }

        // Recoil: the hammer kicks you away from where you're looking
        if (slam.wasFallingPound()) {
            if (FLING_NO_FALL_TICKS > 0) {
                player.getPersistentData().putInt("WKA_NFTicks", FLING_NO_FALL_TICKS);
            }
        } else {
            Vec3 recoil = slam.lookSnapshot().scale(-SLAM_RECOIL[tier]);
            if (slam.wasOnGround() && recoil.y < 0.25) {
                recoil = new Vec3(recoil.x, 0.25, recoil.z); // always lift off a little
            }
            Vec3 dm = player.getDeltaMovement();
            player.setDeltaMovement(dm.x * 0.3 + recoil.x, recoil.y, dm.z * 0.3 + recoil.z);
        }
        player.fallDistance = 0.0f;
        player.hurtMarked = true;

// Effects: radial ceramic-style fracture lines radiating from impact
        int arms = 5 + tier; // primary crack lines branching from center
        int segments = 3 + tier; // jagged segments per crack arm
        double maxLen = radius * 0.9;
        double y = impact.y + 0.15;

        for (int a = 0; a < arms; a++) {
            double baseAngle = (Math.PI * 2.0 * a / arms) + (level.random.nextDouble() - 0.5) * 0.45;
            double curX = impact.x;
            double curZ = impact.z;
            double angle = baseAngle;

            for (int s = 0; s < segments; s++) {
                double segLen = (maxLen / segments) * (0.75 + level.random.nextDouble() * 0.5);
                angle += (level.random.nextDouble() - 0.5) * 0.55; // sharp angular kink per segment

                double nextX = curX + Math.cos(angle) * segLen;
                double nextZ = curZ + Math.sin(angle) * segLen;
                level.sendParticles(WKArtifacts.RHO_LINE_PARTICLE.get(),
                        curX, y, curZ, 0, nextX - curX, 0.0, nextZ - curZ, 1.0);

                // Side-splinter fork off middle segments
                if (s > 0 && s < segments - 1 && level.random.nextFloat() < 0.55f) {
                    double forkAngle = angle + (level.random.nextBoolean() ? 1 : -1) * (0.45 + level.random.nextDouble() * 0.4);
                    double forkLen = segLen * (0.5 + level.random.nextDouble() * 0.4);
                    double forkX = curX + Math.cos(forkAngle) * forkLen;
                    double forkZ = curZ + Math.sin(forkAngle) * forkLen;
                    level.sendParticles(WKArtifacts.RHO_LINE_PARTICLE.get(),
                            curX, y, curZ, 0, forkX - curX, 0.0, forkZ - curZ, 1.0);
                }

                curX = nextX;
                curZ = nextZ;
            }
        }
        BlockState below = level.getBlockState(BlockPos.containing(impact.x, impact.y - 0.1, impact.z));
        if (!below.isAir()) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, below), impact.x, impact.y + 0.1, impact.z,
                    20 + 20 * tier, radius * 0.35, 0.1, radius * 0.35, 0.15);
        }
        level.sendParticles(tier == 2 ? ParticleTypes.EXPLOSION_EMITTER : ParticleTypes.EXPLOSION, impact.x, impact.y + 0.2, impact.z, 1, 0.0, 0.0, 0.0, 0.0);

        // light hit for the small charge, heavy for the big ones
        sound(level, impact.x, impact.y, impact.z,
                tier == 0 ? WKArtifacts.SLEDGEHAMMER_HIT_LIGHT.get() : WKArtifacts.SLEDGEHAMMER_HIT_HEAVY.get(), 1.3f, 1.0f);
    }
}