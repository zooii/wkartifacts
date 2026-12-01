package com.zooi.wkartifacts.client.shader;
import com.zooi.wkartifacts.WKArtifacts;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.PostPass;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.io.IOException;
import java.lang.reflect.Field;
import java.util.List;
@Mod.EventBusSubscriber(modid = WKArtifacts.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class TimepieceShaderRenderer {
    private static final Logger LOGGER = LoggerFactory.getLogger("WKArtifacts/TimepieceShader");
    private static final ResourceLocation SHADER_LOCATION = new ResourceLocation(WKArtifacts.MOD_ID, "shaders/post/timepiece.json");
    private static PostChain activeChain;
    private static boolean active = false;
    private static int lastWidth = -1;
    private static int lastHeight = -1;
    private static float intensity = 0.0F;
    private static float targetIntensity = 0.0F;
    private static final float FADE_IN_SPEED = 3.0F;
    private static final float FADE_OUT_SPEED = 2.0F;
    private static Field passesField;
    private static boolean reflectionFailed = false;
    private static boolean shaderFailed = false;
    public static void setActive(boolean state) {
        Minecraft mc = Minecraft.getInstance();
        if (!mc.isSameThread()) {
            mc.execute(() -> setActive(state));
            return;
        }
        active = state;
        targetIntensity = state ? 1.0F : 0.0F;
        if (state) {shaderFailed = false;}
    }
    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        if (activeChain == null && !createChain(mc)) return;
        if ((!active && intensity <= 0.0F) || shaderFailed) return;
        resizeChainIfNeeded(mc);
        float time = mc.level.getGameTime() + event.getPartialTick();
        if (!updateUniforms(time)) return;
        try {
            activeChain.process(mc.getFrameTime());
            mc.getMainRenderTarget().bindWrite(true);
        } catch (Exception e) {
            LOGGER.error("Failed to process Timepiece shader", e);
            closeChain();
            shaderFailed = true;
        }
    }
    private static boolean createChain(Minecraft mc) {
        try {
            activeChain = new PostChain(mc.getTextureManager(), mc.getResourceManager(), mc.getMainRenderTarget(), SHADER_LOCATION);
            lastWidth = -1;
            lastHeight = -1;
            resizeChainIfNeeded(mc);
            return true;
        } catch (IOException | RuntimeException e) {
            LOGGER.error("Could not load Timepiece shader: {}", SHADER_LOCATION, e);
            closeChain();
            shaderFailed = true;
            return false;
        }
    }
    private static void resizeChainIfNeeded(Minecraft mc) {
        if (activeChain == null) return;
        int w = mc.getWindow().getWidth();
        int h = mc.getWindow().getHeight();
        if (w > 0 && h > 0 && (w != lastWidth || h != lastHeight)) {
            activeChain.resize(w, h);
            lastWidth = w;
            lastHeight = h;
        }
    }
    private static boolean updateUniforms(float time) {
        List<PostPass> passes = getPasses();
        if (passes == null) return false;
        float delta = Minecraft.getInstance().getDeltaFrameTime();
        if (targetIntensity > intensity) {
            intensity = Math.min(targetIntensity, intensity + FADE_IN_SPEED * delta / 20.0F);
        } else if (targetIntensity < intensity) {
            intensity = Math.max(targetIntensity, intensity - FADE_OUT_SPEED * delta / 20.0F);
        }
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
        if (activeChain == null || reflectionFailed) return null;
        try {
            if (passesField == null) {
                passesField = ObfuscationReflectionHelper.findField(PostChain.class, "f_110009_");
            }
            return (List<PostPass>) passesField.get(activeChain);
        } catch (Exception e) {
            reflectionFailed = true;
            closeChain();
            return null;
        }
    }
    private static void closeChain() {
        if (activeChain != null) {
            try { activeChain.close(); } catch (Exception ignored) {}
            activeChain = null;
        }
        lastWidth = -1;
        lastHeight = -1;
    }
}