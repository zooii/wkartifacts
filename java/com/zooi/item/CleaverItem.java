package com.zooi.wkartifacts.item;
import com.zooi.wkartifacts.WKArtifacts;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.tunamods.customglint.common.CustomGlint;
import org.jetbrains.annotations.NotNull;

import java.util.List;
public class CleaverItem extends SwordItem {
    public CleaverItem(Tier tier, int attackDamageModifier, float attackSpeedModifier, Properties properties) {
        super(tier, attackDamageModifier, attackSpeedModifier, properties);
    }
    public static void applyCustomGlint(ItemStack stack) {
        CustomGlint.write(
                stack,
                CustomGlint.AURORA,
                new int[]{ 0xFFFF0000, 0xFF880000 },
                1.0f,
                true,
                1.0f,
                false
        );
        CustomGlint.setGlowColors(stack, new int[]{ 0xFFFF0000, 0xFFFF6666 });
    }
    public boolean wasLastHitCrit = false;
    @Override
    public @NotNull Component getName(@NotNull ItemStack stack) {
        return Component.translatable(this.getDescriptionId(stack)).withStyle(WKArtifacts.RhoStyle);
    }
    @Override
    public void appendHoverText(@NotNull ItemStack stack, Level level, List<Component> tooltipComponents, @NotNull TooltipFlag isAdvanced) {
        tooltipComponents.add(Component.translatable("item.wkartifacts.RhoPeriphery").withStyle(WKArtifacts.RhoStyle)
                .append(Component.literal("  ").append(Component.translatable("item.wkartifacts.cleaver.designation")).withStyle(WKArtifacts.RhoStyle)));
        tooltipComponents.add(Component.translatable("item.wkartifacts.cleaver.desc"));
        super.appendHoverText(stack, level, tooltipComponents, isAdvanced);
    }
    @Override
    public void inventoryTick(@NotNull ItemStack stack, Level level, @NotNull Entity entity, int slot, boolean isSelected) {
        if (!CustomGlint.has(stack)) {
            applyCustomGlint(stack);
        }
        super.inventoryTick(stack, level, entity, slot, isSelected);
    }
    @Override
    public boolean hurtEnemy(@NotNull ItemStack stack, @NotNull LivingEntity target, LivingEntity attacker) {
        Level level = attacker.level();
        if (!level.isClientSide && attacker instanceof Player) {
            boolean isCrit = this.wasLastHitCrit;
            this.wasLastHitCrit = false;
            float dropChance = isCrit ? 0.2F : 0.1F;
            boolean isLethal = target.getHealth() <= 0.0F || !target.isAlive();
            if (isLethal) {
                level.playSound(null, attacker.getX(), attacker.getY(), attacker.getZ(),
                        WKArtifacts.CLEAVER_LASTHIT.get(), SoundSource.PLAYERS, 0.7F, 1.0F);
                target.spawnAtLocation(new ItemStack(WKArtifacts.MEAT.get()));
            } else {
                level.playSound(null, attacker.getX(), attacker.getY(), attacker.getZ(),
                        WKArtifacts.CLEAVER_HIT.get(), SoundSource.PLAYERS, 0.7F, 1.0F);
                attacker.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 120, 0, false, false, true));
                attacker.addEffect(new MobEffectInstance(MobEffects.JUMP, 120, 0, false, false, true));

                if (level.random.nextFloat() < dropChance) {
                    target.spawnAtLocation(new ItemStack(WKArtifacts.MEAT.get()));
                    level.playSound(null, attacker.getX(), attacker.getY(), attacker.getZ(),
                            WKArtifacts.CLEAVER_PROC.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
                }
            }
        }
        return super.hurtEnemy(stack, target, attacker);
    }
    @Override
    public boolean onEntitySwing(ItemStack stack, LivingEntity entity) {
        Level level = entity.level();
        if (level.isClientSide && entity instanceof Player player) {
            if (player.swingTime == 0 && player.getAttackStrengthScale(0.5F) >= 0.9F) {
                level.playSound(player, player.getX(), player.getY(), player.getZ(),
                        WKArtifacts.CLEAVER_SWING.get(), SoundSource.PLAYERS, 0.8F, 1.0F);
            }
        }
        return super.onEntitySwing(stack, entity);
    }
    @Override
    public <T extends LivingEntity> int damageItem(ItemStack stack, int amount, T entity, java.util.function.Consumer<T> onBroken) {
        return 0;
    }
    @Override
    public boolean canBeDepleted() {
        return false;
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