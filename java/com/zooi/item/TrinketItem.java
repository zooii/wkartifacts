package com.zooi.wkartifacts.item;
import com.zooi.wkartifacts.WKArtifacts;
import com.zooi.wkartifacts.event.TrinketEvents;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.tunamods.customglint.common.CustomGlint;
import org.jetbrains.annotations.NotNull;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import static com.zooi.wkartifacts.item.PouchItem.loadCustomStack;
public class TrinketItem extends Item {
    public enum TrinketType {
        THE_BETA, MOON_ROCKS, CARABINER, CHALK, EMPLOYEE_ID,
        MASS_DAMPER, HELMET, CLIMBING_SHOES, YEARNING_PHOTO,
        TRINKET_GOLD_NUGGET, CALMING_BUDDY, TRINKET_POUCH,
        HEAD_LAMP, PULSE_PUMP
    }
    private final TrinketType type;
    public TrinketItem(TrinketType type, Properties properties) {
        super(properties.stacksTo(1));
        this.type = type;
    }
    public TrinketType getType() {
        return type;
    }
    public static void applyTrinketGlint(ItemStack stack) {
        int[] purpleColors = new int[]{ 0xFF8A2BE2, 0xFF4B0082, 0xFFDA70D6 };
        CustomGlint.write(
                stack,
                CustomGlint.AURORA,
                purpleColors,
                0.8f,
                true,
                1.0f,
                false
        );
        CustomGlint.setGlowColors(stack, new int[]{ 0xFFA020F0, 0xFFD8BFD8 });
    }
    @Override
    public void inventoryTick(@NotNull ItemStack stack, Level level, @NotNull Entity entity, int slot, boolean isSelected) {
        if (level.isClientSide && !CustomGlint.has(stack)) {
            applyTrinketGlint(stack);
        }
        if (!(entity instanceof Player player)) return;
        int count = TrinketEvents.getTrinketCount(player, this.type);
        double multiplier = TrinketEvents.getDiminishingMultiplier(count);
        // SERVER ONLY TICKS
        if (!level.isClientSide) {
            switch (type) {
                case HEAD_LAMP -> {
                    int mode = stack.getOrCreateTag().getInt("HeadlampMode");
                    if (mode == 0 || mode == 1) { // 0 = ON, 1 = NV ONLY
                        player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 300, 0, false, false, false));
                    }
                }
                case CALMING_BUDDY -> {
                    float thresholdDistance = (float) (8.0f / multiplier);
                    if (player.fallDistance > thresholdDistance && !player.hasEffect(MobEffects.SLOW_FALLING)) {
                        player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, (int)(100 * multiplier), 0, false, false, false));
                        float pitch = 0.95f + player.getRandom().nextFloat() * 0.10f;
                        level.playSound(null, player.getX(), player.getY(), player.getZ(), WKArtifacts.CB_ACTIVATE.get(), SoundSource.PLAYERS, 1.0f, pitch);
                    }
                }
                case PULSE_PUMP -> {
                    // once a second: above 80% bleeds back to 80%, between 45% and 80% bleeds down to 45%
                    if (player.tickCount % 20 == 0) {
                        float c = stack.getOrCreateTag().getFloat("Charge");
                        if (c > TrinketEvents.PUMP_FULL) {
                            stack.getOrCreateTag().putFloat("Charge", Math.max(TrinketEvents.PUMP_FULL, c - 6.0f));
                        } else if (c > TrinketEvents.PUMP_READY) {
                            stack.getOrCreateTag().putFloat("Charge", Math.max(TrinketEvents.PUMP_READY, c - 1.0f));
                        }
                    }
                }
            }
        }
        // PHYSICS TICKS
        if (level.isClientSide) {
            if (Objects.requireNonNull(type) == TrinketType.CLIMBING_SHOES) {
                Vec3 motion = player.getDeltaMovement();
                double CSMult = 1.0 + Math.log10(count) * 1.4;
                double wallBoost = 0.28 * CSMult;
                if (player.horizontalCollision) {
                    player.setDeltaMovement(motion.x, wallBoost, motion.z);
                    player.fallDistance = 0.0f;
                }
            }
        }
    }
    @Override
    public void appendHoverText(@NotNull ItemStack stack, Level level, @NotNull List<Component> tooltipComponents, @NotNull TooltipFlag isAdvanced) {
        String keyName = this.type.name().toLowerCase(Locale.ROOT);
        String flavorKey = "item.wkartifacts." + keyName + ".flavor";
        Component flavor = Component.translatable(flavorKey);
        if (!flavor.getString().equals(flavorKey)) {
            tooltipComponents.add(Component.literal("§7" + flavor.getString() + "§r"));
        }
        Player player = null;
        if (level != null && level.isClientSide) {
            player = getClientPlayer();
        }
        int count = (player != null) ? TrinketEvents.getTrinketCount(player, this.type) : 1;
        if (count <= 0) count = stack.getCount();
        double multiplier = TrinketEvents.getDiminishingMultiplier(count);
        String descKey = "item.wkartifacts." + keyName + ".desc";
        Component desc;
        switch (this.type) {
            case CARABINER -> {
                double speedMultiplier = 1.0 + multiplier;
                double aerialMultiplier = speedMultiplier * (2.5 * multiplier);
                desc = Component.translatable(descKey,
                        String.format(Locale.ROOT, "%.1f", speedMultiplier),
                        String.format(Locale.ROOT, "%.1f", aerialMultiplier),
                        count);
            }
            case HELMET -> {
                int damageReduction = (int) Math.round((1.0 - Math.max(0.60, 1.0 - (0.15 * multiplier))) * 100);
                int kbResistance = (int) Math.round(Math.min(1.0, 0.5 * multiplier) * 100);
                desc = Component.translatable(descKey, damageReduction, kbResistance, count);
            }
            case CLIMBING_SHOES -> {
                int wallClimbSpeed = (int) Math.round((1.0 + Math.log10(count) * 1.4) * 100.0);
                desc = Component.translatable(descKey, wallClimbSpeed, count);
            }
            case EMPLOYEE_ID, CHALK, HEAD_LAMP, TRINKET_POUCH -> {
                desc = Component.translatable(descKey);
            }
            case MOON_ROCKS -> {
                double moonMult = Math.sqrt(multiplier);
                int gravReduc = (int) Math.round(Math.min(0.75D, 0.35D * moonMult) * 100.0D);
                int fallReduc = (int) Math.round(Math.min(0.60D, 0.15D * Math.sqrt(multiplier)) * 100.0D);
                desc = Component.translatable(descKey,gravReduc,fallReduc,count);
            }
            case TRINKET_GOLD_NUGGET, MASS_DAMPER -> {
                int modifier = (int) Math.round(multiplier * 100);
                desc = Component.translatable(descKey, modifier, count);
            }
            case THE_BETA -> {
                double reachBoost = 2.5 * multiplier;
                double pickupRange = 4.0 * multiplier;
                desc = Component.translatable(descKey, String.format(Locale.ROOT, "%.1f", reachBoost), String.format(Locale.ROOT, "%.1f", pickupRange), count);
            }
            case YEARNING_PHOTO -> {
                int speedPercent = (int) Math.round((0.02 * multiplier) * 1000);
                desc = Component.translatable(descKey, speedPercent, count);
            }
            case CALMING_BUDDY -> {
                double fallheight = 8.0F/multiplier;
                double duration = 5 * multiplier;
                desc = Component.translatable(descKey,String.format(Locale.ROOT,"%.1f",fallheight),String.format(Locale.ROOT,"%.1f",duration), count);
            }
            case PULSE_PUMP -> desc = Component.translatable(descKey, (int) TrinketEvents.getPumpCharge(stack), count);
            default -> desc = Component.translatable(descKey, count);
        }
        if (!desc.getString().equals(descKey)) {
            tooltipComponents.add(Component.literal("§9" + desc.getString()));
        }
        if (this.type == TrinketType.HEAD_LAMP) {
            int mode = stack.getOrCreateTag().getInt("HeadlampMode");
            String modeText = switch (mode) {
                case 0 -> "§aMode: ON (Sonar + Night Vision)";
                case 1 -> "§eMode: Night Vision Only";
                default -> "§cMode: OFF";
            };
            tooltipComponents.add(Component.literal(modeText));
        }
        if (this.type == TrinketType.TRINKET_POUCH) {
            ListTag items = stack.getTag() != null ? stack.getTag().getList("Items", Tag.TAG_COMPOUND) : new ListTag();
            if (!items.isEmpty()) {
                ItemStack stored = loadCustomStack(items.getCompound(0));
                tooltipComponents.add(Component.literal("§7Stored: §f" + stored.getCount() + "x " + stored.getHoverName().getString()));
            }
        }
        super.appendHoverText(stack, level, tooltipComponents, isAdvanced);
    }
    @Override
    public boolean isBarVisible(@NotNull ItemStack stack) {
        return type == TrinketType.PULSE_PUMP ? TrinketEvents.getPumpCharge(stack) > 0.0f : super.isBarVisible(stack);
    }

    @Override
    public int getBarWidth(@NotNull ItemStack stack) {
        return type == TrinketType.PULSE_PUMP ? Math.round(13.0f * TrinketEvents.getPumpCharge(stack) / 100.0f) : super.getBarWidth(stack);
    }

    @Override
    public int getBarColor(@NotNull ItemStack stack) {
        if (type != TrinketType.PULSE_PUMP) return super.getBarColor(stack);
        float c = TrinketEvents.getPumpCharge(stack);
        return c >= TrinketEvents.PUMP_FULL ? 0x7DFFEA : c >= TrinketEvents.PUMP_READY ? 0x4FFFD3 : 0x55777A;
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
    public boolean canApplyAtEnchantingTable(ItemStack stack, net.minecraft.world.item.enchantment.Enchantment enchantment) {
        return false;
    }
    @Override
    public @NotNull ItemStack getDefaultInstance() {
        ItemStack stack = super.getDefaultInstance();
        applyTrinketGlint(stack);
        return stack;
    }
    @Override
    public net.minecraft.world.@NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, Player player, net.minecraft.world.@NotNull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (TrinketEvents.isInRhoChallenge(player)) {
            if (level.isClientSide) {
                player.displayClientMessage(
                        Component.literal("§cA strange force prevents you from using this."),
                        true
                );
            }
            return net.minecraft.world.InteractionResultHolder.fail(stack);
        }
        switch (this.type) {
            case CALMING_BUDDY -> {
                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        WKArtifacts.CB_ACTIVATE.get(), SoundSource.PLAYERS, 1.0f, 1.2f);
                player.getCooldowns().addCooldown(this, 10);
                return net.minecraft.world.InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
            }
            case HEAD_LAMP -> {
                if (!level.isClientSide) {
                    int currentMode = stack.getOrCreateTag().getInt("HeadlampMode");
                    int newMode = (currentMode + 1) % 3;
                    stack.getOrCreateTag().putInt("HeadlampMode", newMode);

                    String modeMessage = switch (newMode) {
                        case 0 -> "§aHead Lamp: ON (Sonar + Night Vision)";
                        case 1 -> "§eHead Lamp: Night Vision only";
                        default -> "§cHead Lamp: OFF";
                    };
                    player.displayClientMessage(Component.literal(modeMessage), true);
                    level.playSound(null, player.getX(), player.getY(), player.getZ(),
                            net.minecraft.sounds.SoundEvents.LEVER_CLICK, SoundSource.PLAYERS, 0.6f, newMode == 2 ? 0.8f : 1.2f);
                }
                return net.minecraft.world.InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
            }
            case PULSE_PUMP -> {
                if (!level.isClientSide) {
                    float charge = Math.min(100.0f, TrinketEvents.getPumpCharge(stack) + 15.0f); // each crank adds 15%
                    stack.getOrCreateTag().putFloat("Charge", charge);
                    level.playSound(null, player.getX(), player.getY(), player.getZ(), WKArtifacts.PP_CHARGE.get(),
                            SoundSource.PLAYERS, 0.45f, 0.7f + charge / 100.0f * 0.9f);
                    player.displayClientMessage(Component.literal("PULSE: " + (int) charge + "%"), true);
                }
                player.getCooldowns().addCooldown(this, 5);
                return net.minecraft.world.InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
            }
        }
        return super.use(level, player, hand);
    }
    @OnlyIn(Dist.CLIENT)
    private static Player getClientPlayer() {
        return net.minecraft.client.Minecraft.getInstance().player;
    }
}