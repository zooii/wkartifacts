package com.zooi.wkartifacts.item;
import com.zooi.wkartifacts.WKArtifacts;
import com.zooi.wkartifacts.artifact.ArtifactFx;
import com.zooi.wkartifacts.event.PeripheryEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import net.tunamods.customglint.common.CustomGlint;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class TranslocatorItem extends Item {
    private static final Map<UUID, Vec3> LAST_SPIRAL = new HashMap<>();
    public TranslocatorItem(Properties properties) {
        super(properties);
    }
    public static void applyCustomGlint(ItemStack stack) {
        CustomGlint.write(
                stack,
                CustomGlint.AURORA,
                new int[]{ 0xFFFF4444, 0xFFFFA8A8 },
                1.0f,
                true,
                1.0f,
                false
        );
        CustomGlint.setGlowColors(stack, new int[]{ 0xFFFF7C7C, 0xFFFFADAD });
    }
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        if (slotChanged) {
            return true;
        }
        return oldStack.getItem() != newStack.getItem();
    }
    @Override
    public @NotNull Component getName(@NotNull ItemStack stack) {
        return Component.translatable(this.getDescriptionId(stack)).withStyle(WKArtifacts.RhoStyle);
    }
    @Override
    public void appendHoverText(@NotNull ItemStack stack, Level level, List<Component> tooltipComponents, @NotNull TooltipFlag isAdvanced) {
        tooltipComponents.add(Component.translatable("item.wkartifacts.RhoPeriphery").withStyle(WKArtifacts.RhoStyle)
                .append(Component.literal("  ").append(Component.translatable("item.wkartifacts.translocator.designation")).withStyle(WKArtifacts.RhoStyle)));
        tooltipComponents.add(Component.translatable("item.wkartifacts.translocator.desc"));
        super.appendHoverText(stack, level, tooltipComponents, isAdvanced);
    }
    @Override
    public void inventoryTick(@NotNull ItemStack stack, Level level, net.minecraft.world.entity.@NotNull Entity entity, int slotId, boolean isSelected) {
        if (level.isClientSide && !CustomGlint.has(stack)) {
            applyCustomGlint(stack);
        }
        super.inventoryTick(stack, level, entity, slotId, isSelected);
    }
    @Override
    public int getUseDuration(@NotNull ItemStack stack) {
        return 72000;
    }
    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, Player player, @NotNull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (PeripheryEvents.peripheryCheck(player, PeripheryEvents.Periphery.RHO)) {
            if (level.isClientSide) {
                player.displayClientMessage(
                        Component.literal("§4NOT NOW."),
                        true
                );
            }
            return InteractionResultHolder.fail(stack);
        } else if (PeripheryEvents.peripheryCheck(player, PeripheryEvents.Periphery.values())) {
            if (level.isClientSide) {
                player.displayClientMessage(
                        Component.literal("§cA strange force prevents you from using this."),
                        true
                );
            }
            return InteractionResultHolder.fail(stack);
        }
        if (player.getCooldowns().isOnCooldown(this)) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    WKArtifacts.TRANSLOCATOR_EMPTY.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
            return InteractionResultHolder.fail(stack);
        }
        player.startUsingItem(hand);
        if (level.isClientSide) {
            net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(
                    net.minecraftforge.api.distmarker.Dist.CLIENT,
                    () -> () -> com.zooi.wkartifacts.client.ClientSoundHandler.playTranslocatorLoop(player, this)
            );
        } else {
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    WKArtifacts.TRANSLOCATOR_START.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
        }
        return InteractionResultHolder.consume(stack);
    }
    @Override
    public void onUseTick(Level level, @NotNull LivingEntity entity, @NotNull ItemStack stack, int count) {
        if (!level.isClientSide && entity instanceof Player player) {
            int durationHeld = this.getUseDuration(stack) - count;
            if (durationHeld == 5) {
                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        WKArtifacts.TRANSLOCATOR_START.get(), SoundSource.PLAYERS, 0.15F, 1.0F);
            }
            Vec3 eyePos = player.getEyePosition();
            Vec3 lookVec = player.getLookAngle();
            double reachDistance = 20.0D;
            Vec3 targetVec = eyePos.add(lookVec.scale(reachDistance));
            BlockHitResult blockHit = level.clip(new ClipContext(eyePos, targetVec, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
            double maxDistance = blockHit.getType() != HitResult.Type.MISS ? blockHit.getLocation().distanceTo(eyePos) : reachDistance;
            AABB searchBox = player.getBoundingBox().expandTowards(lookVec.scale(maxDistance)).inflate(1.0D);
            EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(
                    level, player, eyePos, eyePos.add(lookVec.scale(maxDistance)),
                    searchBox, (target) -> !target.isSpectator() && target.isPickable() && target instanceof LivingEntity
            );
            Vec3 targetCenter;
            CompoundTag tag = stack.getOrCreateTag();
            boolean wasTargetingEntity = tag.getBoolean("TargetingEntity");
            if (entityHit != null && entityHit.getEntity() instanceof LivingEntity victim) {
                targetCenter = victim.getBoundingBox().getCenter();
                if (!wasTargetingEntity) {
                    level.playSound(null, player.getX(), player.getY(), player.getZ(),
                            WKArtifacts.TRANSLOCATOR_FRAG_READY.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
                    tag.putBoolean("TargetingEntity", true);
                }
            } else {
                if (wasTargetingEntity) {
                    tag.putBoolean("TargetingEntity", false);
                }
                if (blockHit.getType() == HitResult.Type.BLOCK) {
                    Vec3 hitPoint = blockHit.getLocation();
                    Vec3 faceNormal = Vec3.atLowerCornerOf(blockHit.getDirection().getNormal());
                    targetCenter = hitPoint.add(faceNormal.scale(0.8D));
                } else {
                    targetCenter = targetVec;
                }
            }
            if (level instanceof ServerLevel serverLevel) {
                spawnSpinningTargetSpiral(serverLevel, targetCenter, LAST_SPIRAL.put(player.getUUID(), targetCenter), durationHeld);
            }
        }
    }
    private void spawnSpinningTargetSpiral(ServerLevel level, Vec3 center, Vec3 prevCenter, int ticks) {
        double radius = 0.8D;
        double height = 1.6D;
        int pointsPerStrand = 12;
        // if the center jumped far (camera snap, first tick), don't draw a long streak across the map
        Vec3 prev = (prevCenter != null && prevCenter.distanceToSqr(center) < 25.0D) ? prevCenter : center;
        for (int strand = 0; strand < 2; strand++) {
            for (int i = 0; i < pointsPerStrand; i++) {
                double progress = (double) i / pointsPerStrand;
                double yOffset = (progress - 0.5D) * height;
                double sphereRadius = Math.sin(progress * Math.PI) * radius;
                double angleNow = progress * Math.PI * 4.0D + ticks * 0.4D + strand * Math.PI;
                double anglePrev = progress * Math.PI * 4.0D + (ticks - 1) * 0.4D + strand * Math.PI;
                Vec3 from = prev.add(Math.cos(anglePrev) * sphereRadius, yOffset, Math.sin(anglePrev) * sphereRadius);
                Vec3 to = center.add(Math.cos(angleNow) * sphereRadius, yOffset, Math.sin(angleNow) * sphereRadius);
                ArtifactFx.line(level, WKArtifacts.PINK_LINE_PARTICLE.get(), from, to);
            }
        }
        level.sendParticles(ParticleTypes.CRIMSON_SPORE, center.x, center.y, center.z, 4, 0.15, 0.15, 0.15, 0.01);
    }
    @Override
    public void releaseUsing(@NotNull ItemStack stack, Level level, @NotNull LivingEntity entity, int timeLeft) {
        if (!level.isClientSide && entity instanceof Player player) {
            int ticksHeld = this.getUseDuration(stack) - timeLeft;
            if (ticksHeld < 5) {
                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        WKArtifacts.TRANSLOCATOR_EMPTY.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
                return;
            }
            Vec3 eyePos = player.getEyePosition();
            Vec3 lookVec = player.getLookAngle();
            double reachDistance = 20.0D;
            Vec3 targetVec = eyePos.add(lookVec.scale(reachDistance));
            BlockHitResult blockHit = level.clip(new ClipContext(eyePos, targetVec, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
            double maxDistance = blockHit.getType() != HitResult.Type.MISS ? blockHit.getLocation().distanceTo(eyePos) : reachDistance;
            AABB searchBox = player.getBoundingBox().expandTowards(lookVec.scale(maxDistance)).inflate(1.0D);
            EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(
                    level,
                    player,
                    eyePos,
                    eyePos.add(lookVec.scale(maxDistance)),
                    searchBox,
                    (target) -> !target.isSpectator() && target.isPickable() && target instanceof LivingEntity
            );
            if (entityHit != null && entityHit.getEntity() instanceof LivingEntity victim) {
                Vec3 tpDestination = victim.position();
                boolean wasAlive = !victim.isDeadOrDying();
                victim.hurt(WKArtifacts.gibbed(level, player), 30.0F);
                boolean isKilled = wasAlive && victim.isDeadOrDying();
                if (isKilled) {
                    level.playSound(null, tpDestination.x, tpDestination.y, tpDestination.z,
                            WKArtifacts.TRANSLOCATOR_GIB.get(), SoundSource.PLAYERS, 1.2F, 1.0F);
                }
                player.teleportTo(tpDestination.x, tpDestination.y, tpDestination.z);
                player.fallDistance = 0.0F;
                player.getCooldowns().removeCooldown(this);
                level.playSound(null, tpDestination.x, tpDestination.y, tpDestination.z,
                        WKArtifacts.TRANSLOCATOR_USE.get(), SoundSource.PLAYERS, 1.0F, 0.8F);
                level.playSound(null, tpDestination.x, tpDestination.y, tpDestination.z,
                        WKArtifacts.TRANSLOCATOR_READY.get(), SoundSource.PLAYERS, 1.0F, 1.2F);
                if (level instanceof ServerLevel serverLevel) {
                    serverLevel.sendParticles(ParticleTypes.CRIT, tpDestination.x, tpDestination.y + 1.0, tpDestination.z, 60, 0.8, 0.8, 0.8, 0.4);
                    if (isKilled) {
                        for (int i = 0; i < 60; i++) {
                            RandomSource random = serverLevel.random;
                            double vx = random.nextDouble() * 2.0 - 1.0;
                            double vy = random.nextDouble() * 2.0 - 0.3;
                            double vz = random.nextDouble() * 2.0 - 1.0;
                            double length = Math.sqrt(vx * vx + vy * vy + vz * vz);
                            if (length > 0.0) {
                                vx /= length;
                                vy /= length;
                                vz /= length;
                            }
                            double speed = 0.35 + random.nextDouble() * 0.8;
                            vx *= speed;
                            vy *= speed;
                            vz *= speed;
                            serverLevel.sendParticles(WKArtifacts.BLOOD_PARTICLE.get(), tpDestination.x, tpDestination.y + 1.0, tpDestination.z,0, vx, vy, vz, 1.0);
                        }
                    }
                }
                return;
            }
            Vec3 tpDestination;
            if (blockHit.getType() == HitResult.Type.BLOCK) {
                tpDestination = blockHit.getLocation();
            } else {
                tpDestination = targetVec;
            }
            player.teleportTo(tpDestination.x, tpDestination.y, tpDestination.z);
            player.fallDistance = 0.0F;
            player.getCooldowns().addCooldown(this, 400);
            level.playSound(null, tpDestination.x, tpDestination.y, tpDestination.z,
                    WKArtifacts.TRANSLOCATOR_USE.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
        }
    }
    @Override
    public boolean isEnchantable(@NotNull ItemStack stack) {
        return false;
    }
    @Override
    public boolean isBookEnchantable(ItemStack stack, ItemStack book) {
        return false;
    }
    @Override
    public boolean canApplyAtEnchantingTable(ItemStack stack, net.minecraft.world.item.enchantment.Enchantment enchantment) {return false;}
    @Override
    public @NotNull ItemStack getDefaultInstance() {
        ItemStack stack = super.getDefaultInstance();
        applyCustomGlint(stack);
        return stack;
    }
}