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
public class RhoStructureManager {
    public static final BlockPos COURSE_ORIGIN = new BlockPos(0, 64, 0);
    public static void generateRho(ServerLevel rhoLevel, BlockPos originPos, ResourceKey<Level> returnDim, BlockPos overworldReturnPos, BlockPos overworldPortalPos) {
        long gen = CourseItems.beginGeneration(rhoLevel);
        CourseItems.clearLoaded(rhoLevel, originPos, 128.0D);
        int radius = 64;
        int maxHeight = 108;
        for (int x = -radius; x <= radius; x++) {
            for (int y = 0; y <= maxHeight; y++) {
                for (int z = -radius; z <= radius; z++) {
                    BlockPos clearPos = originPos.offset(x, y-24, z);
                    if (!rhoLevel.getBlockState(clearPos).isAir()) {
                        rhoLevel.setBlock(clearPos, Blocks.AIR.defaultBlockState(), 2);
                    }
                }
            }
        }
        String[] possibleSchematics = {
                "/assets/" + WKArtifacts.MOD_ID + "/structures/p_rho_challenge_chains.schem",
                "/assets/" + WKArtifacts.MOD_ID + "/structures/p_rho_challenge_tower.schem"
        };
        String selectedSchematic = possibleSchematics[rhoLevel.random.nextInt(possibleSchematics.length)];
        SchematicLoader.SchematicData data = SchematicLoader.loadAndPlaceSchematic(rhoLevel, selectedSchematic, originPos);
        Item rebarItem = BuiltInRegistries.ITEM.get(new ResourceLocation(WKArtifacts.MOD_ID, "rebar"));
        if (!data.foodCanPositions.isEmpty()) {
            List<BlockPos> shuffledPositions = new ArrayList<>(data.foodCanPositions);
            Collections.shuffle(shuffledPositions);
            if (rebarItem != Items.AIR) {
                for (BlockPos pos : data.foodCanPositions) {
                    ItemStack stack = rebarItem.getDefaultInstance();
                    ItemEntity entity = new ItemEntity(
                            rhoLevel,
                            pos.getX() + 0.5,
                            pos.getY() + 1.0,
                            pos.getZ() + 0.5,
                            stack
                    );
                    CourseItems.stamp(entity, gen);
                    rhoLevel.addFreshEntity(entity);
                }
            }
        }
        BlockPos exitPortalPos = (data.exitPortalPos != BlockPos.ZERO) ? data.exitPortalPos : originPos.offset(0, 0, 10);
        rhoLevel.setBlockAndUpdate(exitPortalPos, WKArtifacts.PCR_PORTAL_BLOCK.get().defaultBlockState().setValue(PCRPortalBlock.PERIPHERY, PortalPeriphery.RHO));
        BlockEntity be = rhoLevel.getBlockEntity(exitPortalPos);
        if (be instanceof PCRPortalBlockEntity portalBE) {
            portalBE.setDestination(returnDim, overworldReturnPos);
            portalBE.setLinkedPortal(returnDim, overworldPortalPos);
        }
        Item sacrificialDueItem = BuiltInRegistries.ITEM.get(new ResourceLocation(WKArtifacts.MOD_ID, "sacrificial_due"));
        if (sacrificialDueItem != Items.AIR) {
            int spawnCount = rhoLevel.random.nextInt(2) + 1;
            for (int i = 0; i < spawnCount; i++) {
                int dx;
                int dz;
                do {
                    dx = rhoLevel.random.nextInt(3) - 1;
                    dz = rhoLevel.random.nextInt(3) - 1;
                } while (dx == 0 && dz == 0);
                BlockPos itemPos = exitPortalPos.offset(dx, 0, dz);
                ItemStack stack = sacrificialDueItem.getDefaultInstance();
                ItemEntity entity = new ItemEntity(
                        rhoLevel,
                        itemPos.getX() + 0.5,
                        itemPos.getY() + 0.1,
                        itemPos.getZ() + 0.5,
                        stack
                );
                CourseItems.stamp(entity, gen);
                rhoLevel.addFreshEntity(entity);
            }
        }
    }
}