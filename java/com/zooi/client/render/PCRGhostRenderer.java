package com.zooi.wkartifacts.client.render;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.zooi.wkartifacts.block.PCRBlock;
import com.zooi.wkartifacts.block.PortalPeriphery;
import com.zooi.wkartifacts.block.entity.PCRBlockEntity;
import com.zooi.wkartifacts.worldgen.structure.PCRAssembly;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.model.data.ModelData;
import org.jetbrains.annotations.NotNull;
import org.joml.Matrix4f;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
public class PCRGhostRenderer implements BlockEntityRenderer<PCRBlockEntity> {
    private static final int RESCAN_INTERVAL_TICKS = 10; // how often to re-check which blocks are missing
    private static final int MAX_GHOSTS = 600;           // draw at most this many (nearest to you first)
    private static final float WRONG_SCALE = 1.015f;     // wrong-block ghosts are a touch bigger so they show over the real block
    private static final float TEAR_START = 0.15f;
    private static final float[] WHITE = {1.0f, 1.0f, 1.0f};
    private static final float[] RED = {1.0f, 0.25f, 0.25f};
    private final TintedSource tintedSource = new TintedSource();
    public PCRGhostRenderer(BlockEntityRendererProvider.Context context) {}
    private static boolean isTextured(PCRAssembly.Problem p) {
        BlockState state = p.requirement.state;
        return state != null && state.getRenderShape() == RenderShape.MODEL;
    }
    @Override
    public void render(@NotNull PCRBlockEntity be, float partialTick, @NotNull PoseStack poseStack, @NotNull MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        Level level = be.getLevel();
        if (level == null || !be.getBlockState().hasProperty(PCRBlock.FACING)) return;
        PCRAssembly assembly = PCRAssembly.get();
        if (!assembly.isLoaded()) return;
        long now = level.getGameTime();
        if (now - be.getGhostLastScan() >= RESCAN_INTERVAL_TICKS || now < be.getGhostLastScan()) {
            be.setGhosts(scan(level, be, assembly), now);
        }
        float charge = be.getChargeProgress(partialTick);
        if (charge >= 0.0f) {
            Direction chargeFacing = be.getBlockState().getValue(PCRBlock.FACING);
            BlockPos rel = assembly.portalPos(be.getBlockPos(), chargeFacing).subtract(be.getBlockPos());
            float openness = Mth.clamp((charge - TEAR_START) / (1.0f - TEAR_START), 0.0f, 1.0f);
            poseStack.pushPose();
            poseStack.translate(rel.getX(), rel.getY(), rel.getZ());
            RiftRenderer.drawRift(poseStack, bufferSource, PortalPeriphery.fromName(be.getTargetPeriphery()), chargeFacing, be.getBlockPos().offset(rel), now + partialTick, openness, 1.0f, false);
            poseStack.popPose();
        }
        List<PCRAssembly.Problem> problems = be.getGhostProblems();
        if (problems.isEmpty()) return;
        float pulse = 0.5f + 0.5f * Mth.sin((now + partialTick) * 0.15f);
        float missingAlpha = 0.40f + 0.12f * pulse;
        float wrongAlpha = 0.55f + 0.15f * pulse;
        float outlineAlpha = 0.6f + 0.3f * pulse;
        BlockRenderDispatcher dispatcher = Minecraft.getInstance().getBlockRenderer();
        // ---- Pass 1: blocks ----
        for (PCRAssembly.Problem p : problems) {
            if (!isTextured(p)) continue;
            float scale = p.wrongBlock ? WRONG_SCALE : 1.0f;
            float[] color = p.wrongBlock ? RED : WHITE;
            tintedSource.set(bufferSource, color[0], color[1], color[2], p.wrongBlock ? wrongAlpha : missingAlpha);
            poseStack.pushPose();
            poseStack.translate(p.requirement.offset.getX() + 0.5, p.requirement.offset.getY() + 0.5, p.requirement.offset.getZ() + 0.5);
            poseStack.scale(scale, scale, scale);
            poseStack.translate(-0.5, -0.5, -0.5);
            dispatcher.renderSingleBlock(p.requirement.state, poseStack, tintedSource, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, ModelData.EMPTY, null);
            poseStack.popPose();
        }
        // ---- Pass 2: plain boxes for anything without a texture ----
        Matrix4f matrix = poseStack.last().pose();
        VertexConsumer fill = bufferSource.getBuffer(GhostRenderTypes.GHOST_FILL);
        for (PCRAssembly.Problem p : problems) {
            if (isTextured(p)) continue;
            float[] color = p.wrongBlock ? RED : WHITE;
            float a = (p.wrongBlock ? wrongAlpha : missingAlpha) * 0.6f;
            float x = p.requirement.offset.getX();
            float y = p.requirement.offset.getY();
            float z = p.requirement.offset.getZ();
            addBox(fill, matrix, x + 0.03f, y + 0.03f, z + 0.03f, x + 0.97f, y + 0.97f, z + 0.97f, color[0], color[1], color[2], a);
        }
        // ---- Pass 3: red outlines around the wrong blocks ----
        VertexConsumer lines = bufferSource.getBuffer(RenderType.lines());
        for (PCRAssembly.Problem p : problems) {
            if (!p.wrongBlock) continue;
            double x = p.requirement.offset.getX();
            double y = p.requirement.offset.getY();
            double z = p.requirement.offset.getZ();
            LevelRenderer.renderLineBox(poseStack, lines, x, y, z, x + 1, y + 1, z + 1, 1.0f, 0.15f, 0.15f, outlineAlpha);
        }
    }
    private static List<PCRAssembly.Problem> scan(Level level, PCRBlockEntity be, PCRAssembly assembly) {
        Direction facing = be.getBlockState().getValue(PCRBlock.FACING);
        List<PCRAssembly.Problem> problems = assembly.findProblems(level, be.getBlockPos(), facing);
        if (problems.size() <= MAX_GHOSTS) return problems;
        Player player = Minecraft.getInstance().player;
        if (player == null) return new ArrayList<>(problems.subList(0, MAX_GHOSTS));
        BlockPos base = be.getBlockPos();
        double px = player.getX(), py = player.getY(), pz = player.getZ();
        List<PCRAssembly.Problem> sorted = new ArrayList<>(problems);
        sorted.sort(Comparator.comparingDouble(p -> {
            double dx = base.getX() + p.requirement.offset.getX() + 0.5 - px;
            double dy = base.getY() + p.requirement.offset.getY() + 0.5 - py;
            double dz = base.getZ() + p.requirement.offset.getZ() + 0.5 - pz;
            return dx * dx + dy * dy + dz * dz;
        }));
        return new ArrayList<>(sorted.subList(0, MAX_GHOSTS));
    }
    // ------------------------------------------------------------------ box helpers
    private static void addBox(VertexConsumer c, Matrix4f m, float x0, float y0, float z0, float x1, float y1, float z1,
                               float r, float g, float b, float a) {
        quad(c, m, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, r, g, b, a); // bottom
        quad(c, m, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, r, g, b, a); // top
        quad(c, m, x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0, r, g, b, a); // north
        quad(c, m, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, r, g, b, a); // south
        quad(c, m, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, r, g, b, a); // west
        quad(c, m, x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1, r, g, b, a); // east
    }
    private static void quad(VertexConsumer c, Matrix4f m,
                             float ax, float ay, float az, float bx, float by, float bz,
                             float cx, float cy, float cz, float dx, float dy, float dz,
                             float r, float g, float b, float a) {
        c.vertex(m, ax, ay, az).color(r, g, b, a).endVertex();
        c.vertex(m, bx, by, bz).color(r, g, b, a).endVertex();
        c.vertex(m, cx, cy, cz).color(r, g, b, a).endVertex();
        c.vertex(m, dx, dy, dz).color(r, g, b, a).endVertex();
    }
    // ------------------------------------------------------------------ tinting wrapper
    // Block models normally draw fully opaque. This wrapper intercepts their vertices and
    // multiplies the color/alpha, which is what makes the ghosts see-through and white/red.
    private static class TintedSource implements MultiBufferSource {
        private MultiBufferSource target;
        private final TintedConsumer consumer = new TintedConsumer();
        void set(MultiBufferSource target, float r, float g, float b, float a) {
            this.target = target;
            consumer.r = r;
            consumer.g = g;
            consumer.b = b;
            consumer.a = a;
        }
        @Override
        public @NotNull VertexConsumer getBuffer(@NotNull RenderType ignored) {
            consumer.delegate = target.getBuffer(GhostRenderTypes.GHOST_BLOCK);
            return consumer;
        }
    }
    private static class TintedConsumer implements VertexConsumer {
        VertexConsumer delegate;
        float r = 1.0f, g = 1.0f, b = 1.0f, a = 1.0f;
        @Override
        public @NotNull VertexConsumer vertex(double x, double y, double z) {
            delegate.vertex(x, y, z);
            return this;
        }
        @Override
        public @NotNull VertexConsumer color(int red, int green, int blue, int alpha) {
            delegate.color((int) (red * r), (int) (green * g), (int) (blue * b), (int) (alpha * a));
            return this;
        }
        @Override
        public @NotNull VertexConsumer uv(float u, float v) {
            delegate.uv(u, v);
            return this;
        }
        @Override
        public @NotNull VertexConsumer overlayCoords(int u, int v) {
            delegate.overlayCoords(u, v);
            return this;
        }
        @Override
        public @NotNull VertexConsumer uv2(int u, int v) {
            delegate.uv2(u, v);
            return this;
        }
        @Override
        public @NotNull VertexConsumer normal(float x, float y, float z) {
            delegate.normal(x, y, z);
            return this;
        }
        @Override
        public void endVertex() {
            delegate.endVertex();
        }
        @Override
        public void defaultColor(int red, int green, int blue, int alpha) {
            delegate.defaultColor(red, green, blue, alpha);
        }
        @Override
        public void unsetDefaultColor() {
            delegate.unsetDefaultColor();
        }
    }
    @Override
    public boolean shouldRenderOffScreen(@NotNull PCRBlockEntity be) {
        return true;
    }
    @Override
    public int getViewDistance() {
        return 128;
    }
}