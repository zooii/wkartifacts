package com.zooi.wkartifacts.item;
import com.zooi.wkartifacts.WKArtifacts;
import com.zooi.wkartifacts.event.AbsencePhaseEvents;
import com.zooi.wkartifacts.event.PeripheryEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.tunamods.customglint.common.CustomGlint;
import org.jetbrains.annotations.NotNull;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
public class AbsenceItem extends Item {
    public AbsenceItem(Item.Properties properties) {
        super(properties);
    }
    public static void applyCustomGlint(ItemStack stack) {
        CustomGlint.write(
                stack,
                CustomGlint.AURORA,
                new int[]{ 0xFF372F77, 0xFF5A5496 },
                1.0f,
                true,
                1.0f,
                false
        );
        CustomGlint.setGlowColors(stack, new int[]{ 0xFF372F77, 0xFF5A5496 });
    }
    @Override
    public @NotNull Component getName(@NotNull ItemStack stack) {
        return Component.translatable(this.getDescriptionId(stack))
                .withStyle(WKArtifacts.ThetaStyle);
    }
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        if (slotChanged) {
            return true;
        }
        return oldStack.getItem() != newStack.getItem();
    }
    @Override
    public void inventoryTick(@NotNull ItemStack stack, Level level, @NotNull Entity entity, int slot, boolean isSelected) {
        if (level.isClientSide && !CustomGlint.has(stack)) {
            applyCustomGlint(stack);
        }
        super.inventoryTick(stack, level, entity, slot, isSelected);
    }
    @Override
    public void appendHoverText(@NotNull ItemStack stack, Level level, List<Component> tooltipComponents, @NotNull TooltipFlag isAdvanced) {
        tooltipComponents.add(Component.translatable("item.wkartifacts.ThetaPeriphery").withStyle(WKArtifacts.ThetaStyle)
                .append(Component.literal("  ").append(Component.translatable("item.wkartifacts.absence.designation")).withStyle(WKArtifacts.ThetaStyle)));
        tooltipComponents.add(Component.translatable("item.wkartifacts.absence.desc"));
        super.appendHoverText(stack, level, tooltipComponents, isAdvanced);
    }
    @Override
    public boolean isEnchantable(@NotNull ItemStack stack) { return false; }
    @Override
    public boolean isBookEnchantable(ItemStack stack, ItemStack book) { return false; }
    @Override
    public boolean canApplyAtEnchantingTable(ItemStack stack, net.minecraft.world.item.enchantment.Enchantment enchantment) { return false; }
    @Override
    public @NotNull ItemStack getDefaultInstance() {
        ItemStack stack = super.getDefaultInstance();
        applyCustomGlint(stack);
        return stack;
    }
    @Override
    public @NotNull UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BOW;
    }
    @Override
    public int getUseDuration(ItemStack stack) {
        return 72000;
    }
    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(Level level, Player player, @NotNull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (PeripheryEvents.peripheryCheck(player, PeripheryEvents.Periphery.RHO)) {
          if (level.isClientSide) {
              player.displayClientMessage(
                      Component.literal("§4CONTROL YOUR WRATH."),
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
        if (player.isCrouching()) {
            if (player.getCooldowns().isOnCooldown(this)) {
                return InteractionResultHolder.fail(stack);
            }

            if (!level.isClientSide && player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
                AbsencePhaseEvents.activate(serverPlayer, this);
            }

            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }
    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int count) {
        if (level.isClientSide && entity instanceof Player player) {
            int chargeTicks = this.getUseDuration(stack) - count;
            if (chargeTicks % 2 == 0) {
                Vec3 eyePos = player.getEyePosition();
                Vec3 look = player.getLookAngle();
                Vec3 point = eyePos.add(look.scale(1.5));
                level.addParticle(ParticleTypes.PORTAL,point.x + (level.random.nextDouble() - 0.5),point.y + (level.random.nextDouble() - 0.5),point.z + (level.random.nextDouble() - 0.5),0, 0, 0);
            }
            float chargeSeconds = Math.min((float) chargeTicks / 20.0f, 3.0f);
            float chargeProgress = chargeSeconds / 3.0f;
            int radius = (int) Mth.lerp(chargeProgress, 1.0f, 4.0f);
            int depth = (int) Mth.lerp(chargeProgress, 3.0f, 16.0f);
            Vec3 eyePos = player.getEyePosition();
            Vec3 forward = player.getLookAngle().normalize();
            Vec3 right = forward.cross(new Vec3(0, 1, 0));
            if (right.lengthSqr() < 1E-4) {
                float yawRad = (float) Math.toRadians(player.getYRot());
                right = new Vec3(-Math.cos(yawRad), 0, -Math.sin(yawRad));
            } else {
                right = right.normalize();
            }
            Vec3 up = right.cross(forward).normalize();
            float startDepth = radius + 0.5f;
            float endDepth = startDepth + depth;
            Vec3[] corners = new Vec3[8];
            int idx = 0;
            for (float d : new float[]{startDepth, endDepth}) {
                for (float w : new float[]{-radius, radius}) {
                    for (float h : new float[]{-radius, radius}) {
                        corners[idx++] = eyePos.add(forward.scale(d)).add(right.scale(w)).add(up.scale(h));
                    }
                }
            }
            int[][] edges = {
                    {0,1}, {0,2}, {3,1}, {3,2},
                    {4,5}, {4,6}, {7,5}, {7,6},
                    {0,4}, {1,5}, {2,6}, {3,7}
            };
            for (int[] edge : edges) {
                // tiny shake on the ends, a bit more on the joints in between
                Vec3 p1 = corners[edge[0]].add((level.random.nextDouble() - 0.5) * 0.06, (level.random.nextDouble() - 0.5) * 0.06, (level.random.nextDouble() - 0.5) * 0.06);
                Vec3 p2 = corners[edge[1]].add((level.random.nextDouble() - 0.5) * 0.06, (level.random.nextDouble() - 0.5) * 0.06, (level.random.nextDouble() - 0.5) * 0.06);
                int segs = Math.max(1, (int) Math.ceil(p1.distanceTo(p2) / 3.0));
                Vec3 prev = p1;
                for (int s = 1; s <= segs; s++) {
                    Vec3 cur = p1.lerp(p2, s / (double) segs);
                    if (s < segs) {
                        cur = cur.add((level.random.nextDouble() - 0.5) * 0.12, (level.random.nextDouble() - 0.5) * 0.12, (level.random.nextDouble() - 0.5) * 0.12);
                    }
                    level.addParticle(WKArtifacts.THETA_LINE_PARTICLE.get(), prev.x, prev.y, prev.z, cur.x - prev.x, cur.y - prev.y, cur.z - prev.z);
                    prev = cur;
                }
            }
        }
    }
    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
        if (!(entity instanceof Player player)) return;
        int chargeTicks = this.getUseDuration(stack) - timeLeft;
        player.swing(player.getUsedItemHand(), true);
        if (!level.isClientSide) {
            float chargeSeconds = Math.min((float) chargeTicks / 20.0f, 3.0f);
            float chargeProgress = chargeSeconds / 3.0f;
            float damage = Mth.lerp(chargeProgress, 12.0f, 48.0f);
            int radius = (int) Mth.lerp(chargeProgress, 1.0f, 4.0f);
            int depth = (int) Mth.lerp(chargeProgress, 3.0f, 16.0f);
            Vec3 eyePos = player.getEyePosition();
            Vec3 forward = player.getLookAngle().normalize();
            Vec3 right = forward.cross(new Vec3(0, 1, 0));
            if (right.lengthSqr() < 1E-4) {
                float yawRad = (float) Math.toRadians(player.getYRot());
                right = new Vec3(-Math.cos(yawRad), 0, -Math.sin(yawRad));
            } else {
                right = right.normalize();
            }
            Vec3 up = right.cross(forward).normalize();
            Set<BlockPos> blocksToDelete = new HashSet<>();
            float startDepth = radius + 0.5f;
            float endDepth = startDepth + depth;
            for (float f = startDepth; f <= endDepth; f += 0.5f) {
                for (float w = -radius; w <= radius; w += 0.5f) {
                    for (float h = -radius; h <= radius; h += 0.5f) {
                        Vec3 point = eyePos.add(forward.scale(f)).add(right.scale(w)).add(up.scale(h));
                        BlockPos targetPos = BlockPos.containing(point);
                        blocksToDelete.add(targetPos);
                    }
                }
            }
            Vec3 startCenter = eyePos.add(forward.scale(startDepth));
            Vec3 endCenter = eyePos.add(forward.scale(endDepth));
            Vec3 volumeCenter = startCenter.add(endCenter).scale(0.5D);
            ServerLevel serverLevel = (ServerLevel) level;
            for (BlockPos pos : blocksToDelete) {
                BlockState state = level.getBlockState(pos);
                if (!state.isAir() && state.getDestroySpeed(level, pos) >= 0) {
                    level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
                    if (chargeTicks >= 60 && Math.random() >= 0.9) {
                        serverLevel.sendParticles(ParticleTypes.POOF, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 3, 0.3, 0.3, 0.3, 0.05);
                    }
                }
            }
            serverLevel.sendParticles(WKArtifacts.STAR_VOID_PARTICLE.get(),volumeCenter.x, volumeCenter.y, volumeCenter.z,1, 0.0, 0.0, 0.0, 0.0);
            AABB bounds = new AABB(volumeCenter, volumeCenter).inflate(depth);
            List<ItemEntity> droppedItems = level.getEntitiesOfClass(ItemEntity.class, bounds);
            for (ItemEntity item : droppedItems) {
                if (item.position().distanceTo(volumeCenter) <= depth + 2) {
                    item.discard();
                }
            }
            List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, bounds, e -> e != player);
            for (LivingEntity target : targets) {
                double distance = target.position().distanceTo(volumeCenter);
                if (distance <= depth + 2) {
                    if (chargeTicks >= 30) {
                        Vec3 pullDir = volumeCenter.subtract(target.position()).normalize().scale(1.2);
                        target.setDeltaMovement(pullDir);
                        target.hurtMarked = true;
                    }
                    if (target.getHealth() <= damage) {
                        serverLevel.sendParticles(ParticleTypes.POOF, target.getX(), target.getY(0.5), target.getZ(), 12, 0.3, 0.5, 0.3, 0.08);
                        if (target instanceof Player victimPlayer) {
                            victimPlayer.hurt(WKArtifacts.voided(level, player), Float.MAX_VALUE);
                        } else {
                            target.hurt(WKArtifacts.voided(level, player), Float.MAX_VALUE);
                            if (target.isAlive()) {
                                target.discard();
                            }
                        }
                    } else {
                        target.hurt(WKArtifacts.voided(level, player), damage);
                    }
                }
            }
            float boostStrength = Mth.lerp(chargeProgress, 0.5f, 3.2f);
            if (!player.isCrouching()) {
                Vec3 lookVec = player.getLookAngle();
                Vec3 newMotion = lookVec.scale(boostStrength);
                player.setDeltaMovement(newMotion);
                player.hurtMarked = true;
                player.hasImpulse = true;
            }
            int cooldownTicks = (int) Mth.lerp(chargeProgress, 30.0f, 400.0f);
            player.getCooldowns().addCooldown(this, cooldownTicks);
        } else {
            float chargeProgress = Mth.clamp(chargeTicks / 60.0F, 0.0F, 1.0F);
            net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(
                    net.minecraftforge.api.distmarker.Dist.CLIENT,
                    () -> () -> com.zooi.wkartifacts.client.shader.AbsenceShaderRenderer.trigger(chargeProgress)
            );
        }
    }
}