package com.zooi.wkartifacts.client;
import com.zooi.wkartifacts.WKArtifacts;
import com.zooi.wkartifacts.client.model.JudgementWingsModel;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
@Mod.EventBusSubscriber(modid = WKArtifacts.MOD_ID,bus = Mod.EventBusSubscriber.Bus.MOD,value = Dist.CLIENT)
public class JudgementWingsClient {
    @SubscribeEvent
    public static void registerLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {event.registerLayerDefinition(JudgementWingsModel.LAYER_LOCATION,JudgementWingsModel::createBodyLayer);}
    @SubscribeEvent
    public static void addLayers(EntityRenderersEvent.AddLayers event) {
        for (String skin : event.getSkins()) {
            PlayerRenderer renderer = event.getSkin(skin);
            if (renderer == null) {continue;}
            JudgementWingsModel model = new JudgementWingsModel(event.getEntityModels().bakeLayer(JudgementWingsModel.LAYER_LOCATION));
            renderer.addLayer(new JudgementWingsLayer(renderer,model));
        }
    }
}