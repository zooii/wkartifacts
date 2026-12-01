package com.zooi.wkartifacts.client.render;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.zooi.wkartifacts.event.TrinketEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
@Mod.EventBusSubscriber(modid = "wkartifacts", value = Dist.CLIENT)
public class SonarRenderer {
    private static final long PERSIST_DURATION_MS = 3000L;
    private static final long FADE_START_MS = 1500L;
    public static class SonarTarget {
        public final int color;
        public long lastSeenTime;
        public SonarTarget(int color, long lastSeenTime) {
            this.color = color;
            this.lastSeenTime = lastSeenTime;
        }
    }
    private static final Map<BlockPos, SonarTarget> ACTIVE_PULSES = new ConcurrentHashMap<>();
    public static void updatePulses(Map<BlockPos, Integer> newOres) {
        long now = System.currentTimeMillis();
        for (Map.Entry<BlockPos, Integer> entry : newOres.entrySet()) {
            ACTIVE_PULSES.put(entry.getKey().immutable(), new SonarTarget(entry.getValue(), now));
        }
    }
    public static void clearAll() {
        ACTIVE_PULSES.clear();
    }
    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END && !ACTIVE_PULSES.isEmpty()) {
            long now = System.currentTimeMillis();
            ACTIVE_PULSES.entrySet().removeIf(e -> (now - e.getValue().lastSeenTime) > PERSIST_DURATION_MS);
        }
    }
    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        if (ACTIVE_PULSES.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        if (!TrinketEvents.hasActiveHeadlamp(mc.player)) {
            ACTIVE_PULSES.clear();
            return;
        }
        Vec3 cam = event.getCamera().getPosition();
        PoseStack poseStack = event.getPoseStack();
        long now = System.currentTimeMillis();
        MultiBufferSource.BufferSource bufferSource = mc.renderBuffers().bufferSource();
        VertexConsumer consumer = bufferSource.getBuffer(SonarRenderTypes.SONAR_LINES);
        poseStack.pushPose();
        poseStack.translate(-cam.x, -cam.y, -cam.z);
        for (Map.Entry<BlockPos, SonarTarget> entry : ACTIVE_PULSES.entrySet()) {
            BlockPos pos = entry.getKey();
            SonarTarget target = entry.getValue();
            long age = now - target.lastSeenTime;
            if (age > PERSIST_DURATION_MS) continue;
            float alpha = 1.0f;
            if (age > FADE_START_MS) {
                alpha = 1.0f - ((float) (age - FADE_START_MS) / (PERSIST_DURATION_MS - FADE_START_MS));
            }
            alpha = Math.max(0.0f, alpha);
            float red   = ((target.color >> 16) & 0xFF) / 255.0f;
            float green = ((target.color >> 8) & 0xFF) / 255.0f;
            float blue  = (target.color & 0xFF) / 255.0f;
            LevelRenderer.renderLineBox(
                    poseStack, consumer,
                    pos.getX(), pos.getY(), pos.getZ(),
                    pos.getX() + 1, pos.getY() + 1, pos.getZ() + 1,
                    red, green, blue, alpha
            );
        }
        poseStack.popPose();
        bufferSource.endBatch(SonarRenderTypes.SONAR_LINES);
    }
}