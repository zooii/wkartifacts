package com.zooi.wkartifacts.client;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.zooi.wkartifacts.WKArtifacts;
import com.zooi.wkartifacts.client.model.JudgementWingsModel;
import com.zooi.wkartifacts.event.RhoBlessingEvents;
import com.zooi.wkartifacts.item.RhoBlessingItem;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
@Mod.EventBusSubscriber(modid = WKArtifacts.MOD_ID,bus = Mod.EventBusSubscriber.Bus.FORGE,value = Dist.CLIENT)
public class JudgementWingsFirstPerson {
    private static final ResourceLocation TEXTURE = new ResourceLocation("wkartifacts","textures/entity/judgement_wings.png");
    private static JudgementWingsModel model;
    @SubscribeEvent
    public static void renderFirstPersonWings(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) {return;}
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {return;}
        if (!minecraft.options.getCameraType().isFirstPerson()) {return;}
        AbstractClientPlayer player = minecraft.player;
        if (player.isSpectator()) {return;}
        if (player.level().dimension().equals(WKArtifacts.RHO_KEY)) {return;}
        if (RhoBlessingEvents.getBlessingLevel(player,RhoBlessingItem.BlessingType.JUDGEMENT) <= 0) {return;}
        if (model == null) {
            model = new JudgementWingsModel(minecraft.getEntityModels().bakeLayer(JudgementWingsModel.LAYER_LOCATION));
        }
        renderWings(
                event.getPoseStack(),
                event.getPartialTick(),
                player
        );
    }
    private static void renderWings(PoseStack poseStack,float partialTick,AbstractClientPlayer player) {
        Minecraft minecraft = Minecraft.getInstance();
        float ageInTicks = player.tickCount + partialTick;
        model.setupAnimation(player,ageInTicks,partialTick);
        Camera camera = minecraft.gameRenderer.getMainCamera();
        double playerX = Mth.lerp(partialTick,player.xo,player.getX());
        double playerY = Mth.lerp(partialTick,player.yo,player.getY());
        double playerZ = Mth.lerp(partialTick,player.zo,player.getZ());
        double cameraX = camera.getPosition().x;
        double cameraY = camera.getPosition().y;
        double cameraZ = camera.getPosition().z;
        poseStack.pushPose();
        poseStack.translate(
                playerX - cameraX,
                playerY - cameraY,
                playerZ - cameraZ
        );
        float bodyYaw = Mth.rotLerp(
                partialTick,
                player.yRotO,
                player.getYRot()
        );
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - bodyYaw));
        PlayerRenderer renderer = (PlayerRenderer) minecraft.getEntityRenderDispatcher().getRenderer(player);
        PlayerModel<AbstractClientPlayer> playerModel = renderer.getModel();
        playerModel.body.translateAndRotate(poseStack);
        poseStack.translate(0.0D,1.25D,0.15D);
        poseStack.scale(2.0F,2.5F,2.0F);
        MultiBufferSource.BufferSource buffer = minecraft.renderBuffers().bufferSource();
        VertexConsumer vertexConsumer = buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        int packedLight = LevelRenderer.getLightColor(player.level(),player.blockPosition());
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
        buffer.endBatch(RenderType.entityCutoutNoCull(TEXTURE));
        poseStack.popPose();
    }
}