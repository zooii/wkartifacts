package com.zooi.wkartifacts.item;

import com.zooi.wkartifacts.WKArtifacts;
import com.zooi.wkartifacts.event.PeripheryEvents;
import com.zooi.wkartifacts.artifact.TetherManager;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.tunamods.customglint.common.CustomGlint;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class TetherItem extends Item {

    public TetherItem(Properties properties) {
        super(properties);
    }
    public static void applyCustomGlint(ItemStack stack) {
        CustomGlint.write(
                stack,
                CustomGlint.AURORA,
                new int[]{ 0xFF87E0C8, 0xFFCDFFF1 },
                1.0f,
                true,
                1.0f,
                false
        );
        CustomGlint.setGlowColors(stack, new int[]{ 0xFF87E0C8, 0xFFCDFFF1 });
    }
    @Override
    public @NotNull Component getName(@NotNull ItemStack stack) {
        return Component.translatable(this.getDescriptionId(stack)).withStyle(WKArtifacts.DeltaStyle);
    }
    @Override
    public void appendHoverText(@NotNull ItemStack stack, Level level, List<Component> tooltip, @NotNull TooltipFlag flag) {
        tooltip.add(Component.translatable("item.wkartifacts.DeltaPeriphery").withStyle(WKArtifacts.DeltaStyle)
                .append(Component.literal("  ").append(Component.translatable("item.wkartifacts.tether.designation")).withStyle(WKArtifacts.DeltaStyle)));
        tooltip.add(Component.translatable("item.wkartifacts.tether.desc"));
        super.appendHoverText(stack, level, tooltip, flag);
    }
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        if (slotChanged) return true;
        return oldStack.getItem() != newStack.getItem();
    }
    @Override
    public boolean isEnchantable(@NotNull ItemStack stack) { return false; }
    @Override
    public boolean isBookEnchantable(ItemStack stack, ItemStack book) { return false; }
    @Override
    public boolean canApplyAtEnchantingTable(ItemStack stack, net.minecraft.world.item.enchantment.Enchantment enchantment) { return false; }
    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, Player player, @NotNull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (PeripheryEvents.peripheryCheck(player, PeripheryEvents.Periphery.RHO)) {
            if (level.isClientSide) {
                player.displayClientMessage(Component.literal("§4NOTHING HOLDS YOU."), true);
            }
            return InteractionResultHolder.fail(stack);
        } else if (PeripheryEvents.peripheryCheck(player, PeripheryEvents.Periphery.values())) {
            if (level.isClientSide) {
                player.displayClientMessage(Component.literal("§cA strange force prevents you from using this."), true);
            }
            return InteractionResultHolder.fail(stack);
        }
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            TetherManager.onUse(serverPlayer, this);
        }
        return InteractionResultHolder.consume(stack);
    }
    @Override
    public boolean onEntitySwing(ItemStack stack, net.minecraft.world.entity.LivingEntity entity) {
        if (!entity.level().isClientSide && entity instanceof ServerPlayer sp) {
            com.zooi.wkartifacts.artifact.TetherManager.cancel(sp);
        }
        return false;
    }
    @Override
    public void inventoryTick(@NotNull ItemStack stack, Level level, @NotNull Entity entity, int slot, boolean isSelected) {
        if (!CustomGlint.has(stack)) {
            applyCustomGlint(stack);
        }
        super.inventoryTick(stack, level, entity, slot, isSelected);
    }
    @Override
    public @NotNull ItemStack getDefaultInstance() {
        ItemStack stack = super.getDefaultInstance();
        applyCustomGlint(stack);
        return stack;
    }
}