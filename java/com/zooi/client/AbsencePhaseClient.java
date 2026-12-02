package com.zooi.wkartifacts.client;
import com.zooi.wkartifacts.WKArtifacts;
import com.zooi.wkartifacts.aura.AuraClient;
import com.zooi.wkartifacts.aura.AuraManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
@Mod.EventBusSubscriber(modid = WKArtifacts.MOD_ID, value = Dist.CLIENT)
public class AbsencePhaseClient {
    private static boolean active = false;
    private static long startTime = 0L;
    private static int duration = 0;
    private static SimpleSoundInstance sound = null;
    public static void receive(boolean begin, int ticks) {
        Minecraft mc = Minecraft.getInstance();
        if (begin) {
            if (mc.level == null) return;
            active = true;
            startTime = mc.level.getGameTime();
            duration = ticks;
            stopSound();
            sound = SimpleSoundInstance.forUI(WKArtifacts.ABSENCE_PHASE.get(), 1.0F, 1.0F);
            mc.getSoundManager().play(sound);
        } else {
            active = false;
            if (ticks < 0) stopSound();
        }
    }
    private static void stopSound() {
        if (sound != null) {
            Minecraft.getInstance().getSoundManager().stop(sound);
            sound = null;
        }
    }
    private static float elapsed(float partial) {
        Minecraft mc = Minecraft.getInstance();
        return mc.level == null ? 0.0f : (mc.level.getGameTime() - startTime) + partial;
    }
    private static float presence(float partial) {
        if (!active) return 0.0f;
        float e = elapsed(partial);
        return Mth.clamp(e / 10.0f, 0.0f, 1.0f) * Mth.clamp((duration - e) / 10.0f, 0.0f, 1.0f);
    }
    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END && active && elapsed(0.0f) > duration + 40) {
            active = false;
        }
    }
    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        active = false;
        stopSound();
    }
    @SubscribeEvent
    public static void onOverlay(RenderGuiOverlayEvent.Pre event) {
        if (event.getOverlay() != VanillaGuiOverlay.VIGNETTE.type()) return;
        float p = presence(event.getPartialTick());
        if (p <= 0.01f) return;
        GuiGraphics g = event.getGuiGraphics();
        int w = event.getWindow().getGuiScaledWidth();
        int h = event.getWindow().getGuiScaledHeight();
        g.fill(0, 0, w, h, ((int) (p * 0.30f * 255.0f) << 24) | 0x372F77);
        int edge = ((int) (p * 0.55f * 255.0f) << 24) | 0x5A5496;
        g.fillGradient(0, 0, w, h / 3, edge, 0x00000000);
        g.fillGradient(0, h - h / 3, w, h, 0x00000000, edge);
    }
    @SubscribeEvent
    public static void onFov(ViewportEvent.ComputeFov event) {
        if (!active) return;
        float pt = (float) event.getPartialTick();
        float e = elapsed(pt);
        float in = Mth.clamp(1.0f - e / 10.0f, 0.0f, 1.0f);
        float out = Mth.clamp(1.0f - (duration - e) / 10.0f, 0.0f, 1.0f);
        float sway = presence(pt) * 2.5f * Mth.sin(e * 0.12f);
        event.setFOV(event.getFOV() + 22.0f * in * in + 22.0f * out * out + sway);
    }
    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        if (!active) return;
        float pt = (float) event.getPartialTick();
        event.setRoll(event.getRoll() + presence(pt) * 1.5f * Mth.sin(elapsed(pt) * 0.09f));
    }
    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        if (active) event.setCanceled(true);
    }
    @SubscribeEvent
    public static void onRenderPlayer(RenderPlayerEvent.Pre event) {
        Player p = event.getEntity();
        boolean phased = p == Minecraft.getInstance().player
                ? active
                : AuraClient.has(p.getId(), AuraManager.BIT_PHASED);
        if (phased) event.setCanceled(true);
    }
}