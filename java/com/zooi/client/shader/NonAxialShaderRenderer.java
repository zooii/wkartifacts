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
@Mod.EventBusSubscriber(modid = WKArtifacts.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class NonAxialShaderRenderer {
    private static final Logger LOGGER = LoggerFactory.getLogger("WKArtifacts/NonAxialShader");
    private static final ResourceLocation SHADER_LOCATION = new ResourceLocation(WKArtifacts.MOD_ID, "shaders/post/non_axial.json");
    private static PostChain activeChain;
    private static int durationTicks = 0;
    private static int maxTicks = 20;
    private static int lastWidth = -1;
    private static int lastHeight = -1;
    private static Field passesField;
    private static boolean reflectionFailed = false;
    private static boolean shaderFailed = false;
    public static void trigger(int ticks) {
        Minecraft mc = Minecraft.getInstance();
        if (!mc.isSameThread()) {
            mc.execute(() -> trigger(ticks));
            return;
        }
        durationTicks = Math.max(1, ticks);
        maxTicks = durationTicks;
        shaderFailed = false;
    }
    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (durationTicks > 0) {
            durationTicks--;
            if (durationTicks == 0) closeChain();
        }
    }
    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || durationTicks <= 0 || shaderFailed) return;
        if (activeChain == null && !createChain(mc)) return;
        resizeChainIfNeeded(mc);
        float progress = Math.max(0.0F, Math.min(1.0F, (float) durationTicks / maxTicks));
        float intensity = (float) Math.sin(progress * Math.PI);
        if (!updateUniforms(mc, intensity, event.getPartialTick())) return;
        try {
            activeChain.process(mc.getFrameTime());
            mc.getMainRenderTarget().bindWrite(true);
        } catch (Exception e) {
            LOGGER.error("Failed to process Non-Axial shader", e);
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
            LOGGER.error("Could not load Non-Axial shader: {}", SHADER_LOCATION, e);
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
    private static boolean updateUniforms(Minecraft mc, float intensity, float partialTick) {
        List<PostPass> passes = getPasses();
        if (passes == null) return false;
        float time = mc.level.getGameTime() + partialTick;
        for (PostPass pass : passes) {
            var effect = pass.getEffect();
            if (effect.getUniform("Intensity") != null) effect.getUniform("Intensity").set(intensity * 1.5F);
            if (effect.getUniform("Time") != null) effect.getUniform("Time").set(time);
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