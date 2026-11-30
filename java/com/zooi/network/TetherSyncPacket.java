package com.zooi.wkartifacts.network;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import java.util.function.Supplier;
public class TetherSyncPacket {
    private final int entityId;
    private final boolean active;
    private final double x, y, z;
    public TetherSyncPacket(int entityId, boolean active, double x, double y, double z) {
        this.entityId = entityId;
        this.active = active;
        this.x = x;
        this.y = y;
        this.z = z;
    }
    public TetherSyncPacket(FriendlyByteBuf buf) {
        this.entityId = buf.readVarInt();
        this.active = buf.readBoolean();
        this.x = buf.readDouble();
        this.y = buf.readDouble();
        this.z = buf.readDouble();
    }
    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(this.entityId);
        buf.writeBoolean(this.active);
        buf.writeDouble(this.x);
        buf.writeDouble(this.y);
        buf.writeDouble(this.z);
    }
    public static void handle(TetherSyncPacket p, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.zooi.wkartifacts.client.render.TetherRenderer.apply(p.entityId, p.active, p.x, p.y, p.z)));
        ctx.setPacketHandled(true);
    }
}