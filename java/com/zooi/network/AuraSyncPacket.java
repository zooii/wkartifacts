package com.zooi.wkartifacts.network;
import com.zooi.wkartifacts.aura.AuraClient;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import java.util.function.Supplier;
public class AuraSyncPacket {
    private final int entityId;
    private final int bits;
    public AuraSyncPacket(int entityId, int bits) {
        this.entityId = entityId;
        this.bits = bits;
    }
    public AuraSyncPacket(FriendlyByteBuf buf) {
        this.entityId = buf.readVarInt();
        this.bits = buf.readVarInt();
    }
    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(this.entityId);
        buf.writeVarInt(this.bits);
    }
    public static void handle(AuraSyncPacket packet, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> AuraClient.apply(packet.entityId, packet.bits)));
        ctx.setPacketHandled(true);
    }
}