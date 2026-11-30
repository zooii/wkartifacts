package com.zooi.wkartifacts.worldgen.structure;
import com.zooi.wkartifacts.WKArtifacts;
import com.zooi.wkartifacts.block.PCRPortalBlock;
import com.zooi.wkartifacts.block.PortalPeriphery;
import com.zooi.wkartifacts.block.entity.PCRPortalBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
public class DeltaStructureManager {
    public static final BlockPos COURSE_ORIGIN = new BlockPos(0, 64, 0);
    public static void generateDelta(ServerLevel deltaLevel, BlockPos originPos, ResourceKey<Level> returnDim, BlockPos overworldReturnPos, BlockPos overworldPortalPos) {
        long gen = CourseItems.beginGeneration(deltaLevel);
        CourseItems.clearLoaded(deltaLevel, originPos, 128.0D);
        String schematicPath = "/assets/" + WKArtifacts.MOD_ID + "/structures/p_delta_pier.schem";
        SchematicLoader.SchematicData data = SchematicLoader.loadAndPlaceSchematic(deltaLevel, schematicPath, originPos);
        if (data.blinkEyePos != null) {
            AABB blinkEyeClearBox = new AABB(data.blinkEyePos).inflate(3.0D);
            deltaLevel.getEntitiesOfClass(ItemEntity.class, blinkEyeClearBox).forEach(entity -> {
                if (entity.getItem().getItem() == BuiltInRegistries.ITEM.get(new ResourceLocation(WKArtifacts.MOD_ID, "blink_eye"))) {
                    entity.discard();
                }
            });
            Item blinkEyeItem = BuiltInRegistries.ITEM.get(new ResourceLocation(WKArtifacts.MOD_ID, "blink_eye"));
            if (blinkEyeItem != Items.AIR) {
                ItemStack blinkEyeStack = blinkEyeItem.getDefaultInstance();
                ItemEntity blinkEyeEntity = new ItemEntity(
                        deltaLevel,
                        data.blinkEyePos.getX() + 0.5,
                        data.blinkEyePos.getY() + 0.2,
                        data.blinkEyePos.getZ() + 0.5,
                        blinkEyeStack
                );
                blinkEyeEntity.setUnlimitedLifetime();
                CourseItems.stamp(blinkEyeEntity, gen);
                deltaLevel.addFreshEntity(blinkEyeEntity);
            }
        }
        for (BlockPos foodPos : data.foodCanPositions) {
            AABB foodClearBox = new AABB(foodPos).inflate(2.0D);
            deltaLevel.getEntitiesOfClass(ItemEntity.class, foodClearBox).forEach(entity -> {
                Item item = entity.getItem().getItem();
                if (item == BuiltInRegistries.ITEM.get(new ResourceLocation(WKArtifacts.MOD_ID, "ersatz_matter")) ||
                        item == BuiltInRegistries.ITEM.get(new ResourceLocation(WKArtifacts.MOD_ID, "food_can"))) {
                    entity.discard();
                }
            });
        }
        Item ersatzMatterItem = BuiltInRegistries.ITEM.get(new ResourceLocation(WKArtifacts.MOD_ID, "ersatz_matter"));
        Item foodCanItem = BuiltInRegistries.ITEM.get(new ResourceLocation(WKArtifacts.MOD_ID, "food_can"));
        if (ersatzMatterItem != Items.AIR && foodCanItem != Items.AIR && !data.foodCanPositions.isEmpty()) {
            List<BlockPos> shuffledPositions = new ArrayList<>(data.foodCanPositions);
            Collections.shuffle(shuffledPositions);
            int spawnCount = Math.min(3, shuffledPositions.size());
            for (int i = 0; i < spawnCount; i++) {
                BlockPos foodPos = shuffledPositions.get(i);
                ItemStack ersatzMatterStack = ersatzMatterItem.getDefaultInstance();
                ItemEntity ersatzMatterEntity = new ItemEntity(
                        deltaLevel,
                        foodPos.getX() + 0.5,
                        foodPos.getY() + 1.0,
                        foodPos.getZ() + 0.5,
                        ersatzMatterStack
                );
                CourseItems.stamp(ersatzMatterEntity, gen);
                deltaLevel.addFreshEntity(ersatzMatterEntity);
            }
            for (BlockPos foodPos : data.foodCanPositions) {
                ItemStack foodCanStack = foodCanItem.getDefaultInstance();
                ItemEntity foodCanEntity = new ItemEntity(
                        deltaLevel,
                        foodPos.getX() + 0.5,
                        foodPos.getY() + 1.0,
                        foodPos.getZ() + 0.5,
                        foodCanStack
                );
                CourseItems.stamp(foodCanEntity, gen);
                deltaLevel.addFreshEntity(foodCanEntity);
            }
        }
        BlockPos exitPortalPos = (data.exitPortalPos != BlockPos.ZERO) ? data.exitPortalPos : originPos.offset(0, 0, 10);
        deltaLevel.setBlockAndUpdate(exitPortalPos, WKArtifacts.PCR_PORTAL_BLOCK.get().defaultBlockState().setValue(PCRPortalBlock.PERIPHERY, PortalPeriphery.DELTA));
        BlockEntity be = deltaLevel.getBlockEntity(exitPortalPos);
        if (be instanceof PCRPortalBlockEntity portalBE) {
            portalBE.setDestination(returnDim, overworldReturnPos);
            portalBE.setLinkedPortal(returnDim, overworldPortalPos);
        }
    }
}