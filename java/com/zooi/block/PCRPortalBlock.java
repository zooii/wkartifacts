package com.zooi.wkartifacts.block;

import com.zooi.wkartifacts.block.entity.PCRBlockEntity;
import com.zooi.wkartifacts.block.entity.PCRPortalBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
public class PCRPortalBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final EnumProperty<PortalPeriphery> PERIPHERY = EnumProperty.create("periphery", PortalPeriphery.class);
    private static final VoxelShape SHAPE = box(0.0D, 0.0D, 0.0D, 16.0D, 16.0D, 16.0D);
    public PCRPortalBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(PERIPHERY, PortalPeriphery.DELTA));
    }
    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PERIPHERY);
    }
    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }
    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        double centerX = pos.getX() + 0.5D;
        double centerY = pos.getY() + 0.5D;
        double centerZ = pos.getZ() + 0.5D;
        PortalPeriphery periphery = state.getValue(PERIPHERY);
        DustParticleOptions primaryDust = null;
        DustParticleOptions secondaryDust = null;
        if (periphery == PortalPeriphery.THETA) {
            primaryDust = new DustParticleOptions(new Vector3f(0.55F, 0.52F, 0.80F), 1.0F);
            secondaryDust = new DustParticleOptions(new Vector3f(0.35F, 0.33F, 0.59F), 1.2F);
        } else if (periphery == PortalPeriphery.DELTA) {
            primaryDust = new DustParticleOptions(new Vector3f(0.0F, 1.0F, 1.0F), 1.0F);
            secondaryDust = new DustParticleOptions(new Vector3f(0.25F, 0.88F, 0.82F), 1.2F);
        } else if (periphery == PortalPeriphery.RHO) {
            primaryDust = new DustParticleOptions(new Vector3f(0.67F, 0.0F, 0.0F), 1.0F);
            secondaryDust = new DustParticleOptions(new Vector3f(0.57F, 0.0F, 0.0F), 1.0F);
        }
        int fieldLines = 4;
        for (int i = 0; i < fieldLines; i++) {
            double angle = (level.getGameTime() * 0.1D) + (i * (Math.PI / 2.0D));
            double radius = 0.8D + random.nextDouble() * 0.4D;
            double x = centerX + Math.cos(angle) * radius;
            double z = centerZ + Math.sin(angle) * radius;
            double y = centerY + Math.sin(level.getGameTime() * 0.2D + i) * 0.6D;
            double vx = (centerX - x) * 0.15D;
            double vy = (centerY - y) * 0.15D;
            double vz = (centerZ - z) * 0.15D;

            DustParticleOptions chosen = (i % 2 == 0) ? primaryDust : secondaryDust;
            level.addParticle(chosen, x, y, z, vx, vy, vz);
            if (random.nextInt(3) == 0) {
                level.addParticle(secondaryDust, x, y, z, vx * 0.5D, vy * 0.5D, vz * 0.5D);
            }
        }
        if (random.nextInt(2) == 0) {
            double offsetY = (random.nextBoolean() ? 1 : -1) * (0.6D + random.nextDouble() * 0.4D);
            level.addParticle(
                    primaryDust,
                    centerX + (random.nextDouble() - 0.5D) * 0.2D,
                    centerY + offsetY,
                    centerZ + (random.nextDouble() - 0.5D) * 0.2D,
                    0.0D, -offsetY * 0.1D, 0.0D);
        }
    }
    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (!level.isClientSide() && entity instanceof ServerPlayer player) {
            if (!player.isOnPortalCooldown()) {
                BlockEntity be = level.getBlockEntity(pos);
                if (be instanceof PCRPortalBlockEntity portalBE) {
                    player.server.execute(() -> {
                        if (player.isAlive()) {
                            portalBE.teleportPlayer(player);
                        }
                    });
                }
            }
        }
    }
    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock()) && !level.isClientSide()) {
            if (level.getBlockEntity(pos) instanceof PCRPortalBlockEntity portalBE) {
                BlockPos pcrPos = portalBE.getSourcePCRPos();
                if (pcrPos != null && level.getBlockEntity(pcrPos) instanceof PCRBlockEntity pcr) {
                    pcr.setActive(false);
                }
            }
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }
    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PCRPortalBlockEntity(pos, state);
    }
    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return (lbl, pos, st, be) -> {
            if (be instanceof PCRPortalBlockEntity portal) {
                if (lbl.isClientSide()) {
                    PCRPortalBlockEntity.clientTick(lbl, pos, st, portal);
                } else {
                    PCRPortalBlockEntity.serverTick(lbl, pos, st, portal);
                }
            }
        };
    }
}