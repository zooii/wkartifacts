package com.zooi.wkartifacts.block.entity;
import com.zooi.wkartifacts.WKArtifacts;
import com.zooi.wkartifacts.client.ClientSoundHandler;
import com.zooi.wkartifacts.client.render.MonolithRenderer;
import net.minecraft.advancements.Advancement;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public class PCRPortalBlockEntity extends BlockEntity {
    private ResourceKey<Level> destinationDimension = Level.OVERWORLD;
    private BlockPos destinationPos = BlockPos.ZERO;
    private ResourceKey<Level> linkedDimension = null;
    private BlockPos linkedPortalPos = null;
    private BlockPos sourcePCRPos = null;
    private int closeTimer = -1;
    private int animTick = 0;
    public PCRPortalBlockEntity(BlockPos pos, BlockState state) {
        super(WKArtifacts.PCR_PORTAL_BE.get(), pos, state);
    }
    public void setDestination(ResourceKey<Level> dimension, BlockPos pos) {
        this.destinationDimension = dimension;
        this.destinationPos = pos;
        setChanged();
    }
    public void setLinkedPortal(ResourceKey<Level> dimension, BlockPos pos) {
        this.linkedDimension = dimension;
        this.linkedPortalPos = pos;
        setChanged();
    }
    public void startAutoCloseTimer(int ticks) {
        if (this.closeTimer < 0) {
            this.closeTimer = ticks;
            setChanged();
        }
    }
    public static void clientTick(Level level, BlockPos pos, BlockState state, PCRPortalBlockEntity be) {
        // The spiral belongs to the monolith, so only in the Rho dimension (not the plain rift at the PCR)
        if (!level.dimension().equals(WKArtifacts.RHO_KEY)) return;

        double cx = pos.getX() + 0.5D, cz = pos.getZ() + 0.5D;
        double height = MonolithRenderer.HEIGHT + 0.5D;
        // centered a bit above the monolith's middle
        double cy = pos.getY() + MonolithRenderer.FLOOR_OFFSET + MonolithRenderer.HEIGHT * 0.5D + 0.35D;
        double t = level.getGameTime() * 0.08D;
        int points = 14;
        double radius = 0.55D;
        double px = 0, py = 0, pz = 0;
        for (int i = 0; i <= points; i++) {
            double prog = i / (double) points;
            double ang = prog * Math.PI * 4.0D + t; // two full turns
            double x = cx + Math.cos(ang) * radius;
            double y = cy - height / 2.0D + prog * height;
            double z = cz + Math.sin(ang) * radius;
            if (i > 0) {
                level.addParticle(WKArtifacts.RHO_LINE_PARTICLE.get(), px, py, pz, x - px, y - py, z - pz);
            }
            px = x; py = y; pz = z;
        }
    }
    public void setSourcePCRPos(BlockPos pcrPos) {
        this.sourcePCRPos = pcrPos;
        setChanged();
    }
    public BlockPos getSourcePCRPos() {
        return this.sourcePCRPos;
    }
    public void teleportPlayer(ServerPlayer player) {
        if (this.level == null || this.level.isClientSide()) return;
        if (this.level.dimension().equals(WKArtifacts.RHO_KEY)) {
            Advancement advancement = player.getServer().getAdvancements().getAdvancement( new ResourceLocation(WKArtifacts.MOD_ID, "sacrificial_due"));
            if (advancement != null) {
                player.getAdvancements().award(advancement, "complete_rho_c");
            }
        }
        ServerLevel targetLevel = player.getServer().getLevel(this.destinationDimension);
        if (targetLevel != null) {
            player.setPortalCooldown();
            player.teleportTo(
                    targetLevel,
                    this.destinationPos.getX() + 0.5,
                    this.destinationPos.getY(),
                    this.destinationPos.getZ() + 0.5,
                    player.getYRot(),
                    player.getXRot()
            );
            ResourceKey<Level> here = this.level.dimension();
            boolean inPeriphery = here.equals(WKArtifacts.DELTA_KEY)
                    || here.equals(WKArtifacts.RHO_KEY)
                    || here.equals(WKArtifacts.THETA_KEY);

            if (inPeriphery) {
                if (this.linkedDimension != null && this.linkedPortalPos != null) {
                    ServerLevel linkedLevel = player.getServer().getLevel(this.linkedDimension);
                    if (linkedLevel != null && linkedLevel.getBlockEntity(this.linkedPortalPos) instanceof PCRPortalBlockEntity targetBE) {
                        targetBE.startAutoCloseTimer(400); //20s
                    }
                }
            }
        }
    }
    public static void serverTick(Level level, BlockPos pos, BlockState state, PCRPortalBlockEntity be) {
        if (level == null || level.isClientSide()) return;
        if (be.closeTimer > 0) {
            be.closeTimer--;
            be.setChanged();
        } else if (be.closeTimer == 0) {
            be.closeTimer = -1;
            be.closePortalAndLink();
        }
    }
    public void closePortalAndLink() {
        if (this.level == null || this.level.isClientSide()) return;
        if (this.sourcePCRPos != null && this.level.getBlockEntity(this.sourcePCRPos) instanceof PCRBlockEntity pcrBE) {
            pcrBE.triggerBreakdownCooldown();
        }
        if (this.linkedDimension != null && this.linkedPortalPos != null) {
            ServerLevel linkedLevel = this.level.getServer().getLevel(this.linkedDimension);
            if (linkedLevel != null) {
                linkedLevel.getChunkSource().addRegionTicket(
                        net.minecraft.server.level.TicketType.PORTAL,
                        new net.minecraft.world.level.ChunkPos(this.linkedPortalPos),
                        1,
                        this.linkedPortalPos
                );
                if (linkedLevel.getBlockState(this.linkedPortalPos).is(WKArtifacts.PCR_PORTAL_BLOCK.get())) {
                    linkedLevel.setBlock(this.linkedPortalPos, Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }
        this.level.setBlock(this.worldPosition, Blocks.AIR.defaultBlockState(), 3);
    }
    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putString("DestDim", this.destinationDimension.location().toString());
        tag.put("DestPos", NbtUtils.writeBlockPos(this.destinationPos));
        if (this.linkedDimension != null) {
            tag.putString("LinkDim", this.linkedDimension.location().toString());
        }
        if (this.linkedPortalPos != null) {
            tag.put("LinkPos", NbtUtils.writeBlockPos(this.linkedPortalPos));
        }
        if (this.sourcePCRPos != null) {
            tag.put("SourcePCRPos", NbtUtils.writeBlockPos(this.sourcePCRPos));
        }
        tag.putInt("CloseTimer", this.closeTimer);
    }
    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.contains("DestDim")) {
            this.destinationDimension = ResourceKey.create(Registries.DIMENSION, new ResourceLocation(tag.getString("DestDim")));
        }
        if (tag.contains("DestPos")) {
            this.destinationPos = NbtUtils.readBlockPos(tag.getCompound("DestPos"));
        }
        if (tag.contains("LinkDim")) {
            this.linkedDimension = ResourceKey.create(Registries.DIMENSION, new ResourceLocation(tag.getString("LinkDim")));
        }
        if (tag.contains("LinkPos")) {
            this.linkedPortalPos = NbtUtils.readBlockPos(tag.getCompound("LinkPos"));
        }
        if (tag.contains("SourcePCRPos")) {
            this.sourcePCRPos = NbtUtils.readBlockPos(tag.getCompound("SourcePCRPos"));
        }
        if (tag.contains("CloseTimer")) {
            this.closeTimer = tag.getInt("CloseTimer");
        }
    }
    @Override
    public void onLoad() {
        super.onLoad();
        if (this.level != null && this.level.isClientSide()) {
            ClientSoundHandler.playPortalLoop(this);
        }
    }
    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(this.worldPosition).inflate(1.5D, 2.5D, 1.5D);
    }
    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = super.getUpdateTag();
        saveAdditional(tag);
        return tag;
    }
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}