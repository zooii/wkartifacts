package com.zooi.wkartifacts.client;
import com.zooi.wkartifacts.WKArtifacts;
import com.zooi.wkartifacts.item.TranslocatorItem;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
@Mod.EventBusSubscriber(modid = WKArtifacts.MOD_ID,value = Dist.CLIENT,bus = Mod.EventBusSubscriber.Bus.FORGE)
public class ClientRenderEvents {
    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null) {return;}
        ItemStack stack = event.getItemStack();
        if (!stack.isEmpty() && stack.getItem() instanceof TranslocatorItem && player.isUsingItem()) {
            float equipProgress = event.getEquipProgress();
            if (equipProgress > 0.0F) {
                event.getPoseStack().translate(
                        0.0D,
                        0.6D * equipProgress,
                        0.0D
                );
            }
        }
    }
}