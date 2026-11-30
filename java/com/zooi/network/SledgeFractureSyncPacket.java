package com.zooi.wkartifacts.network;
import com.zooi.wkartifacts.client.render.FractureRiftRenderer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import java.util.function.Supplier;
public class SledgeFractureSyncPacket {
    private final int id;
    private final double ex, ey, ez, xx, xy, xz;
    private final long start;
    public SledgeFractureSyncPacket(int id, double ex, double ey, double ez, double xx, double xy, double xz, long start) {
        this.id = id;
        this.ex = ex; this.ey = ey; this.ez = ez;
        this.xx = xx; this.xy = xy; this.xz = xz;
        this.start = start;
    }
    public SledgeFractureSyncPacket(FriendlyByteBuf buf) {
        this.id = buf.readVarInt();
        this.ex = buf.readDouble(); this.ey = buf.readDouble(); this.ez = buf.readDouble();
        this.xx = buf.readDouble(); this.xy = buf.readDouble(); this.xz = buf.readDouble();
        this.start = buf.readLong();
    }
    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(this.id);
        buf.writeDouble(this.ex); buf.writeDouble(this.ey); buf.writeDouble(this.ez);
        buf.writeDouble(this.xx); buf.writeDouble(this.xy); buf.writeDouble(this.xz);
        buf.writeLong(this.start);
    }
    public static void handle(SledgeFractureSyncPacket p, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> FractureRiftRenderer.apply(p.id, p.ex, p.ey, p.ez, p.xx, p.xy, p.xz, p.start)));
        ctx.setPacketHandled(true);
    }
}