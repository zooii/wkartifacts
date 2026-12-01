package com.zooi.wkartifacts.client;
import com.zooi.wkartifacts.WKArtifacts;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
public class ModDimensionEffects {
    public static final ResourceLocation DELTA_EFFECTS = new ResourceLocation(WKArtifacts.MOD_ID, "delta_effects");
    public static final ResourceLocation RHO_EFFECTS = new ResourceLocation(WKArtifacts.MOD_ID, "rho_effects");
    public static class DeltaEffects extends DimensionSpecialEffects {
        public DeltaEffects() {
            super(Float.NaN,false,DimensionSpecialEffects.SkyType.NONE,false,false);
        }
        @Override
        public Vec3 getBrightnessDependentFogColor(Vec3 color, float sunHeight) {
            return new Vec3(0.0,0.3,0.27);
        }
        @Override
        public boolean isFoggyAt(int x, int y) {
            return false;
        }
        @Override
        public float[] getSunriseColor(float skyAngle, float ticks) {
            return null;
        }
    }
    public static class RhoEffects extends DimensionSpecialEffects {
        public RhoEffects() {
            super(Float.NaN,false,DimensionSpecialEffects.SkyType.NONE,false,true);
        }
        @Override
        public Vec3 getBrightnessDependentFogColor(Vec3 color, float sunHeight) {
            return Vec3.ZERO;
        }
        @Override
        public boolean isFoggyAt(int x, int y) {
            return false;
        }
        @Override
        public float[] getSunriseColor(float skyAngle, float ticks) {
            return null;
        }
    }
    @Mod.EventBusSubscriber(modid = WKArtifacts.MOD_ID,bus = Mod.EventBusSubscriber.Bus.MOD,value = Dist.CLIENT)
    public static class Registration {
        @SubscribeEvent
        public static void registerDimensionEffects(RegisterDimensionSpecialEffectsEvent event) {
            event.register(DELTA_EFFECTS, new DeltaEffects());
            event.register(RHO_EFFECTS, new RhoEffects());
        }
    }
}