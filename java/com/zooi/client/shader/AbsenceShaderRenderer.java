package com.zooi.wkartifacts.client.shader;
import com.zooi.wkartifacts.WKArtifacts;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.PostPass;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.io.IOException;
import java.lang.reflect.Field;
import java.util.List;
@Mod.EventBusSubscriber(modid = WKArtifacts.MOD_ID,value = Dist.CLIENT,bus = Mod.EventBusSubscriber.Bus.FORGE)
public class AbsenceShaderRenderer {
    private static final Logger LOGGER = LoggerFactory.getLogger("WKArtifacts/AbsenceShader");
    private static final ResourceLocation SHADER_LOCATION = new ResourceLocation(WKArtifacts.MOD_ID,"shaders/post/absence.json");
    private static PostChain activeChain;
    private static int durationTicks = 0;
    private static int maxTicks = 1;
    private static float initialIntensity = 1.0F;
    private static float intensity = 0.0F;
    private static int lastWidth = -1;
    private static int lastHeight = -1;
    private static Field passesField;
    private static boolean reflectionFailed = false;
    private static boolean shaderFailed = false;
    public static void trigger(float chargeProgress) {
        Minecraft mc = Minecraft.getInstance();
        if (!mc.isSameThread()) {
            final float progress = chargeProgress;
            mc.execute(() -> trigger(progress));
            return;
        }
        chargeProgress = Math.max(0.0F, Math.min(1.0F, chargeProgress));
        initialIntensity = 0.65F + chargeProgress * 0.35F;
        intensity = initialIntensity;
        maxTicks = Math.round(10.0F + chargeProgress * 8.0F);
        durationTicks = maxTicks;
        shaderFailed = false;
    }
    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {return;}
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            durationTicks = 0;
            intensity = 0.0F;
            closeChain();
            return;
        }
        if (durationTicks > 0) {
            durationTicks--;
            intensity = initialIntensity * ((float) durationTicks / maxTicks);
            if (durationTicks == 0) {
                intensity = 0.0F;
                closeChain();
            }
        }
    }
    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || durationTicks <= 0 || shaderFailed) {return;}
        if (activeChain == null && !createChain(mc)) {return;}
        resizeChainIfNeeded(mc);
        float time = mc.level.getGameTime() + event.getPartialTick();
        if (!updateUniforms(time)) {return;}
        try {
            activeChain.process(mc.getFrameTime());
            mc.getMainRenderTarget().bindWrite(true);
        } catch (Exception e) {
            LOGGER.error("Failed to process Absence shader", e);
            closeChain();
            shaderFailed = true;
        }
    }
    private static boolean createChain(Minecraft mc) {
        try {
            activeChain = new PostChain(mc.getTextureManager(),mc.getResourceManager(),mc.getMainRenderTarget(),SHADER_LOCATION);
            lastWidth = -1;
            lastHeight = -1;
            resizeChainIfNeeded(mc);
            return true;
        } catch (IOException | RuntimeException e) {
            LOGGER.error("Could not load Absence shader: {}",SHADER_LOCATION,e);
            closeChain();
            shaderFailed = true;
            return false;
        }
    }
    private static void resizeChainIfNeeded(Minecraft mc) {
        if (activeChain == null) {return;}
        int width = mc.getWindow().getWidth();
        int height = mc.getWindow().getHeight();
        if (width > 0 && height > 0 && (width != lastWidth || height != lastHeight)) {
            activeChain.resize(width, height);
            lastWidth = width;
            lastHeight = height;
        }
    }
    private static boolean updateUniforms(float time) {
        List<PostPass> passes = getPasses();
        if (passes == null) {return false;}
        for (PostPass pass : passes) {
            var effect = pass.getEffect();
            if (effect.getUniform("Time") != null) {
                effect.getUniform("Time").set(time);
            }
            if (effect.getUniform("Intensity") != null) {
                effect.getUniform("Intensity").set(intensity);
            }
        }
        return true;
    }
    @SuppressWarnings("unchecked")
    private static List<PostPass> getPasses() {
        if (activeChain == null || reflectionFailed) {return null;}
        try {
            if (passesField == null) {
                passesField = ObfuscationReflectionHelper.findField(PostChain.class,"f_110009_");
            }
            return (List<PostPass>) passesField.get(activeChain);
        } catch (Exception e) {
            reflectionFailed = true;
            LOGGER.error("Could not access Absence shader passes", e);
            closeChain();
            return null;
        }
    }
    private static void closeChain() {
        if (activeChain != null) {
            try {activeChain.close();} catch (Exception ignored) {}
            activeChain = null;
        }
        lastWidth = -1;
        lastHeight = -1;
    }
}