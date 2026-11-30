package com.zooi.wkartifacts.item;
import com.zooi.wkartifacts.WKArtifacts;
import com.zooi.wkartifacts.artifact.ArtifactFx;
import com.zooi.wkartifacts.event.PeripheryEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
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

public class BlinkEyeItem extends Item {
    private static final String USES_KEY = "BlinkEyeUses";
    private static final int MAX_USES = 3;
    private static final Map<UUID, Vec3> LAST_SPIRAL = new HashMap<>();
    public BlinkEyeItem(Properties properties) {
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
        return Component.translatable(this.getDescriptionId(stack)).withStyle(WKArtifacts.EyeStyle);
    }
    @Override
    public void appendHoverText(@NotNull ItemStack stack, Level level, List<Component> tooltipComponents, @NotNull TooltipFlag isAdvanced) {
        tooltipComponents.add(Component.translatable("item.wkartifacts.EyePeriphery").withStyle(WKArtifacts.EyeStyle));
        tooltipComponents.add(Component.translatable("item.wkartifacts.blink_eye.desc", stack.getOrCreateTag().getInt(USES_KEY)));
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
        }  else if (PeripheryEvents.peripheryCheckExcept(player, PeripheryEvents.Periphery.DELTA)) {
            if (level.isClientSide) {
                player.displayClientMessage(
                        Component.literal("§cA strange force prevents you from using this."),
                        true
                );
            }
            return InteractionResultHolder.fail(stack);
        }
        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(stack);
        }
        player.startUsingItem(hand);
        if (level.isClientSide) {
            net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(
                    net.minecraftforge.api.distmarker.Dist.CLIENT,
                    () -> () -> com.zooi.wkartifacts.client.ClientSoundHandler.playBlinkEyeLoop(player, this)
            );
        } else {
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    WKArtifacts.BLINK_EYE_START.get(), SoundSource.PLAYERS, 0.8F, 1.0F);
        }
        return InteractionResultHolder.consume(stack);
    }
    @Override
    public void onUseTick(Level level, @NotNull LivingEntity entity, @NotNull ItemStack stack, int count) {
        if (!level.isClientSide && entity instanceof Player player) {
            int durationHeld = this.getUseDuration(stack) - count;
            Vec3 eyePos = player.getEyePosition();
            Vec3 lookVec = player.getLookAngle();
            double reachDistance = 10.0D;
            Vec3 targetVec = eyePos.add(lookVec.scale(reachDistance));
            BlockHitResult blockHit = level.clip(new ClipContext(eyePos, targetVec, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
            Vec3 targetCenter;
                if (blockHit.getType() == HitResult.Type.BLOCK) {
                    Vec3 hitPoint = blockHit.getLocation();
                    Vec3 faceNormal = Vec3.atLowerCornerOf(blockHit.getDirection().getNormal());
                    targetCenter = hitPoint.add(faceNormal.scale(0.8D));
                } else {
                    targetCenter = targetVec;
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
            Vec3 eyePos = player.getEyePosition();
            Vec3 lookVec = player.getLookAngle();
            double reachDistance = 10.0D;
            Vec3 targetVec = eyePos.add(lookVec.scale(reachDistance));
            BlockHitResult blockHit = level.clip(new ClipContext(eyePos, targetVec, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
            Vec3 tpDestination;
            if (blockHit.getType() == HitResult.Type.BLOCK) {
                tpDestination = blockHit.getLocation();
            } else {
                tpDestination = targetVec;
            }
            player.teleportTo(tpDestination.x, tpDestination.y, tpDestination.z);
            player.fallDistance = 0.0F;
            player.getCooldowns().addCooldown(this, 5);
            int uses = stack.getOrCreateTag().getInt(USES_KEY);
            uses++;
            stack.getOrCreateTag().putInt(USES_KEY, uses);
            level.playSound(null, tpDestination.x, tpDestination.y, tpDestination.z,
                    WKArtifacts.BLINK_EYE_USE.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
            if (uses >= MAX_USES) {
                level.playSound(null, tpDestination.x, tpDestination.y, tpDestination.z,
                        WKArtifacts.BLINK_EYE_DESTROY.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
                stack.shrink(1);
            }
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
