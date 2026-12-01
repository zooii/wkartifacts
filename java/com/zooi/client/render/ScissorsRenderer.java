package com.zooi.wkartifacts.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.zooi.wkartifacts.entity.ScissorsEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import org.jetbrains.annotations.NotNull;

public class ScissorsRenderer extends EntityRenderer<ScissorsEntity> {

    // ======================= TUNING (the item model's orientation is a guess) =======================
    private static final float SPIN_DEGREES_PER_TICK = 55.0f;
    private static final boolean SPIN_AROUND_FLIGHT_AXIS = true; // false = tumbles end over end instead
    // ================================================================================================

    private final ItemRenderer itemRenderer;

    public ScissorsRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(ScissorsEntity entity, float entityYaw, float partialTicks, PoseStack poseStack,
                       @NotNull MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();
        float yaw = Mth.lerp(partialTicks, entity.yRotO, entity.getYRot());
        float pitch = Mth.lerp(partialTicks, entity.xRotO, entity.getXRot());
        poseStack.mulPose(Axis.YP.rotationDegrees(yaw - 90.0F));
        poseStack.mulPose(Axis.ZP.rotationDegrees(pitch - 90.0F));

        float spin = (entity.tickCount + partialTicks) * SPIN_DEGREES_PER_TICK;
        poseStack.mulPose(SPIN_AROUND_FLIGHT_AXIS ? Axis.YP.rotationDegrees(spin) : Axis.XP.rotationDegrees(spin));

        // the item's own glint and glow are kept, because the stack is drawn as an item
        this.itemRenderer.renderStatic(entity.getItem(), ItemDisplayContext.FIXED, packedLight,
                OverlayTexture.NO_OVERLAY, poseStack, buffer, entity.level(), entity.getId());
        poseStack.popPose();
        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull ScissorsEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}