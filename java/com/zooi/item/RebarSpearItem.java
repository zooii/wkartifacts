package com.zooi.wkartifacts.item;
import com.zooi.wkartifacts.WKArtifacts;
import com.zooi.wkartifacts.entity.SpearEntity;
import com.zooi.wkartifacts.event.PeripheryEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.ToolAction;
import net.minecraftforge.common.ToolActions;
import net.tunamods.customglint.common.CustomGlint;
import org.jetbrains.annotations.NotNull;

import java.util.List;
public class RebarSpearItem extends SwordItem {
    public RebarSpearItem(Tier tier, int attackDamageModifier, float attackSpeedModifier, Properties properties) {
        super(tier, attackDamageModifier, attackSpeedModifier, properties);
    }
    @Override
    public boolean canPerformAction(@NotNull ItemStack stack, @NotNull ToolAction toolAction) {
        if (toolAction == ToolActions.SWORD_SWEEP) {
            return false;
        }
        return super.canPerformAction(stack, toolAction);
    }
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        if (slotChanged) {
            return true;
        }
        return oldStack.getItem() != newStack.getItem();
    }
    @Override
    public void inventoryTick(@NotNull ItemStack stack, Level level, net.minecraft.world.entity.@NotNull Entity entity, int slotId, boolean isSelected) {
        if (!level.isClientSide) {
            if (level.getGameTime() % 20 == 0) {
                int heat = getHeat(stack);
                if (heat > 0) {
                    setHeat(stack, heat - 8);
                }
            }
        } else {
            if (!CustomGlint.has(stack) || level.getGameTime() % 20 == 0) {
                updateHeatGlint(stack);
            }
        }
        super.inventoryTick(stack, level, entity, slotId, isSelected);
    }
    public static void updateHeatGlint(ItemStack stack) {
        int heat = getHeat(stack);
        int tier = Mth.clamp((int) ((heat / 100.0f) * 32.0f), 0, 31);
        int currentTier = stack.getOrCreateTag().getInt("GlintTier");
        if (!CustomGlint.has(stack) || currentTier != tier) {
            stack.getOrCreateTag().putInt("GlintTier", tier);
            float factor = heat / 100.0f;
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
    public static int getHeat(ItemStack stack) {
        return stack.getOrCreateTag().getInt("Heat");
    }
    public static void setHeat(ItemStack stack, int heat) {
        stack.getOrCreateTag().putInt("Heat", Math.max(0, Math.min(100, heat)));
        updateHeatGlint(stack);
    }
    public static void addHeat(ItemStack stack, int amount) {
        int oldHeat = getHeat(stack);
        int newHeat = Math.max(0, Math.min(100, oldHeat + amount));
        setHeat(stack, newHeat);
    }
    @Override
    public @NotNull Component getName(@NotNull ItemStack stack) {
        return Component.translatable(this.getDescriptionId(stack)).withStyle(WKArtifacts.RhoStyle);
    }
    @Override
    public void appendHoverText(@NotNull ItemStack stack, Level level, List<Component> tooltipComponents, @NotNull TooltipFlag isAdvanced) {
        tooltipComponents.add(Component.translatable("item.wkartifacts.RhoPeriphery").withStyle(WKArtifacts.RhoStyle)
                .append(Component.literal("  ").append(Component.translatable("item.wkartifacts.return_rebar.designation")).withStyle(WKArtifacts.RhoStyle)));
        tooltipComponents.add(Component.translatable("item.wkartifacts.return_rebar.desc"));
        super.appendHoverText(stack, level, tooltipComponents, isAdvanced);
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
    public boolean canBeDepleted() {
        return false;
    }
    @Override
    public @NotNull ItemStack getDefaultInstance() {
        ItemStack stack = super.getDefaultInstance();
        updateHeatGlint(stack);
        return stack;
    }
    @Override
    public @NotNull UseAnim getUseAnimation(@NotNull ItemStack stack) {
        return UseAnim.SPEAR;
    }
    @Override
    public int getUseDuration(@NotNull ItemStack stack) {
        return 72000;
    }
    @Override
    public void releaseUsing(@NotNull ItemStack stack, @NotNull Level level, @NotNull LivingEntity entity, int timeLeft) {
        if (!(entity instanceof Player player)) return;
        addHeat(stack, 20);
        if (!level.isClientSide) {
            SpearEntity spear = new SpearEntity(level, player, stack.copy());
            player.getPersistentData().putInt("WKA_NFTicks", 60);
            spear.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, 2.5F, 0.0F);
            int chargeTicks = this.getUseDuration(stack) - timeLeft;
            float chargeFactor = Mth.clamp(chargeTicks / 10.0F, 0.0F, 1.0F);
            float recoil = Mth.lerp(chargeFactor, 1.0F, 2.5F);
            SpearEntity.applyRecoil(player, recoil);
            int heat = getHeat(stack);
            if (heat >= 45) {
                float damage = heat >= 80 ? 6.0F : (heat >= 60 ? 4.0F : 2.0F);
                player.hurt(level.damageSources().onFire(), damage);
                player.setSecondsOnFire(1);
                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.PLAYER_HURT_ON_FIRE, SoundSource.PLAYERS, 1.0F, 1.0F);
            }
            level.addFreshEntity(spear);
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    WKArtifacts.SPEAR_THROW.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
            player.getCooldowns().addCooldown(this, 6);
            stack.shrink(1);
        }
    }
    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, Player player, @NotNull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (PeripheryEvents.peripheryCheck(player, PeripheryEvents.Periphery.RHO)) {
            if (level.isClientSide) {
                player.displayClientMessage(
                        Component.literal("§4NOT THIS ONE."),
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
        return InteractionResultHolder.consume(stack);
    }
}