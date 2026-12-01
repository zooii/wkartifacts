package com.zooi.wkartifacts.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.zooi.wkartifacts.WKArtifacts;
import com.zooi.wkartifacts.aura.AuraClient;
import com.zooi.wkartifacts.aura.AuraManager;
import com.zooi.wkartifacts.item.ScissorsItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

@Mod.EventBusSubscriber(modid = WKArtifacts.MOD_ID, value = Dist.CLIENT)
public class FloatingScissorsRenderer {

    // ======================= TUNING =======================
    private static final double FOLLOW_RATE = 0.35;    // higher = snappier. Lower = lazier trailing
    private static final float SCALE = 0.7f;
    private static final float FACE_OFFSET_DEGREES = 0.0f; // add 90 / 180 if the scissors face the wrong way
    private static final float TILT_DEGREES = 14.0f;
    private static final float BOB = 0.05f;
    // ======================================================

    private static final Map<Integer, Vec3> POS = new HashMap<>();
    private static ItemStack display;

    // Your own client already knows your inventory, so it doesn't wait for the sync
    private static boolean localHasFloating(Player p) {
        ItemStack main = p.getMainHandItem();
        for (ItemStack s : p.getInventory().items) {
            if (s.getItem() instanceof ScissorsItem && ScissorsItem.isAwake(s) && s != main) return true;
        }
        return false;
    }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;

        if (display == null) display = WKArtifacts.SCISSORS.get().getDefaultInstance();

        float pt = event.getPartialTick();
        Vec3 cam = event.getCamera().getPosition();
        PoseStack ps = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        float time = mc.level.getGameTime() + pt;
        double follow = 1.0 - Math.exp(-mc.getDeltaFrameTime() * FOLLOW_RATE);

        Set<Integer> live = new HashSet<>();
        for (Player p : mc.level.players()) {
            boolean show = p == mc.player ? localHasFloating(p) : AuraClient.has(p.getId(), AuraManager.BIT_SCISSORS);
            if (!show || p.isInvisible() || p.isSpectator()) continue;
            live.add(p.getId());

            // glides toward where it should be: the little lag
            Vec3 target = ScissorsItem.floatTarget(p, pt);
            Vec3 pos = POS.get(p.getId());
            pos = pos == null || pos.distanceToSqr(target) > 36.0 ? target : pos.lerp(target, follow);
            POS.put(p.getId(), pos);

            float yaw = p.getViewYRot(pt);
            ps.pushPose();
            ps.translate(pos.x - cam.x, pos.y - cam.y + Mth.sin(time * 0.1f + p.getId()) * BOB, pos.z - cam.z);
            ps.mulPose(Axis.YP.rotationDegrees(180.0f - yaw + FACE_OFFSET_DEGREES));
            ps.mulPose(Axis.ZP.rotationDegrees(TILT_DEGREES * Mth.sin(time * 0.07f)));
            ps.scale(SCALE, SCALE, SCALE);

            int light = LevelRenderer.getLightColor(mc.level, BlockPos.containing(pos));
            mc.getItemRenderer().renderStatic(display, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY,
                    ps, buffers, mc.level, p.getId());
            ps.popPose();
        }
        POS.keySet().retainAll(live);
        buffers.endBatch();
    }
}