package com.zooi.wkartifacts.client;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.zooi.wkartifacts.WKArtifacts;
import com.zooi.wkartifacts.block.GlyphCanvasBlock;
import com.zooi.wkartifacts.block.entity.GlyphCanvasBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;
public class GlyphCanvasRenderer implements BlockEntityRenderer<GlyphCanvasBlockEntity> {
    private static final String[] GLYPH_NAMES = {"delta", "kappa", "lambda", "rho", "zeta"};
    public GlyphCanvasRenderer(BlockEntityRendererProvider.Context context) {}
    @Override
    public void render(GlyphCanvasBlockEntity entity, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        int glyphIndex = Math.min(entity.getGlyphIndex(), GLYPH_NAMES.length - 1);
        int size = entity.getCanvasSize();
        ResourceLocation texture = new ResourceLocation(WKArtifacts.MOD_ID,"textures/block/" + GLYPH_NAMES[glyphIndex] + ".png");
        poseStack.pushPose();
        Direction facing = entity.getBlockState().getValue(GlyphCanvasBlock.FACING);
        poseStack.translate(0.5D, 0.5D, 0.5D);
        poseStack.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
        poseStack.translate(-0.5D, -0.5D, -0.49D);
        poseStack.scale(size, size, 1.0F);
        VertexConsumer builder = buffer.getBuffer(RenderType.entityCutout(texture));
        Matrix4f matrix = poseStack.last().pose();
        renderQuad(matrix, builder, packedLight);
        poseStack.popPose();
    }
    private void renderQuad(Matrix4f matrix, VertexConsumer builder, int light) {
        builder.vertex(matrix, 0.0F, 0.0F, 0.0F).color(255, 255, 255, 255).uv(0.0F, 1.0F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(0, 0, 1).endVertex();
        builder.vertex(matrix, 1.0F, 0.0F, 0.0F).color(255, 255, 255, 255).uv(1.0F, 1.0F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(0, 0, 1).endVertex();
        builder.vertex(matrix, 1.0F, 1.0F, 0.0F).color(255, 255, 255, 255).uv(1.0F, 0.0F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(0, 0, 1).endVertex();
        builder.vertex(matrix, 0.0F, 1.0F, 0.0F).color(255, 255, 255, 255).uv(0.0F, 0.0F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(0, 0, 1).endVertex();
    }
}