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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
public class ThetaStructureManager {
    public static final BlockPos COURSE_ORIGIN = new BlockPos(0, 64, 0);
    public static void generateTheta(ServerLevel thetaLevel, BlockPos originPos, ResourceKey<Level> returnDim, BlockPos overworldReturnPos, BlockPos overworldPortalPos) {
        long gen = CourseItems.beginGeneration(thetaLevel);
        CourseItems.clearLoaded(thetaLevel, originPos, 128.0D);
        String schematicPath = "/assets/" + WKArtifacts.MOD_ID + "/structures/p_theta_platform.schem";
        SchematicLoader.SchematicData data = SchematicLoader.loadAndPlaceSchematic(thetaLevel, schematicPath, originPos);
        BlockPos exitPortalPos = (data.exitPortalPos != BlockPos.ZERO) ? data.exitPortalPos : originPos.offset(0, 0, 10);
        thetaLevel.setBlockAndUpdate(exitPortalPos, WKArtifacts.PCR_PORTAL_BLOCK.get().defaultBlockState().setValue(PCRPortalBlock.PERIPHERY, PortalPeriphery.THETA));
        BlockEntity be = thetaLevel.getBlockEntity(exitPortalPos);
        if (be instanceof PCRPortalBlockEntity portalBE) {
            portalBE.setDestination(returnDim, overworldReturnPos);
            portalBE.setLinkedPortal(returnDim, overworldPortalPos);
        }
        Item darkMatterItem = BuiltInRegistries.ITEM.get(new ResourceLocation(WKArtifacts.MOD_ID, "dark_matter"));
        if (darkMatterItem != Items.AIR) {
            int spawnCount = thetaLevel.random.nextInt(2) + 1;
            for (int i = 0; i < spawnCount; i++) {
                int dx;
                int dz;
                do {
                    dx = thetaLevel.random.nextInt(3) - 1;
                    dz = thetaLevel.random.nextInt(3) - 1;
                } while (dx == 0 && dz == 0);
                BlockPos itemPos = exitPortalPos.offset(dx, 0, dz);
                ItemStack stack = darkMatterItem.getDefaultInstance();
                ItemEntity entity = new ItemEntity(
                        thetaLevel,
                        itemPos.getX() + 0.5,
                        itemPos.getY() + 0.1,
                        itemPos.getZ() + 0.5,
                        stack
                );
                CourseItems.stamp(entity, gen);
                thetaLevel.addFreshEntity(entity);
            }
        }
    }
}