package com.zooi.wkartifacts.block.entity;
import com.zooi.wkartifacts.WKArtifacts;
import com.zooi.wkartifacts.artifact.ArtifactFx;
import com.zooi.wkartifacts.item.RhoBlessingItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;
public class RhoAltarBlockEntity extends BlockEntity {
    private int accumulatedPoints = 0;
    private int processTimer = -1; // -1 means inactive, >0 counts down to 0
    private static final double ALTAR_HEIGHT = 4.5D / 16.0D;
    public RhoAltarBlockEntity(BlockPos pos, BlockState state) {
        super(WKArtifacts.RHO_ALTAR_BE.get(), pos, state);
    }
    private static void glyphs(
            ServerLevel level,
            double x,
            double y,
            double z,
            int count,
            double spread
    ) {
        for (int i = 0; i < count; i++) {
            double spawnX = x + (level.random.nextDouble() - 0.5) * spread;
            double spawnY = y + level.random.nextDouble() * 0.25;
            double spawnZ = z + (level.random.nextDouble() - 0.5) * spread;

            double angle = level.random.nextDouble() * Math.PI * 2.0;
            double outwardSpeed = 0.025 + level.random.nextDouble() * 0.075;

            level.sendParticles(WKArtifacts.GLYPH_PARTICLE.get(),spawnX, spawnY, spawnZ,0,-1.0, angle, outwardSpeed,1.0);
        }
    }
    private static void spawnSpinningTargetSpiral(ServerLevel level,Vec3 center,Vec3 prevCenter,int ticks) {
        double radius = 0.8D;
        double height = 1.6D;
        int pointsPerStrand = 12;
        Vec3 prev = (prevCenter != null && prevCenter.distanceToSqr(center) < 25.0D) ? prevCenter : center;
        for (int strand = 0; strand < 2; strand++) {
            for (int i = 0; i < pointsPerStrand; i++) {
                double progress = (double) i / pointsPerStrand;
                double yOffset = (progress - 0.5D) * height;
                double sphereRadius = Math.sin(progress * Math.PI) * radius;
                double angleNow = progress * Math.PI * 4.0D + ticks * 0.4D + strand * Math.PI;
                double anglePrev = progress * Math.PI * 4.0D + (ticks - 1) * 0.4D + strand * Math.PI;
                Vec3 from = prev.add(Math.cos(anglePrev) * sphereRadius,yOffset,Math.sin(anglePrev) * sphereRadius);
                Vec3 to = center.add(Math.cos(angleNow) * sphereRadius,yOffset,Math.sin(angleNow) * sphereRadius);
                ArtifactFx.line(level,WKArtifacts.RHO_LINE_PARTICLE.get(),from,to);
            }
        }
    }
    public static void serverTick(Level level, BlockPos pos, BlockState state, RhoAltarBlockEntity entity) {
        if (level.isClientSide) return;
        double centerX = pos.getX() + 0.5;
        double centerY = pos.getY() + ALTAR_HEIGHT;
        double centerZ = pos.getZ() + 0.5;
        if (level.getGameTime() % 5 == 0) {
            AABB topZone = new AABB(
                    pos.getX(),
                    pos.getY() + ALTAR_HEIGHT,
                    pos.getZ(),
                    pos.getX() + 1.0,
                    pos.getY() + 1.0,
                    pos.getZ() + 1.0
            );
            List<ItemEntity> itemsAbove = level.getEntitiesOfClass(ItemEntity.class, topZone);
            boolean absorbedAny = false;
            for (ItemEntity itemEntity : itemsAbove) {
                ItemStack stack = itemEntity.getItem();
                if (stack.isEmpty()) continue;
                int itemValue = getItemPointValue(stack.getItem());
                if (itemValue > 0) {
                    int countToEat = stack.getCount();
                    entity.accumulatedPoints += itemValue * countToEat;
                    itemEntity.discard();
                    absorbedAny = true;
                    if (level instanceof ServerLevel serverLevel) {
                        glyphs(serverLevel, centerX, centerY + 0.1, centerZ, 4 + Math.min(8, countToEat), 0.6);
                        serverLevel.playSound(null,pos,WKArtifacts.RHO_ALTAR_CONSUME.get(),SoundSource.BLOCKS,0.6F,1.0F);
                    }
                } else {
                    if (level instanceof ServerLevel serverLevel) {
                        serverLevel.playSound(null,pos,WKArtifacts.RHO_ALTAR_REJECT.get(),SoundSource.BLOCKS,0.6F,1.0F);
                    }
                }
            }
            if (absorbedAny) {
                entity.processTimer = 60;
                entity.setChanged();
            }
        }
        if (entity.processTimer > 39) {
            entity.processTimer--;
            if (level instanceof ServerLevel serverLevel) {
                Vec3 center = new Vec3(centerX,pos.getY() + 0.75f, centerZ);
                spawnSpinningTargetSpiral(serverLevel,center,center, (int) level.getGameTime());
            }
        } else if (entity.processTimer > 0) {
            entity.processTimer--;
            if (entity.processTimer % 10 == 0 && level instanceof ServerLevel serverLevel) {
                glyphs(serverLevel, centerX, centerY + 0.1, centerZ, 2, 0.5);
            }
            entity.setChanged();
        } else if (entity.processTimer == 0) {
            entity.dispenseReward(level, pos);
            entity.processTimer = -1;
            entity.accumulatedPoints = 0;
            entity.setChanged();
        }
    }
    private void dispenseReward(Level level, BlockPos pos) {
        ItemStack rewardStack;
        if (accumulatedPoints >= 25) {
            rewardStack = RhoBlessingItem.getRandomBlessingForTier(
                    RhoBlessingItem.BlessingTier.GREATER
            );
        } else if (accumulatedPoints >= 8) {
            rewardStack = RhoBlessingItem.getRandomBlessingForTier(
                    RhoBlessingItem.BlessingTier.LESSER
            );
        } else if (accumulatedPoints > 0) {
            rewardStack = WKArtifacts.BLINK_EYE.get().getDefaultInstance();
        } else {
            return;
        }
        double rewardX = pos.getX() + 0.5;
        double rewardY = pos.getY() + ALTAR_HEIGHT + 0.35;
        double rewardZ = pos.getZ() + 0.5;
        ItemEntity rewardEntity = new ItemEntity(level,rewardX,rewardY,rewardZ,rewardStack);
        rewardEntity.setDeltaMovement(0, 0.25, 0);
        level.addFreshEntity(rewardEntity);
        if (level instanceof ServerLevel serverLevel) {
            glyphs(serverLevel, rewardX, rewardY, rewardZ, 32, 0.5);
            glyphs(serverLevel, rewardX, rewardY, rewardZ, 12, 1.0);
            serverLevel.playSound(null,pos,WKArtifacts.RHO_ALTAR_ACTIVATE.get(),SoundSource.BLOCKS,1.0F,1.0F);
        }
    }
    private static int getItemPointValue(Item item) {
        if (item == WKArtifacts.SACRIFICIAL_DUE.get()) return 25;
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
        if ((id.getNamespace().equals(WKArtifacts.MOD_ID))&&
                (WKArtifacts.DELTA_ARTIFACTS.contains(id.getPath())
                || WKArtifacts.RHO_ARTIFACTS.contains(id.getPath())
                || WKArtifacts.THETA_ARTIFACTS.contains(id.getPath())) ) {
            return 25;
        }
        if (item == Items.NETHERITE_INGOT) return 16;
        if (item == Items.NETHERITE_SCRAP || item == Items.DIAMOND_BLOCK) return 4;
        if (item == Items.DIAMOND || item == Items.GOLD_BLOCK) return 2;
        if (item instanceof TieredItem tiered) {
            if (tiered.getTier() == net.minecraft.world.item.Tiers.NETHERITE) return 10;
            if (tiered.getTier() == net.minecraft.world.item.Tiers.DIAMOND) return 4;
        }
        if (item instanceof ArmorItem armor) {
            if (armor.getMaterial() == net.minecraft.world.item.ArmorMaterials.NETHERITE) return 10;
            if (armor.getMaterial() == net.minecraft.world.item.ArmorMaterials.DIAMOND) return 4;
        }

        return 0;
    }
    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("AccumulatedPoints", accumulatedPoints);
        tag.putInt("ProcessTimer", processTimer);
    }
    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        this.accumulatedPoints = tag.getInt("AccumulatedPoints");
        this.processTimer = tag.getInt("ProcessTimer");
    }
}