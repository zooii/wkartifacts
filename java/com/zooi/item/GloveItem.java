package com.zooi.wkartifacts.item;
import com.zooi.wkartifacts.WKArtifacts;
import com.zooi.wkartifacts.event.PeripheryEvents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.fml.DistExecutor;
import net.tunamods.customglint.common.CustomGlint;
import org.jetbrains.annotations.NotNull;
import org.joml.Vector3f;

import java.util.List;
import java.util.UUID;
public class GloveItem extends Item {
    public static final int MAX_CHARGE = 400;
    public static final int LOCKOUT_THRESHOLD = 200;
    public static final double HORIZONTAL_AIR_SPEED = 0.35;
    public static final double UPWARD_THRUST = 0.28;
    public static final double DOWNWARD_SLAM = -0.85;
    public static final double GRAVITY_REDUCTION = -0.80;
    private static final UUID GLOVE_GRAVITY_MODIFIER = UUID.fromString("d71c1b3f-18e3-4c54-91fa-4f24d7756f1a");
    public GloveItem(Properties properties) {
        super(properties.durability(MAX_CHARGE));
    }
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged;
    }
    @Override
    public @NotNull Component getName(@NotNull ItemStack stack) {
        return Component.translatable(this.getDescriptionId(stack)).withStyle(WKArtifacts.DeltaStyle);
    }
    @Override
    public void appendHoverText(@NotNull ItemStack stack, Level level, List<Component> tooltipComponents, @NotNull TooltipFlag isAdvanced) {
        tooltipComponents.add(Component.translatable("item.wkartifacts.DeltaPeriphery").withStyle(WKArtifacts.DeltaStyle)
                .append(Component.literal("  ").append(Component.translatable("item.wkartifacts.glove.designation")).withStyle(WKArtifacts.DeltaStyle)));
        tooltipComponents.add(Component.translatable("item.wkartifacts.glove.desc"));
        super.appendHoverText(stack, level, tooltipComponents, isAdvanced);
    }
    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, Player player, @NotNull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        CompoundTag tag = stack.getOrCreateTag();
        boolean isLockedOut = tag.getBoolean("LockedOut");
        if (PeripheryEvents.peripheryCheck(player, PeripheryEvents.Periphery.RHO)) {
            if (level.isClientSide) {
                player.displayClientMessage(
                        Component.literal("§4USE YOUR FLESH. NOT YOUR TOOLS."),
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
        if (isLockedOut) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    WKArtifacts.GLOVE_LOWCHARGE.get(), SoundSource.PLAYERS, 0.7F, 1.0F);
            if (!level.isClientSide) {
                player.displayClientMessage(Component.literal("§cIt doesn't seem to activate.."), true);
            }
            return InteractionResultHolder.fail(stack);
        }
        boolean isActive = tag.getBoolean("Active");
        boolean newState = !isActive;
        tag.putBoolean("Active", newState);
        if (newState) {
            if (level.isClientSide) {
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.zooi.wkartifacts.client.ClientSoundHandler.playGloveLoop(player));
            }
        } else {
            deactivateGlove(stack, level, player);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
    @Override
    public void inventoryTick(@NotNull ItemStack stack, @NotNull Level level, @NotNull Entity entity, int slot, boolean isSelected) {
        if (!(entity instanceof Player player)) return;
        boolean inMainhand = player.getMainHandItem() == stack;
        boolean inOffhand = player.getOffhandItem() == stack;
        boolean isHeld = inMainhand || inOffhand;
        CompoundTag tag = stack.getOrCreateTag();
        boolean isActive = tag.getBoolean("Active");
        if (isActive && !isHeld) {
            deactivateGlove(stack, level, player);
            isActive = false;
        }
        if (isActive) {
            int currentCharge = getCharge(stack);
            boolean wasAboveThreshold = currentCharge >= LOCKOUT_THRESHOLD;
            if (currentCharge > 0) {
                setCharge(stack, currentCharge - 1);
            } else {
                tag.putBoolean("LockedOut", true);
                deactivateGlove(stack, level, player);
                return;
            }
            int newCharge = getCharge(stack);
            if (wasAboveThreshold && newCharge < LOCKOUT_THRESHOLD) {
                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        WKArtifacts.GLOVE_LOWCHARGE.get(), SoundSource.PLAYERS, 0.8F, 1.0F);
            }
            applyGravityModifier(player);
            Vec3 movement = Vec3.ZERO;
            if (player.zza != 0 || player.xxa != 0) {
                Vec3 forward = player.getLookAngle().normalize();
                Vec3 right = new Vec3(forward.z, 0.0, -forward.x);
                if (right.lengthSqr() > 0.0001) {
                    right = right.normalize();
                }
                movement = forward.scale(player.zza)
                        .add(right.scale(player.xxa));
                if (movement.lengthSqr() > 0.0001) {
                    movement = movement.normalize().scale(HORIZONTAL_AIR_SPEED);
                }
            }
            double finalX = movement.x;
            double finalY = movement.y;
            double finalZ = movement.z;
            if (isAscending(player)) {
                finalY = UPWARD_THRUST;
                player.fallDistance = 0.0F;
            }
            else if (player.isCrouching()) {
                finalY = DOWNWARD_SLAM;
                player.fallDistance = 0.0F;
            }
            else if (player.zza == 0 && player.xxa == 0) {
                finalY = 0;
            }
            player.setDeltaMovement(finalX, finalY, finalZ);
            player.hurtMarked = true;
            // --- PARTICLES ---
            if (!level.isClientSide) {
                if (player.isCrouching() && level instanceof ServerLevel serverLevel) {
                    serverLevel.sendParticles(ParticleTypes.CLOUD,
                            player.getX(), player.getY() + 0.2, player.getZ(),
                            2, 0.1, 0.1, 0.1, 0.02);
                }
                if (newCharge < LOCKOUT_THRESHOLD && level instanceof ServerLevel serverLevel) {
                    Vec3 handPos = player.position().add(player.getLookAngle().scale(0.3)).add(0, 1.0, 0);
                    DustParticleOptions darkBlueParticles = new DustParticleOptions(new Vector3f(0.1F, 0.05F, 0.4F), 1.2F);
                    serverLevel.sendParticles(darkBlueParticles, handPos.x, handPos.y, handPos.z, 2, 0.1, 0.1, 0.1, 0.01);
                }
            }
        } else {
            removeGravityModifier(player);
            if (!level.isClientSide && level.getGameTime() % 20 == 0) {
                int currentCharge = getCharge(stack);
                if (currentCharge < MAX_CHARGE) {
                    int newCharge = Math.min(MAX_CHARGE, currentCharge + 10);
                    setCharge(stack, newCharge);
                    boolean isLockedOut = tag.getBoolean("LockedOut");
                    if (isLockedOut && newCharge >= LOCKOUT_THRESHOLD) {
                        tag.putBoolean("LockedOut", false);
                        level.playSound(null, entity.getX(), entity.getY(), entity.getZ(),
                                WKArtifacts.GLOVE_RECHARGED.get(), SoundSource.PLAYERS, 0.4F, 1.0F);
                    }
                }
            }
        }
        updateGlintState(stack);
        super.inventoryTick(stack, level, entity, slot, isSelected);
    }
    private boolean isAscending(Player player) {
        if (player.level().isClientSide) {
            boolean[] result = new boolean[1];
            net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(
                    net.minecraftforge.api.distmarker.Dist.CLIENT,
                    () -> () -> result[0] = com.zooi.wkartifacts.client.ClientSoundHandler.isJumpKeyDown()
            );
            return result[0];
        }
        return player.getDeltaMovement().y > 0;
    }
    private void deactivateGlove(ItemStack stack, Level level, Player player) {
        stack.getOrCreateTag().putBoolean("Active", false);
        removeGravityModifier(player);
        if (getCharge(stack) < LOCKOUT_THRESHOLD) {
            stack.getOrCreateTag().putBoolean("LockedOut", true);
        }
        if (level.isClientSide) {
            net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(
                    net.minecraftforge.api.distmarker.Dist.CLIENT,
                    () -> () -> com.zooi.wkartifacts.client.ClientSoundHandler.stopGloveLoop()
            );
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                WKArtifacts.GLOVE_DEACTIVATE.get(), SoundSource.PLAYERS, 0.8F, 1.0F);
        updateGlintState(stack);
    }
    public static int getCharge(ItemStack stack) {
        return MAX_CHARGE - stack.getDamageValue();
    }

    public static void setCharge(ItemStack stack, int charge) {
        stack.setDamageValue(MAX_CHARGE - Mth.clamp(charge, 0, MAX_CHARGE));
    }
    private void applyGravityModifier(Player player) {
        AttributeInstance gravityAttr = player.getAttribute(ForgeMod.ENTITY_GRAVITY.get());
        if (gravityAttr != null && gravityAttr.getModifier(GLOVE_GRAVITY_MODIFIER) == null) {
            gravityAttr.addTransientModifier(new AttributeModifier(
                    GLOVE_GRAVITY_MODIFIER, "Glove Gravity Reduction", GloveItem.GRAVITY_REDUCTION, AttributeModifier.Operation.MULTIPLY_BASE
            ));
        }
    }
    private void removeGravityModifier(Player player) {
        AttributeInstance gravityAttr = player.getAttribute(ForgeMod.ENTITY_GRAVITY.get());
        if (gravityAttr != null && gravityAttr.getModifier(GLOVE_GRAVITY_MODIFIER) != null) {
            gravityAttr.removeModifier(GLOVE_GRAVITY_MODIFIER);
        }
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
        updateGlintState(stack);
        return stack;
    }
    public static void updateGlintState(ItemStack stack) {
        CompoundTag tag = stack.getOrCreateTag();
        boolean isActive = tag.getBoolean("Active");
        boolean isLockedOut = tag.getBoolean("LockedOut");
        boolean aboveHalf = getCharge(stack) >= LOCKOUT_THRESHOLD;

        // 0 = Delta Teal (Any state >= 50%)
        // 1 = Blue       (Active && < 50%)
        // 2 = Red        (Inactive/LockedOut && < 50%)
        int targetMode;
        if (aboveHalf) {
            targetMode = 0;
        } else if (isActive && !isLockedOut) {
            targetMode = 1;
        } else {
            targetMode = 2;
        }

        if (tag.contains("GlintMode") && tag.getInt("GlintMode") == targetMode && CustomGlint.has(stack)) {
            return;
        }
        tag.putInt("GlintMode", targetMode);

        switch (targetMode) {
            case 2 -> { // Inactive / Locked out below 50%: Red
                CustomGlint.write(
                        stack,
                        CustomGlint.AURORA,
                        new int[]{ 0xFFFF2222, 0xFF880000 },
                        1.0f,
                        true,
                        1.0f,
                        false
                );
                CustomGlint.setGlowColors(stack, new int[]{ 0xFFFF4444, 0xFFFF0000 });
            }
            case 1 -> { // Active below 50%: Existing Blue
                CustomGlint.write(
                        stack,
                        CustomGlint.AURORA,
                        new int[]{ 0xFF00C8FF, 0xFF0033FF },
                        1.0f,
                        true,
                        1.0f,
                        false
                );
                CustomGlint.setGlowColors(stack, new int[]{ 0xFF00E1FF, 0xFF0088FF });
            }
            default -> { // Above 50% (Active or Inactive): Delta Teal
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
        }
    }
}