package com.zooi.wkartifacts.network;

import com.zooi.wkartifacts.WKArtifacts;
import com.zooi.wkartifacts.event.RhoBlessingEvents;
import com.zooi.wkartifacts.event.TrinketEvents;
import com.zooi.wkartifacts.item.RhoBlessingItem;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

public class C2SDoubleJumpPacket {
    // Minimum time between two air jumps (any source). Stops a fast double-tap from burning both at once
    private static final int AIR_JUMP_GAP_TICKS = 8;
    private static final Map<UUID, Integer> LAST_AIR_JUMP = new HashMap<>();

    public C2SDoubleJumpPacket() {}
    public C2SDoubleJumpPacket(FriendlyByteBuf buf) {}
    public void encode(FriendlyByteBuf buf) {}

    public static void handle(C2SDoubleJumpPacket message, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null) {return;}
            if (player.onGround() || player.getAbilities().flying || player.isSpectator() || player.isInWater()
                    || player.onClimbable() || player.isFallFlying() || player.isPassenger()) {return;}

            int last = LAST_AIR_JUMP.getOrDefault(player.getUUID(), -100);
            if (player.tickCount < last) {
                last = -100; // player entity / tick counter reset on load
            }
            if (player.tickCount - last < AIR_JUMP_GAP_TICKS) {return;}

            // Which air jump gets spent: Overwhelmed first (free), then a Pulse Pump. Swap the order to change it
            if (tryOverwhelmed(player) || TrinketEvents.tryPumpJump(player)) {
                LAST_AIR_JUMP.put(player.getUUID(), player.tickCount);
                player.getPersistentData().putInt("WKA_NFTicks", 10);
            }
        });
        context.setPacketHandled(true);
    }

    public static void clearPlayer(UUID uuid) {
        LAST_AIR_JUMP.remove(uuid);
    }

    private static boolean tryOverwhelmed(ServerPlayer player) {
        int overwhelmedLvl = RhoBlessingEvents.getBlessingLevel(player, RhoBlessingItem.BlessingType.OVERWHELMED);
        if (overwhelmedLvl <= 0) {return false;}
        var data = player.getPersistentData();
        if (!data.getBoolean("OverwhelmedReady") || data.getInt("OverwhelmedCharge") < 100) {return false;}
        data.putInt("OverwhelmedCharge", 0);
        data.putBoolean("OverwhelmedReady", false);
        Vec3 movement = player.getDeltaMovement();
        player.setDeltaMovement(movement.x, 0.65D, movement.z);
        player.hasImpulse = true;
        player.fallDistance = 0.0F;
        player.connection.send(new ClientboundSetEntityMotionPacket(player));
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), WKArtifacts.DOUBLE_JUMP.get(), SoundSource.PLAYERS, 0.8F, 1.0F);
        return true;
    }
}