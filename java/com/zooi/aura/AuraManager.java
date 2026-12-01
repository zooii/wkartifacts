package com.zooi.wkartifacts.aura;

import com.zooi.wkartifacts.WKArtifacts;
import com.zooi.wkartifacts.item.ScissorsItem;
import com.zooi.wkartifacts.network.AuraSyncPacket;
import com.zooi.wkartifacts.network.NetworkHandler;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.ForgeRegistries;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
@Mod.EventBusSubscriber(modid = WKArtifacts.MOD_ID)
public class AuraManager {
    public static final int BIT_DELTA = 1;
    public static final int BIT_RHO = 2;
    public static final int BIT_THETA = 4;
    public static final int BIT_SCISSORS = 8;
    public static final int BIT_PHASED = 16;
    // ======================= TUNING =======================
    // How many DIFFERENT artifacts of a periphery it takes to get its aura
    private static final int DELTA_REQUIRED = 3;
    private static final int RHO_REQUIRED = 2;
    private static final int THETA_REQUIRED = 1;
    // ======================================================
    private static final Map<UUID, Integer> LAST_SENT = new HashMap<>();
    private static boolean has(Player player, String registryName) {
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(WKArtifacts.MOD_ID, registryName));
        if (item == null || item == Items.AIR) return false;
        for (ItemStack stack : player.getInventory().items) {
            if (stack.is(item)) return true;
        }
        for (ItemStack stack : player.getInventory().offhand) {
            if (stack.is(item)) return true;
        }
        return false;
    }
    private static boolean hasFloatingScissors(Player player) {
        ItemStack main = player.getMainHandItem();
        for (ItemStack s : player.getInventory().items) {
            if (s.getItem() instanceof ScissorsItem && ScissorsItem.isAwake(s) && s != main) return true;
        }
        return false;
    }
    private static int countOwned(Player player, List<String> names) {
        int owned = 0;
        for (String name : names) {
            if (has(player, name)) owned++;
        }
        return owned;
    }
    /** Which auras this player currently qualifies for, as a bitmask. */
    public static int computeBits(Player player) {
        int bits = 0;
        if (com.zooi.wkartifacts.event.AbsencePhaseEvents.isPhased(player)) return BIT_PHASED;
        if (countOwned(player, WKArtifacts.DELTA_ARTIFACTS) >= DELTA_REQUIRED) bits |= BIT_DELTA;
        if (countOwned(player, WKArtifacts.RHO_ARTIFACTS) >= RHO_REQUIRED) bits |= BIT_RHO;
        if (countOwned(player, WKArtifacts.THETA_ARTIFACTS) >= THETA_REQUIRED) bits |= BIT_THETA;
        if (hasFloatingScissors(player)) bits |= BIT_SCISSORS;
        return bits;
    }
    public static void sync(ServerPlayer player) {
        int bits = computeBits(player);
        LAST_SENT.put(player.getUUID(), bits);
        NetworkHandler.INSTANCE.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), new AuraSyncPacket(player.getId(), bits));
    }
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        if (player.tickCount % 10 != 0) return;
        int bits = computeBits(player);
        Integer last = LAST_SENT.get(player.getUUID());
        if (last == null || last.intValue() != bits || player.tickCount % 100 == 0) {
            sync(player);
        }
    }
    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof Player target && event.getEntity() instanceof ServerPlayer viewer) {
            int bits = computeBits(target);
            if (bits != 0) {
                NetworkHandler.INSTANCE.send(PacketDistributor.PLAYER.with(() -> viewer), new AuraSyncPacket(target.getId(), bits));
            }
        }
    }
    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        LAST_SENT.remove(event.getEntity().getUUID());
    }
}