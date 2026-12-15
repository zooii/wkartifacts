package com.zooi.wkartifacts.event;
import com.zooi.wkartifacts.item.CleaverItem;
import com.zooi.wkartifacts.network.C2SDoubleJumpPacket;
import com.zooi.wkartifacts.network.NetworkHandler;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.player.CriticalHitEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import com.zooi.wkartifacts.WKArtifacts;
import net.minecraftforge.network.PacketDistributor;
@Mod.EventBusSubscriber(modid = WKArtifacts.MOD_ID)
public class PlayerEvents {
    @SubscribeEvent
    public static void onPlayerAttacked(LivingAttackEvent event) {
        if (!(event.getEntity() instanceof Player player))
            return;
        if (player.getPersistentData().getInt("WKA_NFTicks") <= 0)
            return;
        if (event.getSource().getEntity() instanceof LivingEntity) {
            event.setCanceled(true);
        }
    }
    @SubscribeEvent
    public static void onPlayerTick(net.minecraftforge.event.TickEvent.PlayerTickEvent event) {
        if (event.phase != net.minecraftforge.event.TickEvent.Phase.END)
            return;
        Player player = event.player;
        int ticks = player.getPersistentData().getInt("WKA_NFTicks");
        if (ticks > 0) {
            player.getPersistentData().putInt("WKA_NFTicks", ticks - 1);
        }
    }
    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        C2SDoubleJumpPacket.clearPlayer(event.getEntity().getUUID());
    }
    @SubscribeEvent
    public static void onPlayerHurt(net.minecraftforge.event.entity.living.LivingHurtEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (event.getSource().is(WKArtifacts.NON_AXIAL) || event.getSource().is(WKArtifacts.NON_AXIAL_BYEN)) {
            NetworkHandler.INSTANCE.send(
                    PacketDistributor.PLAYER.with(() -> player), new com.zooi.wkartifacts.network.S2CNonAxialDamagePacket()
            );
            player.level().playSound(
                    null, player.getX(), player.getY(), player.getZ(),
                    WKArtifacts.DAMAGE_NON_AXIAL.get(),
                    SoundSource.PLAYERS, 0.4F, 1.0F
            );
        }
        if (player.getPersistentData().getInt("WKA_NFTicks") <= 0) return;
        if (event.getSource().is(net.minecraft.world.damagesource.DamageTypes.FALL)) {
            if (event.getAmount() <= 3.0F) {
                event.setCanceled(true);
            } else {
                event.setAmount(event.getAmount() / 8.0F);
            }
        }
    }
    @SubscribeEvent
    public static void onCrit(CriticalHitEvent event) {
        Player player = event.getEntity();
        if (player.getMainHandItem().getItem() instanceof CleaverItem cleaver) {
            if (event.isVanillaCritical()) {
                cleaver.wasLastHitCrit = true;
            }
        }
    }
}