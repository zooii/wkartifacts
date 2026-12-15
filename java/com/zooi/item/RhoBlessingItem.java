package com.zooi.wkartifacts.item;
import com.zooi.wkartifacts.WKArtifacts;
import com.zooi.wkartifacts.event.RhoBlessingEvents;
import net.tunamods.customglint.common.CustomGlint;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import java.util.List;
import java.util.Locale;
import java.util.Random;
public class RhoBlessingItem extends Item {
    public enum BlessingTier { LESSER, GREATER }
    public enum BlessingType {
        NEEDLES(BlessingTier.LESSER, 5),
        PARANOIA(BlessingTier.LESSER, 5),
        TERROR(BlessingTier.LESSER, 5),
        OVERWHELMED(BlessingTier.GREATER, -1),
        JUDGEMENT(BlessingTier.GREATER, 1);
        private final BlessingTier tier;
        private final int maxLevel;
        BlessingType(BlessingTier tier, int maxLevel) {
            this.tier = tier;
            this.maxLevel = maxLevel;
        }
        public BlessingTier getTier() { return tier; }
        public int getMaxLevel() { return maxLevel; }
    }
    private final BlessingType blessingType;
    public RhoBlessingItem(Properties properties, BlessingType blessingType) {
        super(properties.stacksTo(1));
        this.blessingType = blessingType;
    }
    public BlessingType getBlessingType() {
        return blessingType;
    }
    public static void applyRhoGlint(ItemStack stack, BlessingTier tier) {
        if (tier == BlessingTier.GREATER) {
            CustomGlint.write(
                    stack,
                    CustomGlint.AURORA,
                    new int[]{ 0xFF880000, 0xFF440000, 0xFFAA0000 },
                    1.2f,
                    true,
                    1.5f,
                    false
            );
            CustomGlint.setGlowColors(stack, new int[]{ 0xFFAA0000, 0xFF660000 });
        } else {
            CustomGlint.write(
                    stack,
                    CustomGlint.AURORA,
                    new int[]{ 0xFFAA0000, 0xFF550000 },
                    0.8f,
                    true,
                    1.0f,
                    false
            );
            CustomGlint.setGlowColors(stack, new int[]{ 0xFF880000, 0xFF440000 });
        }
    }
    @Override
    public void inventoryTick(@NotNull ItemStack stack, Level level, net.minecraft.world.entity.@NotNull Entity entity, int slotId, boolean isSelected) {
        if (level.isClientSide && !CustomGlint.has(stack)) {
            applyRhoGlint(stack, getBlessingType().getTier());
        }
        super.inventoryTick(stack, level, entity, slotId, isSelected);
    }
    public static ItemStack getRandomBlessingForTier(BlessingTier tier) {
        Random rand = new Random();
        ItemStack stack;
        if (tier == BlessingTier.GREATER) {
            stack = rand.nextBoolean() ?
                    new ItemStack(com.zooi.wkartifacts.WKArtifacts.BLESSING_OVERWHELMED.get()) :
                    new ItemStack(com.zooi.wkartifacts.WKArtifacts.BLESSING_JUDGEMENT.get());
        } else {
            int roll = rand.nextInt(3);
            stack = switch (roll) {
                case 0 -> new ItemStack(com.zooi.wkartifacts.WKArtifacts.BLESSING_NEEDLES.get());
                case 1 -> new ItemStack(com.zooi.wkartifacts.WKArtifacts.BLESSING_PARANOIA.get());
                default -> new ItemStack(com.zooi.wkartifacts.WKArtifacts.BLESSING_TERROR.get());
            };
        }
        applyRhoGlint(stack, tier);
        return stack;
    }
    @Override
    public @NotNull Component getName(@NotNull ItemStack stack) {
        return Component.translatable(this.getDescriptionId(stack)).withStyle(WKArtifacts.RhoStyle);
    }
    @Override
    public @NotNull ItemStack getDefaultInstance() {
        ItemStack stack = super.getDefaultInstance();
        applyRhoGlint(stack, this.blessingType.getTier());
        return stack;
    }
    @Override
    public void appendHoverText(@NotNull ItemStack stack, Level level, @NotNull List<Component> tooltipComponents, @NotNull TooltipFlag isAdvanced) {
        String keyName = "blessing_" + this.blessingType.name().toLowerCase(Locale.ROOT);
        tooltipComponents.add(Component.translatable("item.wkartifacts.RhoPeriphery").withStyle(WKArtifacts.RhoStyle));
        Player player = null;
        if (level != null && level.isClientSide) {
            player = net.minecraftforge.fml.DistExecutor.unsafeCallWhenOn(
                    net.minecraftforge.api.distmarker.Dist.CLIENT,
                    () -> () -> net.minecraft.client.Minecraft.getInstance().player
            );
        }
        int count = (player != null) ? RhoBlessingEvents.getBlessingLevel(player, this.blessingType) : 1;
        if (count <= 0) count = stack.getCount();
        String flavorKey = "item.wkartifacts." + keyName + ".flavor";
        Component flavor = Component.translatable(flavorKey);
        if (!flavor.getString().equals(flavorKey)) {
            tooltipComponents.add(Component.literal("§7" + flavor.getString() + "§r"));
        }
        String descKey = "item.wkartifacts." + keyName + ".desc";
        Component desc = getDesc(count, descKey);
        if (!desc.getString().equals(descKey)) {
            tooltipComponents.add(Component.literal("§9" + desc.getString()));
        }
        super.appendHoverText(stack, level, tooltipComponents, isAdvanced);
    }
    private @NotNull Component getDesc(int count, String descKey) {
        double mult = RhoBlessingEvents.getDiminishingMultiplier(count);
        Component desc;
        switch (this.blessingType) {
            case NEEDLES -> {
                double reflectDamage = 2.0D * mult;
                desc = Component.translatable(descKey, String.format(Locale.ROOT, "%.1f", reflectDamage), count, this.blessingType.getMaxLevel());
            }
            case PARANOIA -> {
                int damageReduction = (int) Math.round(Math.min(0.75D, 0.15D * mult) * 100.0D);
                desc = Component.translatable(descKey, damageReduction, count, this.blessingType.getMaxLevel());
            }
            case TERROR -> {
                double speedPercent = 8.0D * mult;
                desc = Component.translatable(descKey, String.format(Locale.ROOT, "%.1f", speedPercent), count, this.blessingType.getMaxLevel());
            }
            case OVERWHELMED -> {
                double maxSpeedBonus = 75.0D * mult;
                desc = Component.translatable(descKey, String.format(Locale.ROOT, "%.0f", maxSpeedBonus), count);
            }
            case JUDGEMENT -> desc = Component.translatable(descKey);
            default -> desc = Component.translatable(descKey, count);
        }
        return desc;
    }
}