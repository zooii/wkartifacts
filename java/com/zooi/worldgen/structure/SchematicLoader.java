package com.zooi.wkartifacts.worldgen.structure;
import com.mojang.brigadier.StringReader;
import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.slf4j.Logger;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
public class SchematicLoader {
    private static final Logger LOGGER = LogUtils.getLogger();
    public static class SchematicData {
        public BlockPos spawnOffset = BlockPos.ZERO;
        public BlockPos exitPortalPos = BlockPos.ZERO;
        public BlockPos blinkEyePos = null;
        public List<BlockPos> foodCanPositions = new ArrayList<>();
    }
    public static SchematicData loadAndPlaceSchematic(ServerLevel level, String resourcePath, BlockPos targetSpawnPos) {
        SchematicData data = new SchematicData();
        try (InputStream is = SchematicLoader.class.getResourceAsStream(resourcePath)) {
            if (is == null) {
                LOGGER.error("Could not find schematic resource file at: {}", resourcePath);
                return data;
            }
            CompoundTag tag = NbtIo.readCompressed(is);
            CompoundTag schematicTag = tag.contains("Schematic") ? tag.getCompound("Schematic") : tag;
            short width = schematicTag.getShort("Width");
            short height = schematicTag.getShort("Height");
            short length = schematicTag.getShort("Length");
            // Palette mapping including block state properties
            CompoundTag paletteTag = schematicTag.getCompound("Palette");
            Map<Integer, BlockState> paletteMap = new HashMap<>();
            for (String key : paletteTag.getAllKeys()) {
                int id = paletteTag.getInt(key);
                paletteMap.put(id, parseBlockState(key));
            }
            byte[] blockData = schematicTag.getByteArray("BlockData");
            int totalBlocks = width * height * length;
            int[] paletteIndices = readVarIntArray(blockData, totalBlocks);
            // PASS 1: Locate Dried Kelp (Spawn Marker)
            BlockPos kelpMarkerPos = null;
            for (int y = 0; y < height; y++) {
                for (int z = 0; z < length; z++) {
                    for (int x = 0; x < width; x++) {
                        int index = (y * length + z) * width + x;
                        int paletteId = paletteIndices[index];
                        BlockState state = paletteMap.getOrDefault(paletteId, Blocks.AIR.defaultBlockState());
                        if (state.is(Blocks.DRIED_KELP_BLOCK)) {
                            kelpMarkerPos = new BlockPos(x, y, z);
                            break;
                        }
                    }
                    if (kelpMarkerPos != null) break;
                }
                if (kelpMarkerPos != null) break;
            }
            BlockPos basePlacementPos = (kelpMarkerPos != null) ? targetSpawnPos.subtract(kelpMarkerPos) : targetSpawnPos;
            // PASS 2: Place blocks and extract marker locations
            for (int y = 0; y < height; y++) {
                for (int z = 0; z < length; z++) {
                    for (int x = 0; x < width; x++) {
                        int index = (y * length + z) * width + x;
                        int paletteId = paletteIndices[index];
                        BlockState state = paletteMap.getOrDefault(paletteId, Blocks.AIR.defaultBlockState());
                        BlockPos currentWorldPos = basePlacementPos.offset(x, y, z);
                        if (state.is(Blocks.DRIED_KELP_BLOCK)) {
                            level.setBlock(currentWorldPos, Blocks.AIR.defaultBlockState(), 3);
                            data.spawnOffset = currentWorldPos;
                        } else if (state.is(Blocks.BLUE_ICE)) {
                            level.setBlock(currentWorldPos, Blocks.AIR.defaultBlockState(), 3);
                            data.blinkEyePos = currentWorldPos;
                        } else if (state.is(Blocks.HONEY_BLOCK)) {
                            level.setBlock(currentWorldPos, Blocks.AIR.defaultBlockState(), 3);
                            data.foodCanPositions.add(currentWorldPos);
                        } else if (state.is(Blocks.AMETHYST_BLOCK)) {
                            data.exitPortalPos = currentWorldPos;
                            level.setBlock(currentWorldPos, Blocks.AIR.defaultBlockState(), 3);
                        } else if (state.is(Blocks.MAGMA_BLOCK)) {
                            level.setBlock(currentWorldPos, Blocks.AIR.defaultBlockState(), 3);
                        } else if (!state.isAir()) {
                            level.setBlock(currentWorldPos, state, 2);
                        }
                    }
                }
            }
            // PASS 3: Load Tile Entities (Fixes banners, candles, chests losing configuration/NBT)
            if (schematicTag.contains("TileEntities", 9)) {
                ListTag tileEntitiesTag = schematicTag.getList("TileEntities", 10);
                for (int i = 0; i < tileEntitiesTag.size(); i++) {
                    CompoundTag tileTag = tileEntitiesTag.getCompound(i);
                    if (tileTag.contains("Pos", 9)) {
                        IntArrayTag posTag = (IntArrayTag) tileTag.get("Pos");
                        if (posTag != null && posTag.size() >= 3) {
                            int relX = posTag.get(0).getAsInt();
                            int relY = posTag.get(1).getAsInt();
                            int relZ = posTag.get(2).getAsInt();
                            BlockPos worldPos = basePlacementPos.offset(relX, relY, relZ);
                            BlockEntity be = level.getBlockEntity(worldPos);
                            if (be != null) {
                                CompoundTag blockEntityTag = tileTag.copy();
                                blockEntityTag.putInt("x", worldPos.getX());
                                blockEntityTag.putInt("y", worldPos.getY());
                                blockEntityTag.putInt("z", worldPos.getZ());
                                be.load(blockEntityTag);
                                be.setChanged();
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            LOGGER.error("Failed to load or parse schematic file", e);
        }
        return data;
    }
    public static BlockState parseBlockState(String input) {
        try {
            BlockStateParser.BlockResult result = BlockStateParser.parseForBlock(
                    BuiltInRegistries.BLOCK.asLookup(),
                    new StringReader(input),
                    false
            );
            return result.blockState();
        } catch (Exception e) {
            LOGGER.warn("Failed to parse blockstate string: {}, defaulting to AIR", input);
            return Blocks.AIR.defaultBlockState();
        }
    }
    public static int[] readVarIntArray(byte[] byteArray, int expectedSize) {
        int[] result = new int[expectedSize];
        int bytesIndex = 0;
        for (int i = 0; i < expectedSize; i++) {
            int value = 0;
            int varintLength = 0;
            while (bytesIndex < byteArray.length) {
                byte b = byteArray[bytesIndex++];
                value |= (b & 0x7F) << (varintLength * 7);
                if ((b & 0x80) == 0) {
                    break;
                }
                varintLength++;
            }
            result[i] = value;
        }
        return result;
    }
}