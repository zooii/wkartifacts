package com.zooi.wkartifacts.item;
import com.zooi.wkartifacts.WKArtifacts;
import com.zooi.wkartifacts.block.GlyphCanvasBlock;
import com.zooi.wkartifacts.block.entity.GlyphCanvasBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

import java.util.List;
public class GlyphCanvasItem extends Item {
    private static final String[] GLYPHS = {"delta", "kappa", "lambda", "rho", "zeta"};
    public GlyphCanvasItem(Properties properties) {
        super(properties);
    }
    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, Player player, @NotNull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isCrouching()) {
            if (!level.isClientSide) {
                CompoundTag tag = stack.getOrCreateTag();
                int currentGlyph = tag.getInt("GlyphIndex");
                int nextGlyph = (currentGlyph + 1) % GLYPHS.length;
                tag.putInt("GlyphIndex", nextGlyph);
                String glyphName = GLYPHS[nextGlyph].toUpperCase();
                int size = tag.contains("CanvasSize") ? tag.getInt("CanvasSize") : 1;
                player.displayClientMessage(
                        Component.literal("§6Glyph Selected: §e" + glyphName + " §7(" + size + "x" + size + ")"), true);
                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.UI_BUTTON_CLICK.get(), SoundSource.PLAYERS, 0.5F, 1.2F);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        }
        return super.use(level, player, hand);
    }
    @Override
    public @NotNull InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        ItemStack stack = context.getItemInHand();
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Direction face = context.getClickedFace();
        if (player != null && player.isSecondaryUseActive()) {
            if (!level.isClientSide) {
                CompoundTag tag = stack.getOrCreateTag();
                int currentSize = tag.contains("CanvasSize") ? tag.getInt("CanvasSize") : 1;
                int nextSize = (currentSize % 3) + 1;
                tag.putInt("CanvasSize", nextSize);
                player.displayClientMessage(
                        Component.literal("§aSize Resized: §e" + nextSize + "x" + nextSize), true);
                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.ITEM_FRAME_ROTATE_ITEM, SoundSource.PLAYERS, 0.6F, 1.0F);
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
        if (face.getAxis().isHorizontal()) {
            BlockPos placePos = pos.relative(face);
            BlockPlaceContext placeContext = new BlockPlaceContext(context);
            if (level.getBlockState(placePos).canBeReplaced(placeContext)) {
                BlockState placeState = WKArtifacts.GLYPH_CANVAS_BLOCK.get().defaultBlockState()
                        .setValue(GlyphCanvasBlock.FACING, face);
                if (!level.isClientSide) {
                    level.setBlock(placePos, placeState, 3);
                    if (level.getBlockEntity(placePos) instanceof GlyphCanvasBlockEntity canvasBE) {
                        CompoundTag tag = stack.getOrCreateTag();
                        canvasBE.setCanvasData(
                                tag.contains("GlyphIndex") ? tag.getInt("GlyphIndex") : 0,
                                tag.contains("CanvasSize") ? tag.getInt("CanvasSize") : 1
                        );
                    }
                    if (player != null && !player.getAbilities().instabuild) {
                        stack.shrink(1);
                    }
                }
                return InteractionResult.sidedSuccess(level.isClientSide());
            }
        }
        return InteractionResult.PASS;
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
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltips, @NotNull TooltipFlag isAdvanced) {
        CompoundTag tag = stack.getTag();
        int glyphIndex = tag != null ? tag.getInt("GlyphIndex") : 0;
        int size = (tag != null && tag.contains("CanvasSize")) ? tag.getInt("CanvasSize") : 1;
        tooltips.add(Component.literal("§7Glyph: §e" + GLYPHS[glyphIndex].toUpperCase()));
        tooltips.add(Component.literal("§7Scale: §b" + size + "x" + size));
        tooltips.add(Component.literal("§8• Shift + Right-Click: Change Glyph"));
        tooltips.add(Component.literal("§8• Shift + Right-Click Block: Change Size"));
        super.appendHoverText(stack, level, tooltips, isAdvanced);
    }
}