package com.zooi.wkartifacts.network;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;
public class S2CRhoBlessingSyncPacket {
    private final int playerId;
    private final boolean isFlying;
    public S2CRhoBlessingSyncPacket(int playerId, boolean isFlying) {
        this.playerId = playerId;
        this.isFlying = isFlying;
    }
    public S2CRhoBlessingSyncPacket(FriendlyByteBuf buf) {
        this.playerId = buf.readInt();
        this.isFlying = buf.readBoolean();
    }
    public void encode(FriendlyByteBuf buf) {
        buf.writeInt(playerId);
        buf.writeBoolean(isFlying);
    }
    public static void handle(S2CRhoBlessingSyncPacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null) return;
            Entity entity = mc.level.getEntity(msg.playerId);
            if (entity instanceof Player targetPlayer) {
                targetPlayer.getPersistentData().putBoolean("JudgementFlight", msg.isFlying);
            }
        }));
        context.setPacketHandled(true);
    }
}