package com.zooi.wkartifacts.item;
import com.zooi.wkartifacts.WKArtifacts;
import com.zooi.wkartifacts.event.PeripheryEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.tunamods.customglint.common.CustomGlint;
import org.jetbrains.annotations.NotNull;

import java.util.HashSet;
import java.util.List;
public class RapierItem extends SwordItem {
    private static final int MIN_CHARGE_TICKS = 5; // 0.25 seconds hold required
    private static final int MAX_CHARGE_TICKS = 20; // 1.0 second max scaling
    private static final int EXHAUSTION_LIMIT = 4;  // Max exhaustion stacks
    public RapierItem(Tier tier, int attackDamageModifier, float attackSpeedModifier, Properties properties) {
        super(tier, attackDamageModifier, attackSpeedModifier, properties);
    }
    @Override
    public boolean onLeftClickEntity(ItemStack stack, Player player, Entity target) {
        performJabAttack(player.level(), player);
        return false;
    }
    @Override
    public boolean onBlockStartBreak(ItemStack itemstack, BlockPos pos, Player player) {
        if (player.level().isClientSide) {
            player.level().playSound(player, player.getX(), player.getY(), player.getZ(),
                    WKArtifacts.RAPIER_SWING.get(), SoundSource.PLAYERS, 1.0F, 1.1F);
        }
        return false;
    }
    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(Level level, Player player, @NotNull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (PeripheryEvents.peripheryCheck(player, PeripheryEvents.Periphery.RHO)) {
            if (level.isClientSide) {
                player.displayClientMessage(
                        Component.literal("§4YOU ONLY FACE YOURSELF."),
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
        player.startUsingItem(hand);
        if (level.isClientSide) {
            net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(
                    net.minecraftforge.api.distmarker.Dist.CLIENT,
                    () -> () -> com.zooi.wkartifacts.client.ClientSoundHandler.playRapierLoop(player, this)
            );
        }
        return InteractionResultHolder.consume(stack);
    }
    @Override
    public void releaseUsing(@NotNull ItemStack stack, @NotNull Level level, @NotNull LivingEntity living, int timeLeft) {
        if (!(living instanceof Player player)) return;
        int usedTicks = this.getUseDuration(stack) - timeLeft;
        if (usedTicks < MIN_CHARGE_TICKS) {
            return;
        }
        float chargeRatio = Math.min(1.0F, (float) usedTicks / MAX_CHARGE_TICKS);
        performLunge(level, player, stack, chargeRatio);
    }
    public void performJabAttack(Level level, Player player) {
        if (!level.isClientSide) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    WKArtifacts.RAPIER_SWING.get(), SoundSource.PLAYERS, 1.0F, 1.1F);

            Vec3 eyePos = player.getEyePosition();
            Vec3 reachVec = eyePos.add(player.getLookAngle().scale(4.5D));
            AABB searchBox = player.getBoundingBox().expandTowards(player.getLookAngle().scale(4.5D)).inflate(1.0D);

            List<Entity> targets = level.getEntities(player, searchBox, e -> e instanceof LivingEntity && e.isAttackable());
            for (Entity target : targets) {
                if (target.getBoundingBox().clip(eyePos, reachVec).isPresent()) {
                    target.hurt(level.damageSources().playerAttack(player), 1.5F);
                    break;
                }
            }
        }
    }
    private void performLunge(Level level, Player player, ItemStack stack, float chargeRatio) {
        CompoundTag tag = stack.getOrCreateTag();
        int exhaustion = tag.getInt("Exhaustion");
        boolean isExhausted = exhaustion >= EXHAUSTION_LIMIT;
        Vec3 look = player.getLookAngle();
        float pitch = player.getXRot();
        boolean isAimingSteepDown = pitch >= 75.0F;
        if (isAimingSteepDown) {
            BlockHitResult hitResult = (BlockHitResult) player.pick(5.0D, 0.0F, false);
            if (hitResult.getType() == HitResult.Type.BLOCK) {
                Vec3 hitNormal = Vec3.atLowerCornerOf(hitResult.getDirection().getNormal());
                if (hitNormal.y > 0.5D || look.y < -0.6D) {
                    player.getPersistentData().putInt("WKA_NFTicks", 60);
                    double pogoPower = isExhausted ? 0.4D : 1.2D;
                    player.setDeltaMovement(player.getDeltaMovement().x*4.0D, pogoPower, player.getDeltaMovement().z*4.0D);
                    player.hurtMarked = true;
                    level.playSound(null, player.getX(), player.getY(), player.getZ(),
                            WKArtifacts.RAPIER_POGO.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
                }
            }
        } else {
            double basePower = 1.4D * chargeRatio;
            if (player.isInWater() || player.isSwimming()) {
                basePower *= 1.8D;
            }
            if (!isExhausted) {
                Vec3 dashVelocity = look.scale(basePower);
                player.setDeltaMovement(player.getDeltaMovement().add(dashVelocity));
                player.hurtMarked = true;
                player.getPersistentData().putInt("WKA_NFTicks", 12);
                player.fallDistance = 0.0F;
                int newExhaustion = exhaustion + 1;
                tag.putInt("Exhaustion", newExhaustion);
                tag.putInt("ExhaustionTimer", 60);
            }
            if (!level.isClientSide) {
                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        WKArtifacts.RAPIER_CHARGE.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
                Vec3 looknor = look.normalize();
                Vec3 eyePos = player.getEyePosition();
                double reach = 5.0D + (3.0D * chargeRatio);
                AABB searchBox = player.getBoundingBox().inflate(reach);
                HashSet<Integer> hitEntities = new HashSet<>();
                for (Entity target : level.getEntities(player, searchBox, e -> e instanceof LivingEntity && e.isAlive() && !e.isSpectator())) {
                    if (hitEntities.contains(target.getId())) continue;
                    Vec3 targetPos = target.getBoundingBox().getCenter();
                    Vec3 toTarget = targetPos.subtract(eyePos);
                    double distance = toTarget.length();
                    double targetRadius = target.getBbWidth() / 2.0D;
                    if (distance - targetRadius <= reach) {
                        double dot = toTarget.normalize().dot(looknor);
                        if (dot > 0.75D || distance < 2.0D) {
                            hitEntities.add(target.getId());
                            target.hurt(level.damageSources().playerAttack(player), 5.5F);
                            target.invulnerableTime = 0;
                            Vec3 knockback = look.scale(1.2D);
                            target.setDeltaMovement(knockback.x, 0.25D, knockback.z);
                            target.hurtMarked = true;
                        }
                    }
                }
            }
            BlockHitResult hitResult = (BlockHitResult) player.pick(2.5D, 0.0F, false);
            if (hitResult.getType() == HitResult.Type.BLOCK) {
                Vec3 hitNormal = Vec3.atLowerCornerOf(hitResult.getDirection().getNormal());
                if (Math.abs(hitNormal.y) < 0.3D && !isExhausted) { // Wall check (non-horizontal surface)
                    Vec3 wallBounce = player.getDeltaMovement().subtract(hitNormal.scale(2.0D * player.getDeltaMovement().dot(hitNormal)));
                    player.setDeltaMovement(wallBounce.scale(0.85D).add(0, 0.25D, 0));
                    player.hurtMarked = true;
                }
            }
        }
    }
    @Override
    public void inventoryTick(@NotNull ItemStack stack, Level level, @NotNull Entity entity, int slot, boolean selected) {
        if (!level.isClientSide && entity instanceof Player) {
            CompoundTag tag = stack.getOrCreateTag();
            int exhaustion = tag.getInt("Exhaustion");
            int timer = tag.getInt("ExhaustionTimer");
            if (exhaustion > 0) {
                if (timer > 0) {
                    tag.putInt("ExhaustionTimer", timer - 1);
                } else {
                    int newExhaustion = exhaustion - 1;
                    tag.putInt("Exhaustion", newExhaustion);
                    if (newExhaustion > 0) {
                        tag.putInt("ExhaustionTimer", 20);
                    }
                }
            }
        }
        updateExhaustionGlint(stack);
        super.inventoryTick(stack, level, entity, slot, selected);
    }
    @Override
    public @NotNull Component getName(@NotNull ItemStack stack) {
        return Component.translatable(this.getDescriptionId(stack)).withStyle(WKArtifacts.DeltaStyle);
    }
    @Override
    public void appendHoverText(@NotNull ItemStack stack, Level level, List<Component> tooltipComponents, @NotNull TooltipFlag isAdvanced) {
        tooltipComponents.add(Component.translatable("item.wkartifacts.DeltaPeriphery").withStyle(WKArtifacts.DeltaStyle)
                .append(Component.literal("  ").append(Component.translatable("item.wkartifacts.rapier.designation")).withStyle(WKArtifacts.DeltaStyle)));
        tooltipComponents.add(Component.translatable("item.wkartifacts.rapier.desc"));
        super.appendHoverText(stack, level, tooltipComponents, isAdvanced);
    }
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        if (slotChanged) return true;
        return oldStack.getItem() != newStack.getItem();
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
        updateExhaustionGlint(stack);
        return stack;
    }
    public static void updateExhaustionGlint(ItemStack stack) {
        CompoundTag tag = stack.getOrCreateTag();
        int exhaustionLevel = tag.getInt("Exhaustion");
        if (tag.contains("GlintExhaustionLevel") && tag.getInt("GlintExhaustionLevel") == exhaustionLevel && CustomGlint.has(stack)) {
            return;
        }
        tag.putInt("GlintExhaustionLevel", exhaustionLevel);
        float ratio = Mth.clamp((float) exhaustionLevel / (float) EXHAUSTION_LIMIT, 0.0F, 1.0F);
        int primaryColor;
        int secondaryColor;
        if (ratio < 0.5F) {
            float t = ratio / 0.5F;
            primaryColor   = lerpColor(0xFF87E0C8, 0xFFFFC23D, t); // Fresh Teal -> Gold/Orange
            secondaryColor = lerpColor(0xFFCDFFF1, 0xFFFFE885, t);
        } else {
            float t = (ratio - 0.5F) / 0.5F;
            primaryColor   = lerpColor(0xFFFFC23D, 0xFFFF0000, t); // Gold/Orange -> Crimson Red
            secondaryColor = lerpColor(0xFFFFE885, 0xFF7A0000, t);
        }
        int[] colors = new int[]{ primaryColor, secondaryColor };
        CustomGlint.write(
                stack,
                new CustomGlint.Layer[]{
                        new CustomGlint.Layer(
                                CustomGlint.AURORA,
                                colors,
                                1.2f,
                                true,
                                1.0f,
                                false
                        )
                }
        );
        CustomGlint.setGlowColors(stack, colors);
    }
    private static int lerpColor(int colorA, int colorB, float delta) {
        int aA = (colorA >> 24) & 0xFF;
        int rA = (colorA >> 16) & 0xFF;
        int gA = (colorA >> 8) & 0xFF;
        int bA = colorA & 0xFF;
        int aB = (colorB >> 24) & 0xFF;
        int rB = (colorB >> 16) & 0xFF;
        int gB = (colorB >> 8) & 0xFF;
        int bB = colorB & 0xFF;
        int a = (int) Mth.lerp(delta, aA, aB);
        int r = (int) Mth.lerp(delta, rA, rB);
        int g = (int) Mth.lerp(delta, gA, gB);
        int b = (int) Mth.lerp(delta, bA, bB);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }
    @Override
    public int getUseDuration(@NotNull ItemStack stack) {
        return 72000;
    }
    @Override
    public <T extends LivingEntity> int damageItem(ItemStack stack, int amount, T entity, java.util.function.Consumer<T> onBroken) {
        return 0;
    }
    @Override
    public boolean canBeDepleted() {
        return false;
    }
}