package com.zooi.wkartifacts.event;
import com.zooi.wkartifacts.WKArtifacts;
import com.zooi.wkartifacts.entity.SpearEntity;
import com.zooi.wkartifacts.network.NetworkHandler;
import com.zooi.wkartifacts.network.RecallPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.List;
import java.util.UUID;
@Mod.EventBusSubscriber(modid = WKArtifacts.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class SpearRecallHandler {
    @SubscribeEvent
    public static void onRightClickEmpty(PlayerInteractEvent.RightClickEmpty event) {
        if (event.getLevel().isClientSide()) {
            NetworkHandler.INSTANCE.sendToServer(new RecallPacket());
        }
    }
    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().isClientSide()) {
            NetworkHandler.INSTANCE.sendToServer(new RecallPacket());
        }
    }
    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        Player player = event.getEntity();
        if (player.level().isClientSide()) {
            return;
        }
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        UUID playerUUID = player.getUUID();
        for (Entity entity : serverLevel.getAllEntities()) {
            if (!(entity instanceof SpearEntity spear)) {
                continue;
            }
            if (spear.getOwner() == null || !spear.getOwner().getUUID().equals(playerUUID)) {
                continue;
            }
            Vec3 look = player.getLookAngle();
            double targetX = player.getX() + look.x * 60.0D;
            double targetY = player.getY();
            double targetZ = player.getZ() + look.z * 60.0D;
            spear.teleportTo(targetX, targetY, targetZ);
            spear.startReturning();
        }
    }
    public static void handleRecall(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND && !player.getMainHandItem().isEmpty()) {return;}
        Vec3 eyePos = player.getEyePosition();
        Vec3 lookVec = player.getViewVector(1.0F);
        double reachDistance = 256.0D;
        Vec3 reachVec = eyePos.add(lookVec.scale(reachDistance));
        AABB searchArea = new AABB(eyePos, reachVec).inflate(1.5D);

        List<SpearEntity> activeSpears = player.level().getEntitiesOfClass(
                SpearEntity.class,
                searchArea,
                spear -> spear.getOwner() == player && !spear.isReturning() && spear.isEmbedded()
        );
        SpearEntity closestSpear = null;
        double closestDist = reachDistance;
        for (SpearEntity spear : activeSpears) {
            AABB hitBox = spear.getBoundingBox().inflate(6.0D);
            var clip = hitBox.clip(eyePos,reachVec);
            if (clip.isPresent()){
                double dist = eyePos.distanceTo(clip.get());
                if (dist < closestDist){
                    closestDist = dist;
                    closestSpear = spear;
                }
            }
        }
        if (closestSpear != null){
            closestSpear.startReturning();
        }
    }
}