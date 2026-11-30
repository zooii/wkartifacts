package com.zooi.wkartifacts.network;
import com.zooi.wkartifacts.item.NoteItem;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;
public class UpdateNotePacket {
    private final String text;
    private final String title;
    public UpdateNotePacket(String text, String title) {
        this.text = text;
        this.title = title;
    }
    public static void encode(UpdateNotePacket packet, FriendlyByteBuf buf) {
        buf.writeUtf(packet.text);
        buf.writeUtf(packet.title);
    }
    public static UpdateNotePacket decode(FriendlyByteBuf buf) {
        return new UpdateNotePacket(buf.readUtf(), buf.readUtf());
    }
    public static void handle(UpdateNotePacket packet, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> {
            Player player = context.get().getSender();
            if (player != null) {
                ItemStack stack = player.getMainHandItem();
                if (!(stack.getItem() instanceof NoteItem)) {
                    stack = player.getOffhandItem();
                }
                if (stack.getItem() instanceof NoteItem) {
                    CompoundTag tag = stack.getOrCreateTag();
                    tag.putString("NoteText", packet.text);
                    tag.putString("NoteTitle", packet.title);
                    // Update item display name (like Anvil renaming)
                    if (!packet.title.isBlank()) {
                        stack.setHoverName(Component.literal(packet.title));
                    } else {
                        stack.resetHoverName();
                    }
                }
            }
        });
        context.get().setPacketHandled(true);
    }
}