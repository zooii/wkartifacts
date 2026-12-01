package com.zooi.wkartifacts.network;

import com.zooi.wkartifacts.client.AbsencePhaseClient;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** active = true: phase begins and lasts `duration` ticks. active = false: duration 0 = ended normally, -1 = cut short. */
public class S2CAbsencePhasePacket {
    private final boolean active;
    private final int duration;

    public S2CAbsencePhasePacket(boolean active, int duration) {
        this.active = active;
        this.duration = duration;
    }

    public S2CAbsencePhasePacket(FriendlyByteBuf buf) {
        this.active = buf.readBoolean();
        this.duration = buf.readVarInt() - 1;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeBoolean(this.active);
        buf.writeVarInt(this.duration + 1); // +1 so that -1 fits in a VarInt
    }

    public static void handle(S2CAbsencePhasePacket p, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> AbsencePhaseClient.receive(p.active, p.duration)));
        ctx.setPacketHandled(true);
    }
}