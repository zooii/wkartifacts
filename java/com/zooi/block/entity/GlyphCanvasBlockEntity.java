package com.zooi.wkartifacts.block.entity;
import com.zooi.wkartifacts.WKArtifacts;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
public class GlyphCanvasBlockEntity extends BlockEntity {
    private int glyphIndex = 0;
    private int canvasSize = 1;
    public GlyphCanvasBlockEntity(BlockPos pos, BlockState state) {
        super(WKArtifacts.GLYPH_CANVAS_BE.get(), pos, state);
    }
    public void setCanvasData(int glyphIndex, int size) {
        this.glyphIndex = glyphIndex;
        this.canvasSize = size;
        this.setChanged();
        if (this.level != null) {
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 3);
        }
    }
    public int getGlyphIndex() { return glyphIndex; }
    public int getCanvasSize() { return canvasSize; }
    @Override
    protected void saveAdditional(@NotNull CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("GlyphIndex", glyphIndex);
        tag.putInt("CanvasSize", canvasSize);
    }
    @Override
    public void load(@NotNull CompoundTag tag) {
        super.load(tag);
        this.glyphIndex = tag.getInt("GlyphIndex");
        this.canvasSize = tag.getInt("CanvasSize");
    }
    @Override
    public @NotNull CompoundTag getUpdateTag() {
        CompoundTag tag = super.getUpdateTag();
        saveAdditional(tag);
        return tag;
    }
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}