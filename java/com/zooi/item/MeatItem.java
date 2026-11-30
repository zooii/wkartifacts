package com.zooi.wkartifacts.item;
import com.zooi.wkartifacts.WKArtifacts;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
public class MeatItem extends Item {
    private static final FoodProperties MEAT_FOOD = new FoodProperties.Builder()
            .nutrition(3)
            .saturationMod(0.3F)
            .alwaysEat()
            .fast()
            .build();
    public MeatItem(Properties properties) {
        super(properties.food(MEAT_FOOD));
    }
    @Override
    public @NotNull ItemStack finishUsingItem(@NotNull ItemStack stack, Level level, @NotNull LivingEntity entity) {
        if (!level.isClientSide) {
            entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 600, 2, false, false, true));
            entity.addEffect(new MobEffectInstance(MobEffects.JUMP, 600, 1, false, false, true));
            entity.addEffect(new MobEffectInstance(MobEffects.HEAL, 1, 0, false, false, true));
            level.playSound(null, entity.getX(), entity.getY(), entity.getZ(),
                    WKArtifacts.CLEAVER_MEAT_EAT.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
        }
        return super.finishUsingItem(stack, level, entity);
    }
    @Override
    public @NotNull SoundEvent getEatingSound() {
        return WKArtifacts.SILENT.get();
    }
    @Override
    public int getUseDuration(@NotNull ItemStack stack) {
        return 15;
    }
    @Override
    public @NotNull UseAnim getUseAnimation(@NotNull ItemStack stack) {
        return UseAnim.EAT;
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
}