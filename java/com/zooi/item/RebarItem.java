package com.zooi.wkartifacts.item;
import com.zooi.wkartifacts.WKArtifacts;
import com.zooi.wkartifacts.entity.RebarEntity;
import com.zooi.wkartifacts.entity.SpearEntity;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
public class RebarItem extends Item {
    public RebarItem(Properties properties) {
        super(properties);
    }
    @Override public boolean isEnchantable(@NotNull ItemStack stack) {return false;}
    @Override public boolean isBookEnchantable(ItemStack stack, ItemStack book) {return false;}
    @Override public boolean canApplyAtEnchantingTable(ItemStack stack, net.minecraft.world.item.enchantment.Enchantment enchantment) {return false;}
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        if (slotChanged) return true;
        return oldStack.getItem() != newStack.getItem();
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
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, Player player, @NotNull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }
    @Override
    public void releaseUsing(@NotNull ItemStack stack, @NotNull Level level, @NotNull LivingEntity entity, int timeLeft) {
        if (!(entity instanceof Player player)) return;
        if (!level.isClientSide) {
            RebarEntity rebar = new RebarEntity(level, player, stack.copy());
            player.getPersistentData().putInt("WKA_NFTicks", 12);
            rebar.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, 2.8F, 0.0F);
            int chargeTicks = this.getUseDuration(stack) - timeLeft;
            float chargeFactor = Mth.clamp(chargeTicks / 20.0F, 0.0F, 1.0F);
            float recoil = Mth.lerp(chargeFactor, 1.0F, 2.5F);
            SpearEntity.applyRecoil(player, recoil);
            level.addFreshEntity(rebar);
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    WKArtifacts.REBAR_THROW.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
            player.getCooldowns().addCooldown(this, 6);
        }
    }
}