package com.zooi.wkartifacts.client.render;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.zooi.wkartifacts.WKArtifacts;
import com.zooi.wkartifacts.artifact.TetherManager;
import com.zooi.wkartifacts.client.ClientSoundHandler;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
@Mod.EventBusSubscriber(modid = WKArtifacts.MOD_ID, value = Dist.CLIENT)
public class TetherRenderer {
    // ======================= TUNING =======================
    private static final float[] GLOW = {0.40f, 0.95f, 0.85f};      // Delta teal
    private static final float[] CORE = {0.85f, 1.00f, 0.97f};
    private static final float[] DANGER_GLOW = {1.00f, 0.18f, 0.12f}; // red when the line is about to snap
    private static final float[] DANGER_CORE = {1.00f, 0.75f, 0.68f};
    private static final float WARN_START = 0.5f;                   // rope starts reddening at this fraction of its length
    private static final float GLOW_WIDTH = 0.045f;
    private static final float CORE_WIDTH = 0.012f;
    private static final float WOBBLE = 0.04f;
    private static final float XRAY_ALPHA = 0.30f;                  // how visible the hook is through walls
    // ======================================================
    private static final Map<Integer, Vec3> HOOKS = new HashMap<>();
    public static void apply(int entityId, boolean active, double x, double y, double z) {
        if (active) {
            HOOKS.put(entityId, new Vec3(x, y, z));
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null && mc.player.getId() == entityId) {
                ClientSoundHandler.playTetherStrainLoop(mc.player); // the strain loop only plays for you
            }
        } else {
            HOOKS.remove(entityId);
        }
    }
    public static boolean hasTether(Entity e) {
        return e != null && HOOKS.containsKey(e.getId());
    }
    /** 0 = fresh rope, 1 = about to snap. Also used by the item model overrides. */
    public static float ropeUsed(Entity e) {
        if (e == null) return 0.0f;
        Vec3 hook = HOOKS.get(e.getId());
        if (hook == null) return 0.0f;
        return Mth.clamp((float) (e.position().distanceTo(hook) / TetherManager.LEASH), 0.0f, 1.0f);
    }
    private static float mix(float[] a, float[] b, float t, int i) {
        return Mth.lerp(t, a[i], b[i]);
    }
    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || HOOKS.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Camera camera = event.getCamera();
        Vec3 cam = camera.getPosition();
        float pt = event.getPartialTick();
        float time = mc.level.getGameTime() + pt;
        PoseStack ps = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        ps.pushPose();
        ps.translate(-cam.x, -cam.y, -cam.z);
        Matrix4f m = ps.last().pose();
        Iterator<Map.Entry<Integer, Vec3>> it = HOOKS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Integer, Vec3> entry = it.next();
            Entity e = mc.level.getEntity(entry.getKey());
            if (!(e instanceof Player p)) {
                it.remove();
                continue;
            }
            Vec3 hook = entry.getValue();
            Vec3 look = p.getViewVector(pt);
            Vec3 right = look.cross(new Vec3(0.0, 1.0, 0.0));
            right = right.lengthSqr() > 1.0E-4 ? right.normalize() : Vec3.ZERO;
            Vec3 start = p.getPosition(pt).add(0.0, p.getEyeHeight() * 0.7, 0.0).add(right.scale(0.25)).add(look.scale(0.3));
            float used = ropeUsed(p);
            float warn = Mth.clamp((used - WARN_START) / (1.0f - WARN_START), 0.0f, 1.0f);
            warn = warn * warn * (3.0f - 2.0f * warn);
            float[] glow = {mix(GLOW, DANGER_GLOW, warn, 0), mix(GLOW, DANGER_GLOW, warn, 1), mix(GLOW, DANGER_GLOW, warn, 2)};
            float[] core = {mix(CORE, DANGER_CORE, warn, 0), mix(CORE, DANGER_CORE, warn, 1), mix(CORE, DANGER_CORE, warn, 2)};
            drawRope(buffers.getBuffer(GhostRenderTypes.TETHER), m, cam, start, hook, time, used, warn, glow, core);
            drawHook(buffers, m, camera, hook, time, glow, core);
        }
        ps.popPose();
        buffers.endBatch(GhostRenderTypes.TETHER);
        buffers.endBatch(GhostRenderTypes.TETHER_XRAY);
    }
    private static void drawRope(VertexConsumer vc, Matrix4f m, Vec3 cam, Vec3 start, Vec3 end, float time,
                                 float used, float warn, float[] glow, float[] core) {
        Vec3 dir = end.subtract(start);
        double len = dir.length();
        if (len < 0.05) return;
        Vec3 axis = dir.scale(1.0 / len);
        Vec3 ref = Math.abs(axis.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 w1 = axis.cross(ref).normalize();
        Vec3 w2 = axis.cross(w1);
        int n = Mth.clamp((int) (len * 2.0), 6, 60);
        float pulse = 0.8f + 0.2f * Mth.sin(time * 0.4f);
        if (used > 0.85f) {
            pulse *= 0.55f + 0.45f * Mth.sin(time * 2.4f); // flickers when close to snapping
        }
        float wobble = WOBBLE * (1.0f + 2.5f * warn);
        float thin = 1.0f - 0.35f * warn;
        Vec3 prev = start;
        for (int i = 1; i <= n; i++) {
            double t = i / (double) n;
            double taper = Math.sin(Math.PI * t) * wobble;
            Vec3 p = start.add(dir.scale(t))
                    .add(w1.scale(Math.sin(time * 0.35 + t * 18.0) * taper))
                    .add(w2.scale(Math.cos(time * 0.29 + t * 14.0) * taper));
            ribbon(vc, m, cam, prev, p, GLOW_WIDTH * thin, glow[0], glow[1], glow[2], 0.35f * pulse);
            ribbon(vc, m, cam, prev, p, CORE_WIDTH * thin, core[0], core[1], core[2], 0.9f * pulse);
            prev = p;
        }
    }
    private static void ribbon(VertexConsumer vc, Matrix4f m, Vec3 cam, Vec3 a, Vec3 b, float w, float r, float g, float bl, float alpha) {
        Vec3 dir = b.subtract(a);
        Vec3 mid = a.add(b).scale(0.5).subtract(cam);
        Vec3 side = dir.cross(mid);
        if (side.lengthSqr() < 1.0E-10) return;
        side = side.normalize().scale(w);
        vc.vertex(m, (float) (a.x - side.x), (float) (a.y - side.y), (float) (a.z - side.z)).color(r, g, bl, alpha).endVertex();
        vc.vertex(m, (float) (a.x + side.x), (float) (a.y + side.y), (float) (a.z + side.z)).color(r, g, bl, alpha).endVertex();
        vc.vertex(m, (float) (b.x + side.x), (float) (b.y + side.y), (float) (b.z + side.z)).color(r, g, bl, alpha).endVertex();
        vc.vertex(m, (float) (b.x - side.x), (float) (b.y - side.y), (float) (b.z - side.z)).color(r, g, bl, alpha).endVertex();
    }
    private static void drawHook(MultiBufferSource.BufferSource buffers, Matrix4f m, Camera camera, Vec3 hook, float time,
                                 float[] glow, float[] core) {
        Vector3f left = camera.getLeftVector();
        Vector3f up = camera.getUpVector();
        float s = 0.14f + 0.03f * Mth.sin(time * 0.5f);
        // Faint copy that shows through walls
        quad(buffers.getBuffer(GhostRenderTypes.TETHER_XRAY), m, hook, left, up, s * 1.5f, glow[0], glow[1], glow[2], XRAY_ALPHA);
        // Normal copy (hidden by walls)
        VertexConsumer vc = buffers.getBuffer(GhostRenderTypes.TETHER);
        quad(vc, m, hook, left, up, s * 1.8f, glow[0], glow[1], glow[2], 0.45f);
        quad(vc, m, hook, left, up, s, core[0], core[1], core[2], 0.95f);
    }
    private static void quad(VertexConsumer vc, Matrix4f m, Vec3 c, Vector3f left, Vector3f up, float s, float r, float g, float b, float a) {
        float lx = left.x() * s, ly = left.y() * s, lz = left.z() * s;
        float ux = up.x() * s, uy = up.y() * s, uz = up.z() * s;
        float cx = (float) c.x, cy = (float) c.y, cz = (float) c.z;
        vc.vertex(m, cx + lx, cy + ly, cz + lz).color(r, g, b, a).endVertex();
        vc.vertex(m, cx + ux, cy + uy, cz + uz).color(r, g, b, a).endVertex();
        vc.vertex(m, cx - lx, cy - ly, cz - lz).color(r, g, b, a).endVertex();
        vc.vertex(m, cx - ux, cy - uy, cz - uz).color(r, g, b, a).endVertex();
    }
}