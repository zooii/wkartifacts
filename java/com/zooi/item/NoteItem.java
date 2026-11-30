package com.zooi.wkartifacts.item;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import org.jetbrains.annotations.NotNull;
public class NoteItem extends Item {
    public NoteItem(Properties properties) {
        super(properties.stacksTo(64));
    }
    public static boolean isWritten(ItemStack stack) {
        if (!stack.hasTag()) return false;
        CompoundTag tag = stack.getTag();
        if (tag == null) return false;
        String text = tag.getString("NoteText");
        String title = tag.getString("NoteTitle");
        return !text.trim().isEmpty() || !title.trim().isEmpty();
    }
    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(Level level, Player player, @NotNull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide()) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientOnly.openNoteScreen(stack, hand));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
    private static class ClientOnly {
        private static void openNoteScreen(ItemStack stack, InteractionHand hand) {
            net.minecraft.client.Minecraft.getInstance().setScreen(
                    new com.zooi.wkartifacts.client.gui.NoteScreen(stack, hand)
            );
        }
    }
    @Override
    public boolean isEnchantable(@NotNull ItemStack stack) {return false;}
    @Override
    public boolean isBookEnchantable(ItemStack stack, ItemStack book) {
        return false;
    }
    @Override
    public boolean canApplyAtEnchantingTable(ItemStack stack, net.minecraft.world.item.enchantment.Enchantment enchantment) {return false;}
}