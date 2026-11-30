package com.zooi.wkartifacts.network;
import com.zooi.wkartifacts.event.SpearRecallHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.InteractionHand;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;
public class RecallPacket {
    public RecallPacket() {
    }
    public RecallPacket(FriendlyByteBuf buf) {
    }
    public void encode(FriendlyByteBuf buf) {
    }
    public void handle(Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            if (context.getSender() != null) {
                SpearRecallHandler.handleRecall(context.getSender(),InteractionHand.MAIN_HAND);
            }
        });
        context.setPacketHandled(true);
    }
}