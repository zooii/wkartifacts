package com.zooi.wkartifacts.item;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.tunamods.customglint.common.CustomGlint;
import org.jetbrains.annotations.NotNull;
public class PeripheryMaterialItem extends Item {
    private final MaterialType type;
    public PeripheryMaterialItem(MaterialType type, Properties properties) {
        super(properties);
        this.type = type;
    }
    public enum MaterialType {
        STRANGE_DISK(
                "#F069F7",
                new int[]{0xFF8A2BE2, 0xFF4B0082, 0xFFDA70D6},
                new int[]{0xFFA020F0, 0xFFD8BFD8}
        ),
        ERSATZ_MATTER(
                "#4FFFD3",
                new int[]{0xFF00FFFF, 0xFF0088AA},
                new int[]{0xFF00FFFF, 0xFF66FFFF}
        ),
        DARK_MATTER(
                "#372F77",
                new int[]{0xFF111111, 0xFF000000},
                new int[]{0xFF333333, 0xFF111111}
        ),
        SACRIFICIAL_DUE(
                "#AA0000",
                new int[]{0xFFFF0000, 0xFF550000},
                new int[]{0xFFFF2222, 0xFF880000}
        );
        private final String nameColor;
        private final int[] glintColors;
        private final int[] glowColors;

        MaterialType(
                String nameColor,
                int[] glintColors,
                int[] glowColors
        ) {
            this.nameColor = nameColor;
            this.glintColors = glintColors;
            this.glowColors = glowColors;
        }

        public String getNameColor() {
            return nameColor;
        }

        public int[] getGlintColors() {
            return glintColors;
        }

        public int[] getGlowColors() {
            return glowColors;
        }
    }
    public static void applyCustomGlint(ItemStack stack, MaterialType type) {
        CustomGlint.write(
                stack,
                CustomGlint.AURORA,
                type.getGlintColors(),
                0.8f,
                true,
                1.0f,
                false
        );
        CustomGlint.setGlowColors(stack, type.getGlowColors());
    }
    @Override
    public void inventoryTick(@NotNull ItemStack stack, Level level, @NotNull Entity entity, int slot, boolean isSelected) {
        if (level.isClientSide && !CustomGlint.has(stack)) {
            applyCustomGlint(stack, type);
        }
        super.inventoryTick(stack, level, entity, slot, isSelected);
    }
    @Override
    public @NotNull Component getName(@NotNull ItemStack stack) {
        return Component.translatable(this.getDescriptionId(stack)).withStyle(Style.EMPTY.withColor(TextColor.parseColor(type.getNameColor())));
    }
    @Override
    public @NotNull ItemStack getDefaultInstance() {
        ItemStack stack = super.getDefaultInstance();
        applyCustomGlint(stack, type);
        return stack;
    }
}