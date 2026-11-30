package com.zooi.wkartifacts.network;
import com.zooi.wkartifacts.client.render.SonarRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;
public class SonarPingPacket {
    private final Map<BlockPos, Integer> oreColors;
    public SonarPingPacket(Map<BlockPos, Integer> oreColors) {
        this.oreColors = oreColors;
    }
    public SonarPingPacket(FriendlyByteBuf buf) {
        int count = buf.readVarInt();
        this.oreColors = new HashMap<>(count);
        for (int i = 0; i < count; i++) {
            this.oreColors.put(buf.readBlockPos(), buf.readInt());
        }
    }
    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(oreColors.size());
        for (Map.Entry<BlockPos, Integer> entry : oreColors.entrySet()) {
            buf.writeBlockPos(entry.getKey());
            buf.writeInt(entry.getValue());
        }
    }
    public void handle(Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
                if (oreColors.isEmpty()) {
                    SonarRenderer.clearAll();
                } else {
                    SonarRenderer.updatePulses(oreColors);
                }
            });
        });
        ctx.setPacketHandled(true);
    }
}