package com.zooi.wkartifacts.client;
import com.zooi.wkartifacts.WKArtifacts;
import com.zooi.wkartifacts.block.entity.PCRBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
@Mod.EventBusSubscriber(modid = WKArtifacts.MOD_ID, value = Dist.CLIENT)
public class PCREffects {
    // ======================= TUNING =======================
    private static final float RANGE = 48.0f;
    private static final float MAX_SHAKE_DEGREES = 1.6f;
    private static final float MAX_DRAG_ROLL_DEGREES = 5.0f;
    private static final float MAX_TINT_ALPHA = 0.5f;
    private static final int TINT_RGB = 0xB00A14;
    private static final float ACTIVATION_PULSE_TICKS = 40.0f;
    private static final float COLLAPSE_PULSE_TICKS = 70.0f;
    private static final float OPEN_RUMBLE = 0.10f;
    private static final boolean SHAKE_ENABLED = true;
    private static float rumble = 0.0f;
    private static float impact = 0.0f;
    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        Level level = mc.level;
        float targetRumble = 0.0f;
        float targetImpact = 0.0f;
        if (player != null && level != null) {
            long now = level.getGameTime();
            for (PCRBlockEntity be : PCRBlockEntity.CLIENT_INSTANCES) {
                if (be.isRemoved() || be.getLevel() != level) continue;
                double dist = Math.sqrt(be.getBlockPos().distToCenterSqr(player.getX(), player.getY(), player.getZ()));
                float falloff = 1.0f - Mth.clamp((float) (dist / RANGE), 0.0f, 1.0f);
                falloff *= falloff;
                if (falloff <= 0.0f) continue;
                float r = 0.0f;
                float i = 0.0f;
                float charge = be.getChargeProgress(0.0f);
                if (charge >= 0.0f) {
                    r = charge * charge; // builds up faster near the end
                } else if (be.isActive()) {
                    r = OPEN_RUMBLE;
                    long sinceOpen = now - (be.getChargeStartTime() + PCRBlockEntity.CHARGE_DURATION_TICKS);
                    if (be.getChargeStartTime() >= 0 && sinceOpen >= 0 && sinceOpen < ACTIVATION_PULSE_TICKS) {
                        i = 1.0f - sinceOpen / ACTIVATION_PULSE_TICKS;
                    }
                }
                long sinceBreak = now - be.getBreakdownTime();
                if (be.getBreakdownTime() >= 0 && sinceBreak >= 0 && sinceBreak < COLLAPSE_PULSE_TICKS) {
                    i = Math.max(i, 1.0f - sinceBreak / COLLAPSE_PULSE_TICKS);
                }
                targetRumble = Math.max(targetRumble, r * falloff);
                targetImpact = Math.max(targetImpact, i * falloff);
            }
        }
        rumble += (targetRumble - rumble) * 0.15f;
        impact += (targetImpact - impact) * 0.5f;
        if (rumble < 0.001f) rumble = 0.0f;
        if (impact < 0.001f) impact = 0.0f;
    }
    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        if (!SHAKE_ENABLED || (rumble <= 0.0f && impact <= 0.0f)) return;
        Level level = Minecraft.getInstance().level;
        if (level == null) return;
        float t = level.getGameTime() + (float) event.getPartialTick();
        float amp = impact * MAX_SHAKE_DEGREES;
        float shakeYaw = amp * (Mth.sin(t * 1.7f) + Mth.sin(t * 2.9f + 1.3f)) * 0.5f;
        float shakePitch = amp * (Mth.sin(t * 2.3f + 0.7f) + Mth.sin(t * 3.7f)) * 0.5f;
        float shakeRoll = amp * (Mth.sin(t * 1.9f + 2.1f) + Mth.sin(t * 3.1f + 0.4f)) * 0.5f;
        float dragRoll = rumble * MAX_DRAG_ROLL_DEGREES * Mth.sin(t * 0.03f);
        event.setYaw(event.getYaw() + shakeYaw);
        event.setPitch(event.getPitch() + shakePitch);
        event.setRoll(event.getRoll() + shakeRoll + dragRoll);
    }
    @SubscribeEvent
    public static void onRenderOverlay(RenderGuiOverlayEvent.Pre event) {
        if (event.getOverlay() != VanillaGuiOverlay.VIGNETTE.type()) return;
        float s = Mth.clamp(rumble * 0.8f + impact * 0.6f, 0.0f, 1.0f);
        if (s <= 0.01f) return;
        GuiGraphics g = event.getGuiGraphics();
        int w = event.getWindow().getGuiScaledWidth();
        int h = event.getWindow().getGuiScaledHeight();
        int a = (int) (s * MAX_TINT_ALPHA * 255.0f);
        g.fill(0, 0, w, h, (a << 24) | TINT_RGB);
        int edge = ((int) (s * 0.55f * 255.0f) << 24) | 0x300008;
        g.fillGradient(0, 0, w, h / 3, edge, 0x00000000);
        g.fillGradient(0, h - h / 3, w, h, 0x00000000, edge);
    }
}