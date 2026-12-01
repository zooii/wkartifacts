package com.zooi.wkartifacts.client.render;

import com.zooi.wkartifacts.client.model.node;
import com.zooi.wkartifacts.entity.RemoteNodeEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

public class RemoteNodeRenderer extends EntityRenderer<RemoteNodeEntity> {

    private static final ResourceLocation TEXTURE =
            new ResourceLocation("wkartifacts", "textures/entity/node.png");

    private final node<RemoteNodeEntity> model;

    public RemoteNodeRenderer(EntityRendererProvider.Context context) {
        super(context);
        // Load the baked model layer
        this.model = new node<>(context.bakeLayer(node.LAYER_LOCATION));
    }

    @Override
    public void render(RemoteNodeEntity entity, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();

        // 1. Calculate age in ticks for smooth frame rate independent animation
        float ageInTicks = entity.tickCount + partialTicks;

        // 2. Center position above the entity position
        poseStack.translate(0.0D, 0.5D, 0.0D);

        // 3. Trigger setupAnim in node.java
        this.model.setupAnim(entity, 0.0F, 0.0F, ageInTicks, 0.0F, 0.0F);

        // 4. Draw standard cutout texture
        VertexConsumer vertexConsumer = buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        this.model.renderToBuffer(poseStack, vertexConsumer, packedLight, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);

        poseStack.popPose();
        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull RemoteNodeEntity entity) {
        return TEXTURE;
    }
}