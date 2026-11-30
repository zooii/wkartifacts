package com.zooi.wkartifacts.item;
import com.zooi.wkartifacts.WKArtifacts;
import com.zooi.wkartifacts.entity.RemoteNodeEntity;
import com.zooi.wkartifacts.entity.RemoteRebarEntity;
import com.zooi.wkartifacts.event.PeripheryEvents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.tunamods.customglint.common.CustomGlint;
import org.jetbrains.annotations.NotNull;
import org.joml.Vector3f;

import java.util.List;
import java.util.Objects;
public class RemoteItem extends Item {
    public static final int MAX_CHARGES = 4;
    public static final int RECHARGE_TICKS = 100;
    public RemoteItem(Properties properties) {
        super(properties);
    }
    public static int getCharges(ItemStack stack) {
        if (!stack.hasTag() || !Objects.requireNonNull(stack.getTag()).contains("Charges")) {
            return MAX_CHARGES;
        }
        return stack.getTag().getInt("Charges");
    }
    public static void setCharges(ItemStack stack, int charges) {
        stack.getOrCreateTag().putInt("Charges", Math.max(0, Math.min(MAX_CHARGES, charges)));
    }
    public static int getRechargeTimer(ItemStack stack) {
        return stack.getOrCreateTag().getInt("RechargeTimer");
    }
    public static void setRechargeTimer(ItemStack stack, int timer) {
        stack.getOrCreateTag().putInt("RechargeTimer", timer);
    }
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        if (slotChanged) return true;
        return oldStack.getItem() != newStack.getItem();
    }
    @Override
    public @NotNull UseAnim getUseAnimation(@NotNull ItemStack stack) {
        return UseAnim.NONE;
    }
    @Override
    public @NotNull Component getName(@NotNull ItemStack stack) {
        return Component.translatable(this.getDescriptionId(stack)).withStyle(WKArtifacts.DeltaStyle);
    }
    @Override
    public void appendHoverText(@NotNull ItemStack stack, Level level, List<Component> tooltipComponents, @NotNull TooltipFlag isAdvanced) {
        int charges = getCharges(stack);
        Component keyComponent = Component.translatable("key.wkartifacts.remote_mode");
        tooltipComponents.add(Component.translatable("item.wkartifacts.DeltaPeriphery").withStyle(WKArtifacts.DeltaStyle)
                .append(Component.literal("  ")
                        .append(Component.translatable("item.wkartifacts.remote.designation")).withStyle(WKArtifacts.DeltaStyle)));
        tooltipComponents.add(Component.translatable("item.wkartifacts.remote.desc.1"));
        tooltipComponents.add(Component.translatable("item.wkartifacts.remote.desc.2", keyComponent));
        tooltipComponents.add(Component.literal("§7Charges: §e" + charges + "/" + MAX_CHARGES));
        super.appendHoverText(stack, level, tooltipComponents, isAdvanced);
    }
    @Override
    public void inventoryTick(@NotNull ItemStack stack, Level level, @NotNull Entity entity, int slotId, boolean isSelected) {
        if (!level.isClientSide && entity instanceof Player player) {
            int charges = getCharges(stack);
            if (charges < MAX_CHARGES) {
                int timer = getRechargeTimer(stack) + 1;
                if (timer >= RECHARGE_TICKS) {
                    setCharges(stack, charges + 1);
                    setRechargeTimer(stack, 0);
                    level.playSound(null, player.getX(), player.getY(), player.getZ(),
                            WKArtifacts.REMOTE_RECHARGE.get(), SoundSource.PLAYERS, 0.2F, 1.0F);
                } else {
                    setRechargeTimer(stack, timer);
                }
            } else {
                setRechargeTimer(stack, 0);
            }
        }
        updateRemoteGlint(stack);
        super.inventoryTick(stack, level, entity, slotId, isSelected);
    }
    @Override
    public int getUseDuration(@NotNull ItemStack stack) {
        return 72000;
    }
    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, Player player, @NotNull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (PeripheryEvents.peripheryCheck(player,PeripheryEvents.Periphery.RHO)) {
            if (level.isClientSide) {
                player.displayClientMessage(
                        Component.literal("§4UNWISE DECISION."),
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
        boolean glitchMode = stack.getOrCreateTag().getBoolean("GlitchMode");
        int charges = getCharges(stack);
        if (glitchMode) {
            if (charges < 2) {
                if (level.isClientSide) {
                    level.playSound(player, player.getX(), player.getY(), player.getZ(),
                            WKArtifacts.REMOTE_EMPTY.get(), SoundSource.PLAYERS, 0.8F, 0.8F);
                }
                return InteractionResultHolder.fail(stack);
            }
            if (!level.isClientSide) {
                for (int i = -1; i <= 1; i++) {
                    RemoteRebarEntity rebar = new RemoteRebarEntity(level, player);
                    Vec3 look = player.getLookAngle();
                    Vec3 spreadLook = look.add(i * 0.1, 0, (i % 2 == 0 ? 1 : -1) * 0.05).normalize();
                    rebar.shoot(spreadLook.x, spreadLook.y, spreadLook.z, 2.5F, 1.0F);
                    level.addFreshEntity(rebar);
                }
                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        WKArtifacts.REMOTE_REBAR_THROW.get(),
                        SoundSource.PLAYERS, 1.0F, 1.8F);
                setCharges(stack, charges - 2);
            }
            player.getCooldowns().addCooldown(this, 15);
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        }
        if (charges < 1) {
            if (level.isClientSide) {
                level.playSound(player, player.getX(), player.getY(), player.getZ(),
                        WKArtifacts.REMOTE_EMPTY.get(), SoundSource.PLAYERS, 0.8F, 0.8F);
            }
            return InteractionResultHolder.fail(stack);
        }
        player.startUsingItem(hand);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                WKArtifacts.REMOTE_ACTIVATE.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
        if (level.isClientSide) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.zooi.wkartifacts.client.ClientSoundHandler.playRemoteLoop(player, this));
        }

        return InteractionResultHolder.consume(stack);
    }
    @Override
    public void onUseTick(@NotNull Level level, @NotNull LivingEntity entity, @NotNull ItemStack stack, int count) {
        if (entity instanceof Player player) {
            Vec3 targetPos = getTargetLocation(level, player);
            if (level.isClientSide) {
                DustParticleOptions whiteMarker = new DustParticleOptions(new Vector3f(1.0F, 1.0F, 1.0F), 2.5F);
                level.addParticle(whiteMarker, targetPos.x, targetPos.y + 0.1D, targetPos.z, 0, 0, 0);
            }
        }
    }
    @Override
    public void releaseUsing(@NotNull ItemStack stack, Level level, @NotNull LivingEntity entity, int timeLeft) {
        if (!level.isClientSide && entity instanceof Player player) {
            int charges = getCharges(stack);
            if (charges <= 0) return;
            Vec3 targetPos = getTargetLocation(level, player);
            RemoteNodeEntity node = new RemoteNodeEntity(level, targetPos.x, targetPos.y, targetPos.z, player);
            level.addFreshEntity(node);
            setCharges(stack, charges - 1);
        }
    }
    private Vec3 getTargetLocation(Level level, Player player) {
        Vec3 eyePos = player.getEyePosition();
        Vec3 lookVec = player.getLookAngle();
        double reachDistance = 4.25D;
        Vec3 targetVec = eyePos.add(lookVec.scale(reachDistance));
        BlockHitResult blockHit = level.clip(new ClipContext(
                eyePos, targetVec, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player
        ));
        if (blockHit.getType() != HitResult.Type.MISS) {
            return blockHit.getLocation();
        }
        return targetVec;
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
        updateRemoteGlint(stack);
        return stack;
    }
    public static void updateRemoteGlint(ItemStack stack) {
        int charges = RemoteItem.getCharges(stack);
        int currentCharges = stack.getOrCreateTag().getInt("GlintCharges");
        if (CustomGlint.has(stack) && currentCharges == charges) {
            return;
        }
        stack.getOrCreateTag().putInt("GlintCharges", charges);
        int[] colors = getColors(charges);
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
    private static int @NotNull [] getColors(int charges) {
        int primaryColor;
        int secondaryColor;
        switch (charges) {
            case 4 -> {
                primaryColor   = 0xFF87E0C8;
                secondaryColor = 0xFFCDFFF1;
            }
            case 3 -> {
                primaryColor   = 0xFF66D8B8;
                secondaryColor = 0xFF87E0C8;
            }
            case 2 -> {
                primaryColor   = 0xFFFFC23D;
                secondaryColor = 0xFFFFE885;
            }
            case 1 -> {
                primaryColor   = 0xFFFF8A3D;
                secondaryColor = 0xFFFF3C3C;
            }
            default -> {
                primaryColor   = 0xFFFF0000;
                secondaryColor = 0xFF7A0000;
            }
        }
        return new int[]{ primaryColor, secondaryColor };
    }
}