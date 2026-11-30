package com.zooi.wkartifacts.block;
import com.zooi.wkartifacts.WKArtifacts;
import com.zooi.wkartifacts.block.entity.PCRBlockEntity;
import com.zooi.wkartifacts.worldgen.structure.PCRAssembly;
import net.minecraft.advancements.Advancement;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;
import org.jetbrains.annotations.Nullable;
import java.util.List;
public class PCRBlock extends HorizontalDirectionalBlock implements EntityBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public PCRBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }
    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        if (PCRBlockEntity.isTooCloseToAnother(level, pos, null)) {
            if (context.getPlayer() != null) {
                context.getPlayer().displayClientMessage(
                        Component.literal("§c[PCR] Too close to another PCR Controller! Minimum distance is 64 blocks."),
                        true
                );
            }
            return null;
        }
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }
    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PCRBlockEntity(pos, state);
    }
    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return (lbl, pos, st, be) -> {
            if (be instanceof PCRBlockEntity pcr) {
                if (lbl.isClientSide()) {
                    PCRBlockEntity.clientTick(lbl, pos, st, pcr);
                } else {
                    PCRBlockEntity.serverTick(lbl, pos, st, pcr);
                }
            }
        };
    }
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof PCRBlockEntity pcrBE)) {
            return InteractionResult.CONSUME;
        }
        boolean busy = pcrBE.isCharging() || pcrBE.isActive() || pcrBE.isOnCooldown();
        boolean isValid = busy || checkMultiblock(level, pos, state.getValue(FACING), player);
        if (isValid && player instanceof ServerPlayer serverPlayer) {
            Advancement advancement = serverPlayer.getServer().getAdvancements().getAdvancement(new ResourceLocation(WKArtifacts.MOD_ID, "pcr_assembled"));
            if (advancement != null) {
                serverPlayer.getAdvancements().award(advancement, "complete_pcr");
            }
            NetworkHooks.openScreen(serverPlayer, pcrBE, pos);
        }
        return InteractionResult.CONSUME;
    }
    private boolean checkMultiblock(Level level, BlockPos pcrPos, Direction facing, Player player) {
        PCRAssembly assembly = PCRAssembly.get();
        if (!assembly.isLoaded()) {
            player.displayClientMessage(Component.literal("§c[PCR] Assembly blueprint missing (pcr_assembly.schem). Report to dev pls!!"), false);
            return false;
        }
        List<PCRAssembly.Requirement> missing = assembly.findMissing(level, pcrPos, facing);
        if (missing.isEmpty()) {
            return true;
        }
        player.displayClientMessage(Component.literal("§7[PCR] Invalid structure: " + missing.size() + " incorrect block(s). Red outlines show what is missing."), false);
        int shown = Math.min(missing.size(), 5);
        for (int i = 0; i < shown; i++) {
            PCRAssembly.Requirement r = missing.get(i);
            BlockPos at = pcrPos.offset(r.offset);
            String expected = r.state == null ? "any block" : BuiltInRegistries.BLOCK.getKey(r.state.getBlock()).toString();
            String actual = BuiltInRegistries.BLOCK.getKey(level.getBlockState(at).getBlock()).toString();
            player.displayClientMessage(Component.literal("§7- " + at.toShortString() + ": expected " + expected + ", found " + actual), false);
        }
        if (missing.size() > shown) {
            player.displayClientMessage(Component.literal("§7...and " + (missing.size() - shown) + " more."), false);
        }
        return false;
    }
    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock())) {
            if (!level.isClientSide()) {
                PCRAssembly assembly = PCRAssembly.get();
                if (assembly.isLoaded()) {
                    BlockPos portalPos = assembly.portalPos(pos, state.getValue(FACING));
                    if (level.getBlockState(portalPos).is(WKArtifacts.PCR_PORTAL_BLOCK.get())) {
                        level.removeBlock(portalPos, false);
                    }
                }
            }
            super.onRemove(state, level, pos, newState, isMoving);
        }
    }
}