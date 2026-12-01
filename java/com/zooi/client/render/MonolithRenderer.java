package com.zooi.wkartifacts.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.zooi.wkartifacts.WKArtifacts;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;

public class MonolithRenderer {

    // ======================= TUNING =======================
    private static final ResourceLocation CORE_TEXTURE = new ResourceLocation(WKArtifacts.MOD_ID, "textures/block/rho_monolith.png");
    private static final ResourceLocation SMOKE_TEXTURE = new ResourceLocation(WKArtifacts.MOD_ID, "textures/block/rift.png");

    private static final float WIDTH = 0.75f;               // blocks
    public static final float HEIGHT = 2.2f;               // blocks
    private static final float SHELL_GROW = 0.06f;          // how much bigger the smoky shell is on every side
    private static final float SMOKE_HEIGHT_FRACTION = 0.2f; // smoke column height, as a fraction of the monolith's
    public static final float FLOOR_OFFSET = 0.0f;         // raise (+) or lower (-) the whole thing
    private static final float JITTER = 0.02f;              // vertex jitter, in blocks
    private static final float GLOW_PULSE = 0.15f;          // how much the runes pulse (0 = steady)
    private static final float SHELL_ALPHA = 0.15f;
    private static final float SMOKE_ALPHA = 0.3f;
    private static final float SMOKE_BILLOW = -0.35f;        // how much wider the smoke gets at its top
    private static final float SHELL_SCROLL_U = 0.003f;     // texture scrolling speeds
    private static final float SHELL_SCROLL_V = 0.012f;
    private static final float SMOKE_SCROLL_V = 0.022f;
    // ======================================================

    private static final class V {
        final float x, y, z, u, v, nx, ny, nz, h; // h = 0 at the bottom of the mesh, 1 at the top

        V(float x, float y, float z, float u, float v, float nx, float ny, float nz, float h) {
            this.x = x; this.y = y; this.z = z;
            this.u = u; this.v = v;
            this.nx = nx; this.ny = ny; this.nz = nz;
            this.h = h;
        }
    }

    private static final float SMOKE_HEIGHT = HEIGHT * SMOKE_HEIGHT_FRACTION;
    private static final float SHELL_SIZE = WIDTH + 2.0f * SHELL_GROW;

    // The meshes are built once. Every face shows the full texture (the top uses a matching slice of it).
    private static final List<V> CORE_MESH = buildBox(WIDTH, HEIGHT, WIDTH, 3, 10, true);
    private static final List<V> SHELL_MESH = buildBox(SHELL_SIZE, HEIGHT + 2.0f * SHELL_GROW, SHELL_SIZE, 3, 10, true);
    private static final List<V> SMOKE_MESH = buildBox(SHELL_SIZE, SMOKE_HEIGHT, SHELL_SIZE, 3, 5, false);

