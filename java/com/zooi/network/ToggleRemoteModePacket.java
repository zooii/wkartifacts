package com.zooi.wkartifacts.network;
import com.zooi.wkartifacts.item.RemoteItem;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;
import java.util.function.Supplier;
public class ToggleRemoteModePacket {
    public ToggleRemoteModePacket() {}
    public ToggleRemoteModePacket(FriendlyByteBuf buf) {}
    public void encode(FriendlyByteBuf buf) {}
    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player != null) {
                ItemStack stack = player.getMainHandItem();
                if (stack.getItem() instanceof RemoteItem) {
                    boolean currentMode = stack.getOrCreateTag().getBoolean("GlitchMode");
                    boolean newMode = !currentMode;
                    stack.getOrCreateTag().putBoolean("GlitchMode", newMode);
                    player.displayClientMessage(Component.literal("§7Remote Mode: " + (newMode ? "§fREBAR MANIFEST" : "§fNODE MANIFEST")),true);
                }
            }
        });
        ctx.get().setPacketHandled(true);
    }
}