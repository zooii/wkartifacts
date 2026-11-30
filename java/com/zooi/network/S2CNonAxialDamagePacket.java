package com.zooi.wkartifacts.network;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;
public class S2CNonAxialDamagePacket {
    public S2CNonAxialDamagePacket() {}
    public S2CNonAxialDamagePacket(FriendlyByteBuf buf) {}
    public void encode(FriendlyByteBuf buf) {}
    public static void handle(S2CNonAxialDamagePacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {com.zooi.wkartifacts.client.shader.NonAxialShaderRenderer.trigger(20);}));
        context.setPacketHandled(true);
    }
}