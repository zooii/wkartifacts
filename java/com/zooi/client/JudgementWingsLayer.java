package com.zooi.wkartifacts.client;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.zooi.wkartifacts.WKArtifacts;
import com.zooi.wkartifacts.client.model.JudgementWingsModel;
import com.zooi.wkartifacts.event.RhoBlessingEvents;
import com.zooi.wkartifacts.item.RhoBlessingItem;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
public class JudgementWingsLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("wkartifacts","textures/entity/judgement_wings.png");
    private final JudgementWingsModel model;
    public JudgementWingsLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent,JudgementWingsModel model) {
        super(parent);
        this.model = model;
    }
    @Override
    public void render(PoseStack poseStack,MultiBufferSource buffer,int packedLight,AbstractClientPlayer player,float limbSwing,float limbSwingAmount,float partialTick,float ageInTicks,float netHeadYaw,float headPitch) {
        if (RhoBlessingEvents.getBlessingLevel(player,RhoBlessingItem.BlessingType.JUDGEMENT) <= 0) {return;}
        if (player.level().dimension().equals(WKArtifacts.RHO_KEY)) {return;}
        if (player.isSpectator()) {return;}
        model.setupAnimation(player, ageInTicks, partialTick);
        poseStack.pushPose();
        this.getParentModel().body.translateAndRotate(poseStack);
        poseStack.translate(0.0D, 0.0D, 0.15D);
        poseStack.scale(2.0F, 2.5F,2.0F);
        VertexConsumer vertexConsumer = buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        model.renderToBuffer(
                poseStack,
                vertexConsumer,
                packedLight,
                OverlayTexture.NO_OVERLAY,
                1.0F,
                1.0F,
                1.0F,
                1.0F
        );
        poseStack.popPose();
    }
}