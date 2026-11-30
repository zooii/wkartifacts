package com.zooi.wkartifacts.worldgen.structure;
import com.mojang.logging.LogUtils;
import com.zooi.wkartifacts.WKArtifacts;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
public class PCRAssembly {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String RESOURCE_PATH = "/assets/" + WKArtifacts.MOD_ID + "/structures/pcr_assembly.schem";
    private static final Block PCR_MARKER = Blocks.MAGENTA_GLAZED_TERRACOTTA;
    private static final Block PORTAL_MARKER = Blocks.DRIED_KELP_BLOCK;
    private static final Block ANY_BLOCK_MARKER = Blocks.BARRIER;
    private static final Block FREE_MARKER = Blocks.MAGMA_BLOCK;
    public static class Requirement {
        public final BlockPos offset;
        @Nullable
        public final BlockState state;
        public Requirement(BlockPos offset, @Nullable BlockState state) {
            this.offset = offset;
            this.state = state;
        }
    }
    private static PCRAssembly instance;
    public static synchronized PCRAssembly get() {
        if (instance == null) {
            instance = load();
        }
        return instance;
    }
    private final boolean loaded;
    private final List<Requirement> requirements;
    private final BlockPos portalOffset;
    private final Direction markerFacing;
    private final int reach;
    private final Map<Rotation, List<Requirement>> rotatedCache = new ConcurrentHashMap<>();
    private PCRAssembly(boolean loaded, List<Requirement> requirements, BlockPos portalOffset, Direction markerFacing) {
        this.loaded = loaded;
        this.requirements = requirements;
        this.portalOffset = portalOffset;
        this.markerFacing = markerFacing;

        int r = Math.max(Math.abs(portalOffset.getX()), Math.max(Math.abs(portalOffset.getY()), Math.abs(portalOffset.getZ())));
        for (Requirement req : requirements) {
            r = Math.max(r, Math.max(Math.abs(req.offset.getX()), Math.max(Math.abs(req.offset.getY()), Math.abs(req.offset.getZ()))));
        }
        this.reach = r;
    }
    public boolean isLoaded() {
        return loaded;
    }
    public int getReach() {
        return reach;
    }
    public static Rotation rotationFor(Direction from, Direction to) {
        int steps = (to.get2DDataValue() - from.get2DDataValue() + 4) % 4;
        return Rotation.values()[steps]; // NONE, CLOCKWISE_90, CLOCKWISE_180, COUNTERCLOCKWISE_90
    }
    public List<Requirement> requirementsFor(Direction pcrFacing) {
        Rotation rotation = rotationFor(markerFacing, pcrFacing);
        return rotatedCache.computeIfAbsent(rotation, rot -> {
            List<Requirement> out = new ArrayList<>(requirements.size());
            for (Requirement r : requirements) {
                out.add(new Requirement(r.offset.rotate(rot), r.state == null ? null : r.state.rotate(rot)));
            }
            return out;
        });
    }
    public BlockPos portalPos(BlockPos pcrPos, Direction pcrFacing) {
        Rotation rotation = rotationFor(markerFacing, pcrFacing);
        return pcrPos.offset(portalOffset.rotate(rotation));
    }
    public List<Requirement> findMissing(Level level, BlockPos pcrPos, Direction pcrFacing) {
        List<Requirement> missing = new ArrayList<>();
        for (Requirement r : requirementsFor(pcrFacing)) {
            BlockPos worldPos = pcrPos.offset(r.offset);
            if (!level.isLoaded(worldPos)) {
                missing.add(r);
                continue;
            }
            BlockState found = level.getBlockState(worldPos);
            boolean ok = (r.state == null) ? !found.isAir() : found.is(r.state.getBlock());
            if (!ok) {
                missing.add(r);
            }
        }
        return missing;
    }
    private static PCRAssembly empty() {
        return new PCRAssembly(false, new ArrayList<>(), BlockPos.ZERO, Direction.NORTH);
    }
    private static PCRAssembly load() {
        try (InputStream is = PCRAssembly.class.getResourceAsStream(RESOURCE_PATH)) {
            if (is == null) {
                LOGGER.error("[WKArtifacts] Could not find PCR assembly schematic at: {}", RESOURCE_PATH);
                return empty();
            }
            CompoundTag root = NbtIo.readCompressed(is);
            CompoundTag schem = root.contains("Schematic") ? root.getCompound("Schematic") : root;
            int width = schem.getShort("Width") & 0xFFFF;
            int height = schem.getShort("Height") & 0xFFFF;
            int length = schem.getShort("Length") & 0xFFFF;
            CompoundTag blocksTag = schem.contains("Blocks", 10) ? schem.getCompound("Blocks") : schem;
            CompoundTag paletteTag = blocksTag.getCompound("Palette");
            byte[] data = blocksTag.contains("Data", 7) ? blocksTag.getByteArray("Data") : blocksTag.getByteArray("BlockData");
            Map<Integer, BlockState> palette = new HashMap<>();
            for (String key : paletteTag.getAllKeys()) {
                palette.put(paletteTag.getInt(key), SchematicLoader.parseBlockState(key));
            }
            int[] indices = SchematicLoader.readVarIntArray(data, width * height * length);
            BlockPos marker = null;
            Direction markerFacing = Direction.NORTH;
            BlockPos portal = null;
            for (int y = 0; y < height; y++) {
                for (int z = 0; z < length; z++) {
                    for (int x = 0; x < width; x++) {
                        BlockState state = palette.getOrDefault(indices[(y * length + z) * width + x], Blocks.AIR.defaultBlockState());
                        if (marker == null && state.is(PCR_MARKER)) {
                            marker = new BlockPos(x, y, z);
                            if (state.hasProperty(HorizontalDirectionalBlock.FACING)) {
                                markerFacing = state.getValue(HorizontalDirectionalBlock.FACING);
                            }
                        } else if (portal == null && state.is(PORTAL_MARKER)) {
                            portal = new BlockPos(x, y, z);
                        }
                    }
                }
            }
            if (marker == null) {
                LOGGER.error("[WKArtifacts] pcr_assembly has no {} marker for the PCR block!", PCR_MARKER);
                return empty();
            }
            if (portal == null) {
                LOGGER.error("[WKArtifacts] pcr_assembly has no {} marker for the portal!", PORTAL_MARKER);
                return empty();
            }
            List<Requirement> requirements = new ArrayList<>();
            for (int y = 0; y < height; y++) {
                for (int z = 0; z < length; z++) {
                    for (int x = 0; x < width; x++) {
                        BlockState state = palette.getOrDefault(indices[(y * length + z) * width + x], Blocks.AIR.defaultBlockState());
                        if (state.isAir()) continue;
                        if (state.is(PCR_MARKER) || state.is(PORTAL_MARKER) || state.is(FREE_MARKER)) continue;
                        BlockPos offset = new BlockPos(x - marker.getX(), y - marker.getY(), z - marker.getZ());
                        requirements.add(new Requirement(offset, state.is(ANY_BLOCK_MARKER) ? null : state));
                    }
                }
            }
            BlockPos portalOffset = new BlockPos(portal.getX() - marker.getX(), portal.getY() - marker.getY(), portal.getZ() - marker.getZ());
            LOGGER.info("[WKArtifacts] PCR assembly loaded: {} required blocks", requirements.size());
            return new PCRAssembly(true, requirements, portalOffset, markerFacing);
        } catch (Exception e) {
            LOGGER.error("[WKArtifacts] Failed to load PCR assembly schematic", e);
            return empty();
        }
    }
    public static class Problem {
        public final Requirement requirement;
        public final boolean wrongBlock;

        public Problem(Requirement requirement, boolean wrongBlock) {
            this.requirement = requirement;
            this.wrongBlock = wrongBlock;
        }
    }
    public List<Problem> findProblems(Level level, BlockPos pcrPos, Direction pcrFacing) {
        List<Problem> problems = new ArrayList<>();
        for (Requirement r : requirementsFor(pcrFacing)) {
            BlockPos worldPos = pcrPos.offset(r.offset);
            if (!level.isLoaded(worldPos)) {
                problems.add(new Problem(r, false));
                continue;
            }
            BlockState found = level.getBlockState(worldPos);
            boolean ok = (r.state == null) ? !found.isAir() : found.is(r.state.getBlock());
            if (!ok) {
                problems.add(new Problem(r, !found.isAir()));
            }
        }
        return problems;
    }
}