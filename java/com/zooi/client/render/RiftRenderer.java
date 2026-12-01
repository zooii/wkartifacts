package com.zooi.wkartifacts.client.render;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.zooi.wkartifacts.WKArtifacts;
import com.zooi.wkartifacts.block.PCRPortalBlock;
import com.zooi.wkartifacts.block.PortalPeriphery;
import com.zooi.wkartifacts.block.entity.PCRPortalBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.joml.Vector2f;
import org.joml.Vector3f;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;

public class RiftRenderer implements BlockEntityRenderer<PCRPortalBlockEntity> {
    // ======================= TUNING =======================
    private static final ResourceLocation RIFT_MODEL = new ResourceLocation(WKArtifacts.MOD_ID, "models/rift.obj");
    private static final ResourceLocation TEXTURE_LOC = new ResourceLocation(WKArtifacts.MOD_ID, "textures/block/rift.png");
    private static final boolean FULL_BRIGHT = true;
    private static final boolean FACE_CAMERA = true;
    private static final float SCALE_X = 0.215f;
    private static final float SCALE_Y = 0.095f;
    private static final float SCALE_Z = 0.105f;
    private static final float MAX_ROLL = 50.0f;      // each portal gets a fixed random tilt up to this many degrees
    private static final float WOBBLE_DEGREES = 12.0f; // slow sway added on top of the tilt
    private static final float WOBBLE_SPEED = 0.05f;
    private static final float VERTEX_WOBBLE = 0.025f; // how much the surface ripples
    private static final float FADE_INNER = 0.35f;     // closer to the center than this = fully solid
    private static final float SCROLL_U = 0.015f;
    private static final float SCROLL_V = 0.01f;
    private static final float BOB = 0.03f;
    private static final float TEAR_MIN_HEIGHT = 0.03f;
    private static final float TEAR_MIN_WIDTH = 0.05f;
    // ======================================================
    private static final Map<ResourceLocation, List<BakedVertex>> CACHED_MODELS = new HashMap<>();
    public RiftRenderer(BlockEntityRendererProvider.Context context) {}
    private static class BakedVertex {
        final Vector3f pos;
        final Vector2f uv;
        final Vector3f normal;
        float edge = 0.0f; // 0 = at the center of the model, 1 = the farthest point
        BakedVertex(Vector3f pos, Vector2f uv, Vector3f normal) {
            this.pos = pos;
            this.uv = uv;
            this.normal = normal;
        }
    }
    private static int[] colorFor(PortalPeriphery periphery) {
        return switch (periphery) {
            case RHO -> new int[]{170, 0, 0};     // AA0000
            case THETA -> new int[]{90, 84, 150}; // 5A5496
            default -> new int[]{94, 214, 194};   // delta
        };
    }
    private static List<BakedVertex> modelFor() {
        return CACHED_MODELS.computeIfAbsent(RiftRenderer.RIFT_MODEL, RiftRenderer::loadModel);
    }
    private static float smooth(float t) {
        return t * t * (3.0f - 2.0f * t);
    }
    private static float rollFor(BlockPos pos) {
        long h = pos.asLong() * 0x9E3779B97F4A7C15L;
        float r = ((h >>> 40) & 0xFFFFL) / 65535.0f;
        return (r * 2.0f - 1.0f) * MAX_ROLL;
    }
    // ------------------------------------------------------------------ the drawing
    /**
     * Draws a rift at the CURRENT origin of the pose stack (the corner of the block it belongs to).
     * openness    0 = not there yet, 1 = fully open (a thin slit grows tall first, then widens)
     * instability 0 = calm, 1 = violently rippling (used while the PCR is charging)
     */
    public static void drawRift(PoseStack poseStack, MultiBufferSource bufferSource, PortalPeriphery periphery, Direction facing, BlockPos seedPos, float time, float openness, float instability,boolean inRhoDimension) {
        if (openness <= 0.001f) return;
        if (inRhoDimension) {
            MonolithRenderer.draw(poseStack, bufferSource, seedPos, time);
            return;
        }
        List<BakedVertex> model = modelFor();
        if (model.isEmpty()) return;
        // --- tear shape ---
        float tall = smooth(Mth.clamp(openness / 0.55f, 0.0f, 1.0f));
        float wide = smooth(Mth.clamp((openness - 0.30f) / 0.70f, 0.0f, 1.0f));
        float scaleX = SCALE_X * Mth.lerp(wide, TEAR_MIN_WIDTH, 1.0f);
        float scaleY = SCALE_Y * Mth.lerp(tall, TEAR_MIN_HEIGHT, 1.0f);
        float scaleZ = SCALE_Z * Mth.lerp(wide, TEAR_MIN_WIDTH, 1.0f);
        float torn = 1.0f - openness;
        float fadeIn = Mth.clamp(openness / 0.25f, 0.0f, 1.0f);
        float flicker = 1.0f - 0.4f * torn * (0.5f + 0.5f * Mth.sin(time * 2.9f + Mth.sin(time * 5.3f) * 2.0f));
        float wobbleAmount = VERTEX_WOBBLE * (1.0f + 3.0f * instability);
        float shiver = instability * torn * 0.015f;
        poseStack.pushPose();
        poseStack.translate(0.5D, 0.5D, 0.5D);
        if (FACE_CAMERA && !inRhoDimension) {
            Vec3 cam = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
            double dx = cam.x - (seedPos.getX() + 0.5D);
            double dy = cam.y - (seedPos.getY() + 0.5D);
            double dz = cam.z - (seedPos.getZ() + 0.5D);
            double horizontal = Math.sqrt(dx * dx + dz * dz);
            poseStack.mulPose(Axis.YP.rotation((float) Math.atan2(dx, dz)));
            poseStack.mulPose(Axis.XP.rotation((float) -Math.atan2(dy, horizontal)));
        } else {
            switch (facing) {
                case NORTH -> poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
                case SOUTH -> poseStack.mulPose(Axis.YP.rotationDegrees(0.0F));
                case WEST -> poseStack.mulPose(Axis.YP.rotationDegrees(270.0F));
                case EAST -> poseStack.mulPose(Axis.YP.rotationDegrees(90.0F));
                case UP -> poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
                case DOWN -> poseStack.mulPose(Axis.XP.rotationDegrees(270.0F));
            }
        }
        float bob = Mth.sin(time * 0.1F) * BOB;
        poseStack.translate(Mth.sin(time * 7.1f) * shiver, bob, Mth.cos(time * 6.3f) * shiver);
        float baseRoll = rollFor(seedPos);
        float phase = (baseRoll / MAX_ROLL) * 3.0f;
        float wobble = Mth.sin(time * WOBBLE_SPEED + phase) * WOBBLE_DEGREES;
        poseStack.mulPose(Axis.ZP.rotationDegrees(baseRoll + wobble));
        poseStack.scale(scaleX, scaleY, scaleZ);
        float scrollU = time * -SCROLL_U;
        float scrollV = time * -SCROLL_V;
        int light = FULL_BRIGHT ? LightTexture.FULL_BRIGHT : 0xF000F0;
        int[] rgb = colorFor(periphery);
        VertexConsumer consumer = bufferSource.getBuffer(RenderType.entityTranslucent(TEXTURE_LOC));
        PoseStack.Pose pose = poseStack.last();
        for (BakedVertex vertex : model) {
            float wiggleX = Mth.sin(time * 0.15f + vertex.pos.y * 3.0f) * wobbleAmount;
            float wiggleY = Mth.cos(time * 0.12f + vertex.pos.x * 3.0f) * wobbleAmount;
            float wiggleZ = Mth.sin(time * 0.18f + vertex.pos.z * 3.0f) * wobbleAmount;
            float t = Mth.clamp((vertex.edge - FADE_INNER) / (1.0f - FADE_INNER), 0.0f, 1.0f);
            float edgeAlpha = 1.0f - smooth(t);
            int alpha = (int) (Mth.clamp(edgeAlpha * fadeIn * flicker, 0.0f, 1.0f) * 255.0f);
            consumer.vertex(pose.pose(), vertex.pos.x + wiggleX, vertex.pos.y + wiggleY, vertex.pos.z + wiggleZ)
                    .color(rgb[0], rgb[1], rgb[2], alpha)
                    .uv(vertex.uv.x + scrollU, vertex.uv.y + scrollV)
                    .overlayCoords(OverlayTexture.NO_OVERLAY)
                    .uv2(light)
                    .normal(pose.normal(), vertex.normal.x, vertex.normal.y, vertex.normal.z)
                    .endVertex();
        }
        poseStack.popPose();
    }
    // ------------------------------------------------------------------ the portal block's renderer
    @Override
    public void render(@NotNull PCRPortalBlockEntity blockEntity, float partialTick, @NotNull PoseStack poseStack, @NotNull MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        PortalPeriphery periphery = PortalPeriphery.DELTA;
        if (blockEntity.getBlockState().hasProperty(PCRPortalBlock.PERIPHERY)) {
            periphery = blockEntity.getBlockState().getValue(PCRPortalBlock.PERIPHERY);
        }
        Direction facing = Direction.NORTH;
        if (blockEntity.getBlockState().hasProperty(PCRPortalBlock.FACING)) {
            facing = blockEntity.getBlockState().getValue(PCRPortalBlock.FACING);
        }
        long gameTime = blockEntity.getLevel() != null ? blockEntity.getLevel().getGameTime() : 0L;
        boolean inRho = blockEntity.getLevel() != null && blockEntity.getLevel().dimension().equals(WKArtifacts.RHO_KEY);
        drawRift(poseStack, bufferSource, periphery, facing, blockEntity.getBlockPos(), gameTime + partialTick, 1.0f, 0.0f, inRho);
    }
    // ------------------------------------------------------------------ OBJ loading (unchanged)
    private static List<BakedVertex> loadModel(ResourceLocation location) {
        List<Vector3f> positions = new ArrayList<>();
        List<Vector2f> uvs = new ArrayList<>();
        List<Vector3f> normals = new ArrayList<>();
        List<BakedVertex> vertices = new ArrayList<>();
        try {
            Optional<Resource> resourceOptional = Minecraft.getInstance().getResourceManager().getResource(location);
            if (resourceOptional.isEmpty()) {
                System.err.println("[WKArtifacts] Missing OBJ model: " + location);
                return vertices;
            }
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(resourceOptional.get().open(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    line = line.trim();
                    if (line.isEmpty() || line.startsWith("#")) {
                        continue;
                    }
                    String[] parts = line.split("\\s+");
                    switch (parts[0]) {
                        case "v" -> {
                            if (parts.length >= 4) {
                                positions.add(new Vector3f(
                                        Float.parseFloat(parts[1]),
                                        Float.parseFloat(parts[2]),
                                        Float.parseFloat(parts[3])
                                ));
                            }
                        }
                        case "vt" -> {
                            if (parts.length >= 3) {
                                uvs.add(new Vector2f(
                                        Float.parseFloat(parts[1]),
                                        Float.parseFloat(parts[2])
                                ));
                            }
                        }
                        case "vn" -> {
                            if (parts.length >= 4) {
                                normals.add(new Vector3f(
                                        Float.parseFloat(parts[1]),
                                        Float.parseFloat(parts[2]),
                                        Float.parseFloat(parts[3])
                                ));
                            }
                        }
                        case "f" -> {
                            if (parts.length < 4) {
                                continue;
                            }
                            int faceSize = parts.length - 1;
                            int[][] faceIndices = new int[faceSize][3];
                            for (int i = 0; i < faceSize; i++) {
                                String[] subValues = parts[i + 1].split("/", -1);
                                int pIdx = Integer.parseInt(subValues[0]);
                                faceIndices[i][0] = pIdx > 0 ? pIdx - 1 : positions.size() + pIdx;
                                if (subValues.length > 1 && !subValues[1].isEmpty()) {
                                    int vtIdx = Integer.parseInt(subValues[1]);
                                    faceIndices[i][1] = vtIdx > 0 ? vtIdx - 1 : uvs.size() + vtIdx;
                                } else {
                                    faceIndices[i][1] = -1;
                                }
                                if (subValues.length > 2 && !subValues[2].isEmpty()) {
                                    int vnIdx = Integer.parseInt(subValues[2]);
                                    faceIndices[i][2] = vnIdx > 0 ? vnIdx - 1 : normals.size() + vnIdx;
                                } else {
                                    faceIndices[i][2] = -1;
                                }
                            }
                            if (faceSize == 4) {
                                for (int i = 0; i < 4; i++) {
                                    buildVertexEntry(positions, uvs, normals, vertices, faceIndices[i], faceIndices);
                                }
                            } else {
                                for (int i = 1; i < faceSize - 1; i++) {
                                    buildVertexEntry(positions, uvs, normals, vertices, faceIndices[0], faceIndices);
                                    buildVertexEntry(positions, uvs, normals, vertices, faceIndices[i], faceIndices);
                                    buildVertexEntry(positions, uvs, normals, vertices, faceIndices[i + 1], faceIndices);
                                    buildVertexEntry(positions, uvs, normals, vertices, faceIndices[i + 1], faceIndices);
                                }
                            }
                        }
                        default -> {}
                    }
                }
            }
        } catch (Exception exception) {
            System.err.println("[WKArtifacts] Failed to parse OBJ model: " + location);
            exception.printStackTrace();
        }
        while (vertices.size() % 4 != 0) {
            vertices.remove(vertices.size() - 1);
        }
        computeEdgeFactors(vertices);
        return vertices;
    }
    private static void computeEdgeFactors(List<BakedVertex> vertices) {
        if (vertices.isEmpty()) return;
        Vector3f min = new Vector3f(Float.MAX_VALUE);
        Vector3f max = new Vector3f(-Float.MAX_VALUE);
        for (BakedVertex v : vertices) {
            min.min(v.pos);
            max.max(v.pos);
        }
        Vector3f center = new Vector3f(min).add(max).mul(0.5f);
        float maxDist = 0.0f;
        for (BakedVertex v : vertices) {
            maxDist = Math.max(maxDist, v.pos.distance(center));
        }
        if (maxDist < 1.0E-6f) return;
        for (BakedVertex v : vertices) {
            v.edge = v.pos.distance(center) / maxDist;
        }
    }
    private static void buildVertexEntry(List<Vector3f> positions, List<Vector2f> uvs, List<Vector3f> normals, List<BakedVertex> output, int[] indices, int[][] wholeFace) {
        int pIdx = indices[0];
        int vtIdx = indices[1];
        int vnIdx = indices[2];
        if (pIdx < 0 || pIdx >= positions.size()) return;
        Vector3f pos = new Vector3f(positions.get(pIdx));
        Vector2f uv = new Vector2f();
        if (vtIdx >= 0 && vtIdx < uvs.size()) {
            uv.set(uvs.get(vtIdx));
            uv.y = 1.0f - uv.y;
        }
        Vector3f normal;
        if (vnIdx >= 0 && vnIdx < normals.size()) {
            normal = new Vector3f(normals.get(vnIdx));
        } else {
            normal = computeFaceNormal(positions, wholeFace);
        }
        output.add(new BakedVertex(pos, uv, normal));
    }
    private static Vector3f computeFaceNormal(List<Vector3f> positions, int[][] face) {
        try {
            Vector3f a = positions.get(face[0][0]);
            Vector3f b = positions.get(face[1][0]);
            Vector3f c = positions.get(face[2][0]);
            Vector3f ab = new Vector3f(b).sub(a);
            Vector3f ac = new Vector3f(c).sub(a);
            Vector3f n = ab.cross(ac);
            if (n.lengthSquared() > 1.0E-8f) {
                return n.normalize();
            }
        } catch (Exception ignored) {
        }
        return new Vector3f(0.0f, 1.0f, 0.0f);
    }
}