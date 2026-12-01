package com.zooi.wkartifacts.client.render;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import com.zooi.wkartifacts.WKArtifacts;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Draws translucent fog spheres centred on the camera inside the periphery dimensions.
 *
 * The sphere is generated in code (a cube-sphere, so there are no poles) and textured with a
 * triplanar blend: the texture is projected along X, Y and Z, and each projection is faded in
 * with vertex alpha only where the surface faces that axis. Result: no seam, no pole pinching.
 *
 * Layers are drawn in list order with no depth testing, so list them BACK TO FRONT
 * (a big opaque backdrop first, then translucent layers on top of it).
 */
@Mod.EventBusSubscriber(modid = WKArtifacts.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class PeripheryFogRenderer {

    // ======================= TUNING =======================
    private static final int SPHERE_DETAIL = 20;        // quads per cube-face edge (24 = ~7k triangles x3, tiny)
    private static final float BLEND_SHARPNESS = 1.5F;  // higher = narrower blend zones between projections

    /**
     * @param texture  name under assets/<modid>/textures/environment/ (without .png), should tile
     * @param tile     how many times the texture repeats across the sphere (bigger = smaller features)
     * @param r,g,b,a  tint and opacity (a = 1 with an opaque texture gives a solid backdrop)
     * @param radius   sphere radius in blocks (clamped to the camera far plane)
     * @param yScale   vertical stretch (1 = sphere, >1 = taller, more cylinder-like)
     * @param spinY    degrees per tick around the vertical axis (this is the drift)
     * @param spinX    degrees per tick around the X axis
     * @param additive true = glowy additive blending, false = normal translucency
     */
    private record Layer(ResourceLocation texture, float tile, float r, float g, float b, float a, float radius, float yScale, float spinY, float spinX, boolean additive) {}
    private static Layer layer(float tile, float r, float g, float b, float a, float radius, float yScale, float spinY, float spinX, boolean additive) {
        return new Layer(new ResourceLocation(WKArtifacts.MOD_ID, "textures/block/rift.png"), tile, r, g, b, a, radius, yScale, spinY, spinX, additive);
    }
    private static final Map<ResourceKey<Level>, List<Layer>> LAYERS = new HashMap<>();
    static {
        LAYERS.put(WKArtifacts.DELTA_KEY, List.of(
                // opaque backdrop first (needs a fully opaque texture, or just a dark flat-ish noise)
                // layer("fog_backdrop", 1.0F, 0.00F, 0.30F, 0.27F, 1.00F, 120.0F, 1.0F, 0.004F, 0.0F, false),
                layer(1.5F, 0.37F, 0.84F, 0.76F, 0.22F, 70.0F, 1.0F, 0.080F, 0.0F, false),
                layer(2.5F, 0.25F, 0.70F, 0.65F, 0.14F, 55.0F, 1.0F, -0.016F, 0.004F, false)
        ));
        LAYERS.put(WKArtifacts.RHO_KEY, List.of(
                layer(1.5F, 0.67F, 0.00F, 0.00F, 0.20F, 70.0F, 1.0F, 0.028F, 0.0F, false),
                layer(2.5F, 0.40F, 0.00F, 0.00F, 0.12F, 55.0F, 1.0F, -0.013F, 0.003F, false)
        ));
        LAYERS.put(WKArtifacts.THETA_KEY, List.of(
                layer(1.5F, 0.35F, 0.33F, 0.59F, 0.22F, 70.0F, 1.0F, 0.050F, 0.0F, true),
                layer(2.5F, 0.25F, 0.22F, 0.45F, 0.14F, 55.0F, 1.0F, -0.015F, 0.004F, true)
        ));
    }
    // ======================================================
    /** One mesh per distinct tile value (the tiling is baked into the UVs). */
    private static final Map<Float, VertexBuffer> SPHERES = new HashMap<>();
    @SubscribeEvent
    public static void onRenderStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        List<Layer> layers = LAYERS.get(mc.level.dimension());
        if (layers == null) return;
        float time = mc.level.getGameTime() + event.getPartialTick();
        float maxRadius = mc.gameRenderer.getDepthFar() * 0.9F;
        PoseStack poseStack = event.getPoseStack();
        // Pure background: no depth test/write, terrain simply draws over it afterwards.
        RenderSystem.disableCull();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        for (Layer layer : layers) {
            VertexBuffer mesh = SPHERES.computeIfAbsent(layer.tile(), PeripheryFogRenderer::buildSphere);
            if (layer.additive()) {
                RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
            } else {
                RenderSystem.defaultBlendFunc();
            }
            RenderSystem.setShaderTexture(0, layer.texture());
            RenderSystem.setShaderColor(layer.r(), layer.g(), layer.b(), layer.a());
            float radius = Math.min(layer.radius(), maxRadius);
            poseStack.pushPose();
            poseStack.mulPose(Axis.XP.rotationDegrees((time * layer.spinX()) % 360.0F));
            poseStack.mulPose(Axis.YP.rotationDegrees((time * layer.spinY()) % 360.0F));
            poseStack.scale(radius, radius * layer.yScale(), radius);
            mesh.bind();
            mesh.drawWithShader(poseStack.last().pose(), event.getProjectionMatrix(), RenderSystem.getShader());
            VertexBuffer.unbind();
            poseStack.popPose();
        }
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        RenderSystem.enableCull();
    }
    // ------------------------------------------------------------------ sphere generation
    // {normal xyz, "right" xyz, "up" xyz} for each cube face
    private static final float[][] FACES = {
            { 1, 0, 0,   0, 0, -1,   0, 1, 0},
            {-1, 0, 0,   0, 0,  1,   0, 1, 0},
            { 0, 1, 0,   1, 0,  0,   0, 0, -1},
            { 0, -1, 0,  1, 0,  0,   0, 0, 1},
            { 0, 0, 1,   1, 0,  0,   0, 1, 0},
            { 0, 0, -1, -1, 0,  0,   0, 1, 0}
    };
    private static VertexBuffer buildSphere(float tile) {
        int n = SPHERE_DETAIL;
        BufferBuilder builder = Tesselator.getInstance().getBuilder();
        builder.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_TEX_COLOR);
        for (float[] face : FACES) {
            for (int i = 0; i < n; i++) {
                for (int j = 0; j < n; j++) {
                    float[] p00 = direction(face, i, j, n);
                    float[] p10 = direction(face, i + 1, j, n);
                    float[] p11 = direction(face, i + 1, j + 1, n);
                    float[] p01 = direction(face, i, j + 1, n);
                    triangle(builder, p00, p10, p11, tile);
                    triangle(builder, p00, p11, p01, tile);
                }
            }
        }
        VertexBuffer buffer = new VertexBuffer(VertexBuffer.Usage.STATIC);
        buffer.bind();
        buffer.upload(builder.end());
        VertexBuffer.unbind();
        return buffer;
    }
    /** Unit direction for a grid point on a cube face (tan-warped so quads stay evenly sized). */
    private static float[] direction(float[] f, int i, int j, int n) {
        float quarter = (float) (Math.PI / 4.0D);
        float s = (float) Math.tan((2.0F * i / n - 1.0F) * quarter);
        float t = (float) Math.tan((2.0F * j / n - 1.0F) * quarter);
        float x = f[0] + f[3] * s + f[6] * t;
        float y = f[1] + f[4] * s + f[7] * t;
        float z = f[2] + f[5] * s + f[8] * t;
        float len = Mth.sqrt(x * x + y * y + z * z);
        return new float[]{x / len, y / len, z / len};
    }
    /** Emits the triangle three times, once per projection axis, with alpha = that projection's weight. */
    private static void triangle(BufferBuilder b, float[] a, float[] c, float[] d, float tile) {
        for (int k = 0; k < 3; k++) {
            vertex(b, a, k, tile);
            vertex(b, c, k, tile);
            vertex(b, d, k, tile);
        }
    }
    private static void vertex(BufferBuilder b, float[] dir, int projection, float tile) {
        float wx = (float) Math.pow(Math.abs(dir[0]), BLEND_SHARPNESS);
        float wy = (float) Math.pow(Math.abs(dir[1]), BLEND_SHARPNESS);
        float wz = (float) Math.pow(Math.abs(dir[2]), BLEND_SHARPNESS);
        float sum = wx + wy + wz;
        float weight = (projection == 0 ? wx : projection == 1 ? wy : wz) / sum;
        float u, v;
        switch (projection) {
            case 0 -> { u = dir[2]; v = dir[1]; }
            case 1 -> { u = dir[0]; v = dir[2]; }
            default -> { u = dir[0]; v = dir[1]; }
        }
        // small per-projection offsets so the three copies of the pattern don't line up
        u = u * tile + projection * 0.37F;
        v = v * tile + projection * 0.61F;
        int alpha = (int) (Mth.clamp(weight, 0.0F, 1.0F) * 255.0F);
        b.vertex(dir[0], dir[1], dir[2]).uv(u, v).color(255, 255, 255, alpha).endVertex();
    }
    // ------------------------------------------------------------------ resource reload
    private static void clearMeshes() {
        SPHERES.values().forEach(VertexBuffer::close);
        SPHERES.clear();
    }
    @Mod.EventBusSubscriber(modid = WKArtifacts.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class Reload {
        @SubscribeEvent
        public static void onRegister(RegisterClientReloadListenersEvent event) {
            event.registerReloadListener((ResourceManagerReloadListener) manager -> clearMeshes());
        }
    }
}