package com.zooi.wkartifacts.item;
import com.zooi.wkartifacts.WKArtifacts;
import com.zooi.wkartifacts.event.PeripheryEvents;
import com.zooi.wkartifacts.artifact.TetherManager;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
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
public class TetherItem extends Item{
    public static final int EXHAUSTION_LIMIT = 5;
    private static final int INITIAL_DECAY_TICKS = 60;
    private static final int STEP_DECAY_TICKS = 20;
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
    public static int getExhaustion(ItemStack stack) {
        return stack.getOrCreateTag().getInt("Exhaustion");
    }

    public static void addExhaustion(ItemStack stack, int amount) {
        CompoundTag tag = stack.getOrCreateTag();
        int current = tag.getInt("Exhaustion");
        int next = Mth.clamp(current + amount, 0, EXHAUSTION_LIMIT);
        tag.putInt("Exhaustion", next);
        tag.putInt("ExhaustionTimer", INITIAL_DECAY_TICKS);
        updateExhaustionGlint(stack);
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
            TetherManager.onUse(serverPlayer, this, stack);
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
                        tag.putInt("ExhaustionTimer", STEP_DECAY_TICKS);
                    }
                }
            }
            updateExhaustionGlint(stack);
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