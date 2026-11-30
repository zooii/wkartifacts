package com.zooi.wkartifacts.network;
import com.zooi.wkartifacts.event.RhoBlessingEvents;
import com.zooi.wkartifacts.item.RhoBlessingItem;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;
public class C2SJudgementFlightPacket {
    private final boolean active;
    public C2SJudgementFlightPacket(boolean active) {
        this.active = active;
    }
    public C2SJudgementFlightPacket(FriendlyByteBuf buf) {
        this.active = buf.readBoolean();
    }
    public void encode(FriendlyByteBuf buf) {
        buf.writeBoolean(active);
    }
    public static void handle(C2SJudgementFlightPacket message, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null) return;
            boolean canFly = message.active
                    && RhoBlessingEvents.getBlessingLevel(player, RhoBlessingItem.BlessingType.JUDGEMENT) > 0
                    && !player.onGround()
                    && !player.isInWater()
                    && !player.onClimbable()
                    && !player.isSpectator();
            RhoBlessingEvents.setJudgementFlight(player, canFly);
        });
        context.setPacketHandled(true);
    }
}