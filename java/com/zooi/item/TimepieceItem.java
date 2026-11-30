package com.zooi.wkartifacts.item;
import com.zooi.wkartifacts.WKArtifacts;
import com.zooi.wkartifacts.artifact.PlayerTimeData;
import com.zooi.wkartifacts.event.PeripheryEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.tunamods.customglint.common.CustomGlint;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
public class TimepieceItem extends Item {
    private static final Map<UUID, Vec3> LAST_REWIND_VECTOR = new HashMap<>();
    private static final Map<UUID, Float> REWIND_CURSOR = new HashMap<>();
    public TimepieceItem(Properties properties) {
        super(properties.durability(600));
    }
    @Override
    public int getUseDuration(@NotNull ItemStack stack) {
        return 72000;
    }
    @Override
    public @NotNull Component getName(@NotNull ItemStack stack) {
        return Component.translatable(this.getDescriptionId(stack)) .withStyle(WKArtifacts.DeltaStyle);
    }
    @Override
    public void appendHoverText(@NotNull ItemStack stack, Level level, List<Component> tooltipComponents, @NotNull TooltipFlag isAdvanced) {
        tooltipComponents.add(Component.translatable("item.wkartifacts.DeltaPeriphery").withStyle(WKArtifacts.DeltaStyle)
                .append(Component.literal("  ").append(Component.translatable("item.wkartifacts.timepiece.designation")).withStyle(WKArtifacts.DeltaStyle)));
        tooltipComponents.add(Component.translatable("item.wkartifacts.timepiece.desc"));
        super.appendHoverText(stack, level, tooltipComponents, isAdvanced);
    }
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        if (slotChanged) return true;
        return oldStack.getItem() != newStack.getItem();
    }
    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, Player player, @NotNull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (PeripheryEvents.peripheryCheck(player, PeripheryEvents.Periphery.RHO)) {
            if (level.isClientSide) {
                player.displayClientMessage(
                        Component.literal("§4LIVE IN THE PRESENT."),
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
        if (stack.getDamageValue() >= stack.getMaxDamage() - 10) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    WKArtifacts.TIMEPIECE_EMPTY.get(), SoundSource.PLAYERS, 0.7F, 1.0F);
            if (!level.isClientSide) {
                player.displayClientMessage(Component.literal("§cIt doesn't seem to do anything.."), true);
            }
            net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(
                    net.minecraftforge.api.distmarker.Dist.CLIENT,
                    () -> () -> com.zooi.wkartifacts.client.shader.TimepieceShaderRenderer.setActive(false)
            );
            return InteractionResultHolder.fail(stack);
        }
        player.startUsingItem(hand);
        if (level.isClientSide) {
            net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(
                    net.minecraftforge.api.distmarker.Dist.CLIENT,
                    () -> () -> com.zooi.wkartifacts.client.shader.TimepieceShaderRenderer.setActive(true)
            );
            net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(
                    net.minecraftforge.api.distmarker.Dist.CLIENT,
                    () -> () -> com.zooi.wkartifacts.client.ClientSoundHandler.playTimepieceLoop(player, this)
            );
        } else {
            PlayerTimeData.addExhaustion(player);
            REWIND_CURSOR.put(player.getUUID(), 0.0f);
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    WKArtifacts.TIMEPIECE_TOGGLE.get(), SoundSource.PLAYERS, 0.5F, 1.0F);
        }

        return InteractionResultHolder.consume(stack);
    }
    @Override
    public void onUseTick(@NotNull Level level, @NotNull LivingEntity entity, @NotNull ItemStack stack, int count) {
        if (!(entity instanceof ServerPlayer player)) return;
        if (stack.getDamageValue() >= stack.getMaxDamage() - 1) {
            player.stopUsingItem();
            return;
        }
        stack.setDamageValue(stack.getDamageValue() + 1);
        player.heal(0.05f);
        List<PlayerTimeData.Frame> history = PlayerTimeData.getHistory(player);
        if (history == null || history.isEmpty()) {
            player.stopUsingItem();
            return;
        }
        UUID uuid = player.getUUID();
        float cursor = REWIND_CURSOR.getOrDefault(uuid, 0.0f);
        float rewindSpeed = 2.0f;
        cursor += rewindSpeed;
        int indexA = (int) Math.floor(cursor);
        int indexB = (int) Math.ceil(cursor);
        if (indexB >= history.size()) {
            player.stopUsingItem();
            return;
        }
        PlayerTimeData.Frame frameA = history.get(indexA);
        PlayerTimeData.Frame frameB = history.get(indexB);
        double alpha = cursor - Math.floor(cursor);
        Vec3 targetPos = new Vec3(
                Mth.lerp(alpha, frameA.pos().x, frameB.pos().x),
                Mth.lerp(alpha, frameA.pos().y, frameB.pos().y),
                Mth.lerp(alpha, frameA.pos().z, frameB.pos().z)
        );
        int exhaustion = PlayerTimeData.getExhaustion(player);
        double distanceMultiplier = Math.max(0.35, 1.0 - (exhaustion * 0.15));
        Vec3 currentPos = player.position();
        Vec3 stepVector = targetPos.subtract(currentPos).scale(distanceMultiplier);
        Vec3 finalPos = currentPos.add(stepVector);
        player.teleportTo(finalPos.x, finalPos.y, finalPos.z);
        LAST_REWIND_VECTOR.put(uuid, stepVector);
        REWIND_CURSOR.put(uuid, cursor);
        float interpolatedYRot = Mth.rotLerp((float) alpha, frameA.yRot(), frameB.yRot());
        float interpolatedXRot = Mth.rotLerp((float) alpha, frameA.xRot(), frameB.xRot());
        player.setYRot(interpolatedYRot);
        player.setXRot(interpolatedXRot);
        player.fallDistance = 0;
    }
    @Override
    public void releaseUsing(@NotNull ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
        level.playSound(entity instanceof Player p ? p : null, entity.getX(), entity.getY(), entity.getZ(),
                WKArtifacts.TIMEPIECE_TOGGLE_OFF.get(), SoundSource.PLAYERS, 0.5F, 1.0F);
        if (level.isClientSide){
            net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(
                    net.minecraftforge.api.distmarker.Dist.CLIENT,
                    () -> () -> com.zooi.wkartifacts.client.shader.TimepieceShaderRenderer.setActive(false)
            );
        }
        if (!(entity instanceof ServerPlayer player)) return;
        UUID uuid = player.getUUID();
        Vec3 rewindVector = LAST_REWIND_VECTOR.getOrDefault(uuid, Vec3.ZERO);
        if (!rewindVector.equals(Vec3.ZERO)) {
            player.setDeltaMovement(rewindVector.scale(1.25));
            player.hurtMarked = true;
        }

        LAST_REWIND_VECTOR.remove(uuid);
        REWIND_CURSOR.remove(uuid);
    }
    @Override
    public void inventoryTick(@NotNull ItemStack stack, Level level, net.minecraft.world.entity.@NotNull Entity entity, int slot, boolean isSelected) {
        if (!level.isClientSide) {
            if (stack.getDamageValue() > 0 && level.getGameTime() % 400 == 0) {
                stack.setDamageValue(Math.max(0, stack.getDamageValue() - 20));
            }
        }
        updateDurabilityGlint(stack);
        super.inventoryTick(stack, level, entity, slot, isSelected);
    }
    @Override
    public boolean isEnchantable(@NotNull ItemStack stack) { return false; }
    @Override
    public boolean isBookEnchantable(ItemStack stack, ItemStack book) { return false; }
    @Override
    public @NotNull ItemStack getDefaultInstance() {
        ItemStack stack = super.getDefaultInstance();
        updateDurabilityGlint(stack);
        return stack;
    }
    @Override
    public boolean canApplyAtEnchantingTable(ItemStack stack, net.minecraft.world.item.enchantment.Enchantment enchantment) { return false; }
    public static void updateDurabilityGlint(ItemStack stack) {
        float usageRatio = (float) stack.getDamageValue() / (float) stack.getMaxDamage();
        int tier = Mth.clamp((int) (usageRatio * 16.0f), 0, 15);
        int currentTier = stack.getOrCreateTag().getInt("GlintTier");
        if (!CustomGlint.has(stack) || currentTier != tier) {
            stack.getOrCreateTag().putInt("GlintTier", tier);
            int primaryColor;
            int secondaryColor;
            if (tier < 4) {
                float t = tier / 3.0f;
                primaryColor   = lerpColor(0xFF87E0C8, 0xFF66D8B8, t);
                secondaryColor = lerpColor(0xFFCDFFF1, 0xFF87E0C8, t);
            } else if (tier < 8) {
                float t = (tier - 4) / 3.0f;
                primaryColor   = lerpColor(0xFF66D8B8, 0xFFFFC23D, t);
                secondaryColor = lerpColor(0xFF87E0C8, 0xFFFFE885, t);
            } else if (tier < 12) {
                float t = (tier - 8) / 3.0f;
                primaryColor   = lerpColor(0xFFFFC23D, 0xFFFF8A3D, t);
                secondaryColor = lerpColor(0xFFFFE885, 0xFFFF3C3C, t);
            } else {
                float t = (tier - 12) / 3.0f;
                primaryColor   = lerpColor(0xFFFF8A3D, 0xFFFF0000, t);
                secondaryColor = lerpColor(0xFFFF3C3C, 0xFF7A0000, t);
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
}