    /** Draws the monolith at the current pose origin (the corner of the portal block). */
    public static void draw(PoseStack poseStack, MultiBufferSource bufferSource, BlockPos seedPos, float time) {
        float t = time + ((seedPos.getX() * 31 + seedPos.getY() * 7 + seedPos.getZ() * 17) & 255) * 0.5f;
        int light = LightTexture.FULL_BRIGHT;

        poseStack.pushPose();
        poseStack.translate(0.5D, FLOOR_OFFSET + HEIGHT / 2.0f, 0.5D);
        PoseStack.Pose pose = poseStack.last();
        float pulse = 1.0f - GLOW_PULSE + GLOW_PULSE * (0.5f + 0.5f * Mth.sin(t * 0.12f));
        int c = (int) (255.0f * pulse);
        VertexConsumer core = bufferSource.getBuffer(RenderType.entityTranslucent(CORE_TEXTURE));
        emit(core, pose, CORE_MESH, 0.0f, t, c, c, c, 1.0f, 0.0f, 0.0f, light, false, 0.0f);
        VertexConsumer smoke = bufferSource.getBuffer(RenderType.entityTranslucent(SMOKE_TEXTURE));
        emit(smoke, pose, SHELL_MESH, 0.0f, t, 255, 255, 255, SHELL_ALPHA,t * SHELL_SCROLL_U, t * SHELL_SCROLL_V, light, false, 0.0f);
        float smokeY = HEIGHT / 2.0f + SHELL_GROW + SMOKE_HEIGHT / 2.0f;
        emit(smoke, pose, SMOKE_MESH, smokeY, t, 255, 255, 255, SMOKE_ALPHA,t * SHELL_SCROLL_U * 1.5f, t * SMOKE_SCROLL_V, light, true, SMOKE_BILLOW);
        poseStack.popPose();
    }
    private static void emit(VertexConsumer c, PoseStack.Pose pose, List<V> mesh, float yOffset, float t, int r, int g, int b, float alpha, float scrollU, float scrollV, int light, boolean fadeUp, float billow) {
        for (V v : mesh) {
            float widen = 1.0f + billow * v.h;
            float x = v.x * widen;
            float y = v.y + yOffset;
            float z = v.z * widen;
            x += Mth.sin(t * 0.05f + y * 3.0f) * JITTER;
            y += Mth.cos(t * 0.05f + x * 3.0f) * JITTER;
            z += Mth.sin(t * 0.08f + z * 3.0f) * JITTER;
            float a = alpha;
            if (fadeUp) {
                a *= (float) Math.pow(1.0f - v.h, 1.6f);
            }
            c.vertex(pose.pose(), x, y, z)
                    .color(r, g, b, (int) (Mth.clamp(a, 0.0f, 1.0f) * 255.0f))
                    .uv(v.u + scrollU, v.v + scrollV)
                    .overlayCoords(OverlayTexture.NO_OVERLAY)
                    .uv2(light)
                    .normal(pose.normal(), v.nx, v.ny, v.nz)
                    .endVertex();
        }
    }
    // A box centered on the origin. segU = cuts across, segV = cuts up (more cuts = smoother ripple)
    private static List<V> buildBox(float sx, float sy, float sz, int segU, int segV, boolean topCap) {
        List<V> out = new ArrayList<>();
        // {originX, originZ, uAxisX, uAxisZ, normalX, normalZ} for south, north, east, west
        float[][] sides = {
                {-0.5f, 0.5f, 1.0f, 0.0f, 0.0f, 1.0f},
                {0.5f, -0.5f, -1.0f, 0.0f, 0.0f, -1.0f},
                {0.5f, 0.5f, 0.0f, -1.0f, 1.0f, 0.0f},
                {-0.5f, -0.5f, 0.0f, 1.0f, -1.0f, 0.0f}
        };
        for (float[] s : sides) {
            for (int i = 0; i < segU; i++) {
                for (int j = 0; j < segV; j++) {
                    float fu0 = i / (float) segU, fu1 = (i + 1) / (float) segU;
                    float fv0 = j / (float) segV, fv1 = (j + 1) / (float) segV;
                    out.add(sideVertex(s, sx, sy, sz, fu0, fv0));
                    out.add(sideVertex(s, sx, sy, sz, fu1, fv0));
                    out.add(sideVertex(s, sx, sy, sz, fu1, fv1));
                    out.add(sideVertex(s, sx, sy, sz, fu0, fv1));
                }
            }
        }
        if (topCap) {
            float capV = Math.min(1.0f, sz / sy);
            for (int i = 0; i < segU; i++) {
                for (int j = 0; j < segU; j++) {
                    float fu0 = i / (float) segU, fu1 = (i + 1) / (float) segU;
                    float fw0 = j / (float) segU, fw1 = (j + 1) / (float) segU;
                    out.add(topVertex(sx, sy, sz, fu0, fw0, capV));
                    out.add(topVertex(sx, sy, sz, fu1, fw0, capV));
                    out.add(topVertex(sx, sy, sz, fu1, fw1, capV));
                    out.add(topVertex(sx, sy, sz, fu0, fw1, capV));
                }
            }
        }
        return out;
    }
    private static V sideVertex(float[] s, float sx, float sy, float sz, float fu, float fv) {
        float x = (s[0] + s[2] * fu) * sx;
        float z = (s[1] + s[3] * fu) * sz;
        float y = (fv - 0.5f) * sy;
        return new V(x, y, z, fu, 1.0f - fv, s[4], 0.0f, s[5], fv);
    }
    private static V topVertex(float sx, float sy, float sz, float fu, float fw, float capV) {
        return new V((-0.5f + fu) * sx, 0.5f * sy, (0.5f - fw) * sz, fu, fw * capV, 0.0f, 1.0f, 0.0f, 1.0f);
    }
}