package com.zooi.wkartifacts.event;
import com.zooi.wkartifacts.WKArtifacts;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
@Mod.EventBusSubscriber(modid = WKArtifacts.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class PeripheryEvents {
    public enum Periphery {
        DELTA(WKArtifacts.DELTA_KEY),
        RHO(WKArtifacts.RHO_KEY),
        THETA(WKArtifacts.THETA_KEY);
        private final net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dimensionKey;
        Periphery(net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dimensionKey) {
            this.dimensionKey = dimensionKey;
        }
    }
    public static boolean peripheryCheck(Player player,Periphery... peripheries) {
        if (player == null || peripheries == null) {return false;}
        var dimension = player.level().dimension();
        for (Periphery periphery : peripheries) {
            if (periphery != null && dimension.equals(periphery.dimensionKey)) {return true;}
        }
        return false;
    }
    public static boolean peripheryCheckExcept(Player player,Periphery... excluded) {
        if (player == null) {return false;}
        var dimension = player.level().dimension();
        for (Periphery periphery : Periphery.values()) {
            if (dimension.equals(periphery.dimensionKey)) {
                for (Periphery exclusion : excluded) {
                    if (periphery == exclusion) {
                        return false;
                    }
                }
                return true;
            }
        }
        return false;
    }
    @SubscribeEvent
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        Player player = event.getPlayer();
        if (peripheryCheck(player, Periphery.values())) {
            if (!player.isCreative()) {
                event.setCanceled(true);
            }
        }
    }
    @SubscribeEvent
    public static void onBlockPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getEntity() instanceof Player player) {
            if (peripheryCheck(player, Periphery.values())) {
                if (!player.isCreative()) {
                    event.setCanceled(true);
                    if (player instanceof ServerPlayer serverPlayer) {
                        serverPlayer.containerMenu.sendAllDataToRemote();
                    }
                }
            }
        }
    }
    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        if (peripheryCheck(player, Periphery.values())) {
            if (!player.isCreative()) {
                if (!event.getItemStack().isEmpty()) {
                    event.setCanceled(true);
                    if (player instanceof ServerPlayer serverPlayer) {
                        serverPlayer.containerMenu.sendAllDataToRemote();
                    }
                }
            }
        }
    }
}