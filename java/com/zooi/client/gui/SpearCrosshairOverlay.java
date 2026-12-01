package com.zooi.wkartifacts.client.gui;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import com.zooi.wkartifacts.WKArtifacts;
import com.zooi.wkartifacts.entity.SpearEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import java.util.List;
@Mod.EventBusSubscriber(modid = WKArtifacts.MOD_ID,value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class SpearCrosshairOverlay {
    private static final ResourceLocation SPEAR_CROSSHAIR = new ResourceLocation( WKArtifacts.MOD_ID, "textures/gui/spear_crosshair.png");
    private static final float ROTATION_SPEED = 12.0F;
    private static Matrix4f lastProjection;
    private static Matrix4f lastView;
    private static Vec3 lastCameraPos;
    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) {return;}
        lastProjection = new Matrix4f(event.getProjectionMatrix());
        lastView = new Matrix4f(event.getPoseStack().last().pose());
        lastCameraPos = event.getCamera().getPosition();
    }
    @SubscribeEvent
    public static void onRenderGuiOverlay(RenderGuiOverlayEvent.Post event) {
        if (event.getOverlay() != VanillaGuiOverlay.CROSSHAIR.type()) {return;}
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || mc.level == null) {return;}
        if (!player.getMainHandItem().isEmpty()) {return;}
        SpearEntity targetSpear = getTargetRecallSpear(mc, player, 256.0D);
        if (targetSpear == null) {return;}
        float partialTick = event.getPartialTick();
        double spearX = Mth.lerp(partialTick,targetSpear.xOld,targetSpear.getX());
        double spearY = Mth.lerp(partialTick, targetSpear.yOld, targetSpear.getY()) + 0.05D;
        double spearZ = Mth.lerp(partialTick,targetSpear.zOld,targetSpear.getZ());
        Vec3 spearWorldPos = new Vec3(spearX,spearY,spearZ);
        Vector3f screenPos = projectToScreen(spearWorldPos);
        if (screenPos == null) {return;}
        double distance = player.getEyePosition(partialTick).distanceTo(spearWorldPos);
        float scale = Mth.clamp(
                8.0F / (float) Math.max(1.0D, distance),
                0.4F,
                1.5F
        );
        float alpha = Mth.clamp(
                (float) (distance / 32.0D),
                0.3F,
                1.0F
        );
        int drawWidth = Math.round(16 * scale);
        int drawHeight = Math.round(16 * scale);
        float rotation =((mc.level.getGameTime() + partialTick) * ROTATION_SPEED / 20.0F) % 360.0F;
        GuiGraphics guiGraphics = event.getGuiGraphics();
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderColor(1.0F,1.0F,1.0F,alpha);
        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate(screenPos.x(),screenPos.y(),0.0F);
        guiGraphics.pose().mulPose(Axis.ZP.rotationDegrees(rotation));
        guiGraphics.blit(
                SPEAR_CROSSHAIR,
                -drawWidth / 2,
                -drawHeight / 2,
                0,
                0,
                drawWidth,
                drawHeight,
                drawWidth,
                drawHeight
        );
        guiGraphics.pose().popPose();
        RenderSystem.setShaderColor(1.0F,1.0F,1.0F,1.0F);
    }
    private static SpearEntity getTargetRecallSpear(Minecraft mc,Player player,double reachDistance) {
        Vec3 eyePos = player.getEyePosition();
        Vec3 lookVec = player.getViewVector(1.0F);
        Vec3 reachVec = eyePos.add(lookVec.scale(reachDistance));
        AABB searchBox = new AABB(eyePos,reachVec).inflate(2.0D);
        List<SpearEntity> spears = mc.level.getEntitiesOfClass(
                SpearEntity.class,
                searchBox,
                spear -> spear.getOwner() == player && !spear.isReturning() && spear.isEmbedded()
        );
        SpearEntity closestSpear = null;
        double closestDist = reachDistance;
        for (SpearEntity spear : spears) {
            AABB hitBox = spear.getBoundingBox().inflate(6.0D);
            var clip = hitBox.clip(eyePos,reachVec);
            if (clip.isPresent()) {
                double dist = eyePos.distanceTo(clip.get());
                if (dist < closestDist) {
                    closestDist = dist;
                    closestSpear = spear;
                }
            }
        }
        return closestSpear;
    }
    private static Vector3f projectToScreen(Vec3 worldPos) {
        if (lastProjection == null|| lastView == null|| lastCameraPos == null) {return null;}
        Vector3f pos = new Vector3f(
                (float) (worldPos.x - lastCameraPos.x),
                (float) (worldPos.y - lastCameraPos.y),
                (float) (worldPos.z - lastCameraPos.z)
        );
        Matrix4f mvp = new Matrix4f(lastProjection).mul(lastView);
        Vector4f clip = new Vector4f(pos, 1.0F);
        clip.mul(mvp);
        if (clip.w() <= 0.0F) {return null;}
        float ndcX = clip.x() / clip.w();
        float ndcY = clip.y() / clip.w();
        int width = Minecraft.getInstance().getWindow().getGuiScaledWidth();
        int height = Minecraft.getInstance().getWindow().getGuiScaledHeight();
        return new Vector3f(
                (ndcX + 1.0F) * 0.5F * width,
                (1.0F - ndcY) * 0.5F * height,
                clip.w()
        );
    }
}