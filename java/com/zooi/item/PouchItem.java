package com.zooi.wkartifacts.item;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import java.util.Optional;
public class PouchItem extends TrinketItem {
    private static final int MAX_WEIGHT = 320;
    public PouchItem(Properties properties, TrinketType type) {
        super(type, properties.stacksTo(1));
    }
    @Override
    public boolean overrideStackedOnOther(@NotNull ItemStack pouch, @NotNull Slot slot, @NotNull ClickAction action, @NotNull Player player) {
        if (action != ClickAction.SECONDARY) return false;
        ItemStack targetStack = slot.getItem();
        if (targetStack.isEmpty()) {
            removeOneStack(pouch).ifPresent(slot::safeInsert);
        } else if (canFitItem(pouch, targetStack)) {
            int inserted = insertItem(pouch, targetStack);
            if (inserted > 0) {
                targetStack.shrink(inserted);
            }
        }
        return true;
    }
    @Override
    public boolean overrideOtherStackedOnMe(@NotNull ItemStack pouch, @NotNull ItemStack incomingStack, @NotNull Slot slot, @NotNull ClickAction action, @NotNull Player player, @NotNull SlotAccess access) {
        if (action != ClickAction.SECONDARY || !slot.allowModification(player)) return false;
        if (incomingStack.isEmpty()) {
            removeOneStack(pouch).ifPresent(access::set);
        } else if (canFitItem(pouch, incomingStack)) {
            int inserted = insertItem(pouch, incomingStack);
            if (inserted > 0) {
                incomingStack.shrink(inserted);
            }
        }
        return true;
    }
    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, Player player, @NotNull InteractionHand hand) {
        ItemStack pouch = player.getItemInHand(hand);
        if (dropAllItems(pouch, player)) {
            return InteractionResultHolder.sidedSuccess(pouch, level.isClientSide());
        }
        return InteractionResultHolder.fail(pouch);
    }
    @Override
    public boolean isBarVisible(@NotNull ItemStack stack) {
        return getContentWeight(stack) > 0;
    }
    @Override
    public int getBarWidth(@NotNull ItemStack stack) {
        return Math.min(13, Math.round(13.0F * getContentWeight(stack) / (float) MAX_WEIGHT));
    }
    @Override
    public int getBarColor(@NotNull ItemStack stack) {
        return getContentWeight(stack) >= MAX_WEIGHT ? 0xFF5555 : 0x55FFFF;
    }
    private static boolean canFitItem(ItemStack pouch, ItemStack incoming) {
        if (incoming.getItem() instanceof PouchItem) return false;
        ListTag items = getContents(pouch);
        if (items.isEmpty()) return true;
        ItemStack existing = loadCustomStack(items.getCompound(0));
        return ItemStack.isSameItemSameTags(existing, incoming) && getContentWeight(pouch) < MAX_WEIGHT;
    }
    private static int insertItem(ItemStack pouch, ItemStack stack) {
        if (stack.isEmpty() || !canFitItem(pouch, stack)) return 0;
        int currentWeight = getContentWeight(pouch);
        int itemWeight = getItemWeight(stack);
        int spaceLeft = MAX_WEIGHT - currentWeight;
        int countToFit = Math.min(stack.getCount(), spaceLeft / itemWeight);
        if (countToFit <= 0) return 0;
        CompoundTag pouchTag = pouch.getOrCreateTag();
        ListTag items = pouchTag.getList("Items", Tag.TAG_COMPOUND);
        if (items.isEmpty()) {
            ItemStack toInsert = stack.copy();
            toInsert.setCount(countToFit);
            items.add(saveCustomStack(toInsert));
        } else {
            ItemStack existing = loadCustomStack(items.getCompound(0));
            existing.grow(countToFit);
            items.set(0, saveCustomStack(existing));
        }
        pouchTag.put("Items", items);
        return countToFit;
    }
    private static Optional<ItemStack> removeOneStack(ItemStack pouch) {
        CompoundTag tag = pouch.getTag();
        if (tag == null || !tag.contains("Items")) return Optional.empty();
        ListTag items = tag.getList("Items", Tag.TAG_COMPOUND);
        if (items.isEmpty()) return Optional.empty();
        ItemStack stored = loadCustomStack(items.getCompound(0));
        int extractAmount = Math.min(stored.getCount(), stored.getMaxStackSize());
        ItemStack extracted = stored.split(extractAmount);
        if (stored.isEmpty()) {
            items.remove(0);
        } else {
            items.set(0, saveCustomStack(stored));
        }
        if (items.isEmpty()) {
            pouch.removeTagKey("Items");
        } else {
            tag.put("Items", items);
        }
        return Optional.of(extracted);
    }
    private static boolean dropAllItems(ItemStack pouch, Player player) {
        CompoundTag tag = pouch.getTag();
        if (tag == null || !tag.contains("Items")) return false;
        ListTag items = tag.getList("Items", Tag.TAG_COMPOUND);
        if (items.isEmpty()) return false;
        if (!player.level().isClientSide) {
            while (!items.isEmpty()) {
                removeOneStack(pouch).ifPresent(stack -> {
                    if (!player.getInventory().add(stack)) {
                        player.drop(stack, false);
                    }
                });
            }
        }
        return true;
    }
    private static ListTag getContents(ItemStack pouch) {
        CompoundTag tag = pouch.getTag();
        return tag != null ? tag.getList("Items", Tag.TAG_COMPOUND) : new ListTag();
    }
    private static int getContentWeight(ItemStack pouch) {
        ListTag items = getContents(pouch);
        if (items.isEmpty()) return 0;
        ItemStack stored = loadCustomStack(items.getCompound(0));
        return stored.getCount() * getItemWeight(stored);
    }
    private static int getItemWeight(ItemStack stack) {
        return 64 / stack.getMaxStackSize();
    }
    private static CompoundTag saveCustomStack(ItemStack stack) {
        CompoundTag tag = stack.save(new CompoundTag());
        tag.putInt("CountInt", stack.getCount());
        return tag;
    }
    public static ItemStack loadCustomStack(CompoundTag tag) {
        ItemStack stack = ItemStack.of(tag);
        if (tag.contains("CountInt")) {
            stack.setCount(tag.getInt("CountInt"));
        }
        return stack;
    }
}