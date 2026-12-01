package com.zooi.wkartifacts.client.render;
import com.mojang.blaze3d.vertex.PoseStack;
import com.zooi.wkartifacts.WKArtifacts;
import com.zooi.wkartifacts.artifact.FractureManager;
import com.zooi.wkartifacts.block.PortalPeriphery;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
@Mod.EventBusSubscriber(modid = WKArtifacts.MOD_ID, value = Dist.CLIENT)
public class FractureRiftRenderer {
    private static class ClientRift {
        final Vec3 entrance, exit;
        final long start;
        ClientRift(Vec3 entrance, Vec3 exit, long start) {
            this.entrance = entrance;
            this.exit = exit;
            this.start = start;
        }
    }
    private static final Map<Integer, ClientRift> RIFTS = new HashMap<>();
    public static void apply(int id, double ex, double ey, double ez, double xx, double xy, double xz, long start) {
        RIFTS.put(id, new ClientRift(new Vec3(ex, ey, ez), new Vec3(xx, xy, xz), start));
    }
    private static float smooth(float t) {
        t = Mth.clamp(t, 0.0f, 1.0f);
        return t * t * (3.0f - 2.0f * t);
    }
    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || RIFTS.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Vec3 cam = event.getCamera().getPosition();
        float now = mc.level.getGameTime() + event.getPartialTick();
        PoseStack ps = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        final int T = FractureManager.TEAR_TICKS;
        final int O = FractureManager.OPEN_TICKS;
        final int C = FractureManager.CLOSE_TICKS;
        Iterator<ClientRift> it = RIFTS.values().iterator();
        while (it.hasNext()) {
            ClientRift r = it.next();
            float age = now - r.start;
            if (age > FractureManager.TOTAL_TICKS + 20) {
                it.remove();
                continue;
            }
            if (age < 0.0f) continue;
            float openness;
            float instability;
            if (age < T) {
                // cracking: a thin flickering slit that grows slowly, with little jolts on each minor crack
                openness = 0.07f + 0.30f * smooth(age / T);
                for (int c : FractureManager.CRACK_TICKS) {
                    float d = age - c;
                    if (d >= 0.0f && d < 3.0f) openness += 0.06f * (1.0f - d / 3.0f);
                }
                instability = 1.0f;
            } else if (age < T + 5) {
                // the big break
                openness = Mth.lerp(smooth((age - T) / 5.0f), 0.37f, 1.0f);
                instability = 1.0f;
            } else if (age < T + O) {
                openness = 1.0f;
                instability = Math.max(0.0f, 0.7f - (age - T - 5) / 40.0f);
            } else {
                openness = Mth.clamp(1.0f - (age - T - O) / C, 0.0f, 1.0f);
                instability = 0.5f;
            }
            drawAt(ps, buffers, cam, r.entrance, now, openness, instability);
            drawAt(ps, buffers, cam, r.exit, now, openness, instability);
        }
        buffers.endBatch();
    }
    private static void drawAt(PoseStack ps, MultiBufferSource buffers, Vec3 cam, Vec3 pos, float time, float openness, float instability) {
        ps.pushPose();
        ps.translate(pos.x - cam.x - 0.5, pos.y - cam.y - 0.5, pos.z - cam.z - 0.5); // drawRift draws around the middle of a block
        RiftRenderer.drawRift(ps, buffers, PortalPeriphery.RHO, Direction.NORTH, BlockPos.containing(pos), time, openness, instability, false);
        ps.popPose();
    }
}