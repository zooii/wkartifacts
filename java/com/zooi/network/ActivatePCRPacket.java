package com.zooi.wkartifacts.network;
import com.zooi.wkartifacts.WKArtifacts;
import com.zooi.wkartifacts.block.PCRBlock;
import com.zooi.wkartifacts.block.PCRPortalBlock;
import com.zooi.wkartifacts.block.PortalPeriphery;
import com.zooi.wkartifacts.block.entity.PCRBlockEntity;
import com.zooi.wkartifacts.block.entity.PCRPortalBlockEntity;
import com.zooi.wkartifacts.worldgen.structure.DeltaStructureManager;
import com.zooi.wkartifacts.worldgen.structure.PCRAssembly;
import com.zooi.wkartifacts.worldgen.structure.RhoStructureManager;
import com.zooi.wkartifacts.worldgen.structure.ThetaStructureManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;
public class ActivatePCRPacket {
    private final BlockPos pcrPos;
    private final String periphery;
    private final String xStr;
    private final String yStr;
    private final String zStr;
    public ActivatePCRPacket(BlockPos pcrPos, String periphery, String xStr, String yStr, String zStr) {
        this.pcrPos = pcrPos;
        this.periphery = periphery;
        this.xStr = xStr;
        this.yStr = yStr;
        this.zStr = zStr;
    }
    public ActivatePCRPacket(FriendlyByteBuf buf) {
        this.pcrPos = buf.readBlockPos();
        this.periphery = buf.readUtf(32);
        this.xStr = buf.readUtf(32);
        this.yStr = buf.readUtf(32);
        this.zStr = buf.readUtf(32);
    }
    public void encode(FriendlyByteBuf buf) {
        buf.writeBlockPos(this.pcrPos);
        buf.writeUtf(this.periphery, 32);
        buf.writeUtf(this.xStr, 32);
        buf.writeUtf(this.yStr, 32);
        buf.writeUtf(this.zStr, 32);
    }
    public static void handle(ActivatePCRPacket packet, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player == null) return;
            ServerLevel overworld = player.getServer().getLevel(Level.OVERWORLD);
            if (overworld == null) return;
            BlockPos pos = packet.pcrPos;
            BlockState state = overworld.getBlockState(pos);
            if (!(state.getBlock() instanceof PCRBlock)) return;
            BlockEntity pcrBE = overworld.getBlockEntity(pos);
            if (!(pcrBE instanceof PCRBlockEntity pcr) || pcr.isOnCooldown() || pcr.isActive() || pcr.isCharging()) {
                overworld.playSound(null, pos, WKArtifacts.PCR_ERROR.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
                return;
            }
            Direction facing = state.getValue(PCRBlock.FACING);
            PCRAssembly assembly = PCRAssembly.get();
            if (!assembly.isLoaded() || !assembly.findMissing(overworld, pos, facing).isEmpty()) {
                overworld.playSound(null, pos, WKArtifacts.PCR_ERROR.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
                return;
            }
            BlockPos overworldPortalPos = assembly.portalPos(pos, facing);
            int targetX = parseCoord(packet.xStr, pos.getX());
            int targetY = parseCoord(packet.yStr, pos.getY());
            int targetZ = parseCoord(packet.zStr, pos.getZ());
            BlockPos targetDestinationPos = new BlockPos(targetX, targetY, targetZ);
            PortalPeriphery periphery = PortalPeriphery.fromName(packet.periphery);
            ResourceKey<Level> targetDimKey = switch (periphery) {
                case RHO -> WKArtifacts.RHO_KEY;
                case THETA -> WKArtifacts.THETA_KEY;
                case DELTA -> WKArtifacts.DELTA_KEY;
                //default -> WKArtifacts.THETA_KEY;
            };
            ServerLevel targetLevel = player.getServer().getLevel(targetDimKey);
            if (targetLevel == null) return;
            pcr.setTargetDestination(packet.periphery, targetDestinationPos);
            switch (periphery) {
                case RHO -> RhoStructureManager.generateRho(targetLevel, RhoStructureManager.COURSE_ORIGIN, Level.OVERWORLD, targetDestinationPos, overworldPortalPos);
                case THETA -> ThetaStructureManager.generateTheta(targetLevel, ThetaStructureManager.COURSE_ORIGIN, Level.OVERWORLD, targetDestinationPos, overworldPortalPos);
                case DELTA -> DeltaStructureManager.generateDelta(targetLevel, DeltaStructureManager.COURSE_ORIGIN, Level.OVERWORLD, targetDestinationPos, overworldPortalPos);
                default -> ThetaStructureManager.generateTheta(targetLevel, ThetaStructureManager.COURSE_ORIGIN, Level.OVERWORLD, targetDestinationPos, overworldPortalPos);
            }
            pcr.startCharging();
        });
        ctx.setPacketHandled(true);
    }
    private static int parseCoord(String input, int defaultVal) {
        if (input == null || input.isEmpty() || input.equalsIgnoreCase("AUTO")) return defaultVal;
        try { return Integer.parseInt(input); } catch (NumberFormatException e) { return defaultVal; }
    }
    public static String getTargetEnvironmentStatus(Level level, BlockPos pos) {
        if (level == null) return "§6[UNKNOWN]";
        if (pos.getY() < level.getMinBuildHeight() || pos.getY() >= level.getMaxBuildHeight()) {
            return "§6[VOID HAZARD]";
        }
        BlockState stateAtFeet = level.getBlockState(pos);
        BlockState stateAtHead = level.getBlockState(pos.above());
        BlockState stateBelow = level.getBlockState(pos.below());
        int airDropCount = 0;
        BlockPos scanPos = pos.below();
        while (scanPos.getY() >= level.getMinBuildHeight() && level.getBlockState(scanPos).isAir() && airDropCount < 5) {
            airDropCount++;
            scanPos = scanPos.below();
        }
        if (stateAtFeet.is(Blocks.LAVA) || stateAtHead.is(Blocks.LAVA) || stateBelow.is(Blocks.LAVA)) {
            return "§6[HAZARD: LAVA]";
        } else if (stateAtFeet.is(Blocks.WATER) || stateAtHead.is(Blocks.WATER)) {
            return "§6[SUBMERGED: WATER]";
        } else if (stateAtFeet.isSolidRender(level, pos) || stateAtHead.isSolidRender(level, pos.above())) {
            return "§6[OBSTRUCTED: SOLID]";
        } else if (airDropCount > 4) {
            return "§6[UNSTABLE: HIGH FALL]";
        } else if (airDropCount > 0) {
            return "§6[UNSTABLE: LOW FALL]";
        } else {
            return "§6[CLEAR / SAFE]";
        }
    }
}
