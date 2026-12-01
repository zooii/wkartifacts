package com.zooi.wkartifacts.client;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.zooi.wkartifacts.WKArtifacts;
import com.zooi.wkartifacts.item.SledgehammerItem;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Quaternionf;
@Mod.EventBusSubscriber(modid = WKArtifacts.MOD_ID, value = Dist.CLIENT)
public class SledgehammerEffects {
    // ======================= TUNING =======================
    private static final float WINDUP_DEGREES = 110.0f;  // how far the hammer tilts back while charging (flip the sign if it goes the wrong way)
    private static final float SLAM_DEGREES = -55.0f;   // how far forward it swings on release
    private static final float WINDUP_RAISE = 0.40f;    // lifts the hammer into view while charging (the held item sits low)
    private static final float IDLE_RAISE = 0.45f;
    private static final float WINDUP_PULL = 0.10f;     // moves it toward you
    private static final float HIT_DELAY_TICKS = 2.0f;
    private static final float RECOVERY_TICKS = 6.0f;
    private static final float SWING_TICKS = HIT_DELAY_TICKS + RECOVERY_TICKS/2;
    // ======================================================
    private static boolean wasUsing = false;
    private static int lastTicks = 0;
    private static int lastFull = SledgehammerItem.SLAM_FULL_TICKS;
    private static long swingStart = -1000L;
    private static float swingCharge = 0.0f;
    private static boolean usingHammer(Player p) {
        return p.isUsingItem() && p.getUseItem().getItem() instanceof SledgehammerItem;
    }
    private static int fullTicks(ItemStack s) {
        return SledgehammerItem.isFractureMode(s) ? SledgehammerItem.FRACTURE_FULL_TICKS : SledgehammerItem.SLAM_FULL_TICKS;
    }
    // Notices when you let go, so the swing animation can play
    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        Player p = mc.player;
        if (p == null || mc.level == null) {
            wasUsing = false;
            return;
        }
        if (usingHammer(p)) {
            wasUsing = true;
            lastTicks = p.getTicksUsingItem();
            lastFull = fullTicks(p.getUseItem());
        } else if (wasUsing) {
            wasUsing = false;
            if (lastTicks >= 8) {
                swingStart = mc.level.getGameTime();
                swingCharge = Mth.clamp(lastTicks / (float) lastFull, 0.0f, 1.0f);
            }
        }
    }
    // Rotates around where the hand is, not around the camera
    private static void rotateAroundHand(PoseStack ps, float side, Quaternionf q) {
        ps.translate(side * 0.56f, -0.52f, -0.72f);
        ps.mulPose(q);
        ps.translate(-side * 0.56f, 0.52f, 0.72f);
    }
    private static float ease(float t) {
        t = Mth.clamp(t, 0.0f, 1.0f);
        return t * t * (3.0f - 2.0f * t);
    }
    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        Minecraft mc = Minecraft.getInstance();
        Player p = mc.player;
        if (p == null || mc.level == null || !(event.getItemStack().getItem() instanceof SledgehammerItem)) return;
        PoseStack ps = event.getPoseStack();
        float pt = event.getPartialTick();
        float side = p.getMainArm() == HumanoidArm.RIGHT ? 1.0f : -1.0f;
        ps.translate(0.0f, IDLE_RAISE, 0.0f);
        if (usingHammer(p)) {
            float ticks = p.getTicksUsingItem() + pt;
            float f = ease(ticks / fullTicks(p.getUseItem()));
            float shiver = f >= 1.0f ? Mth.sin(ticks * 2.3f) * 0.012f : 0.0f; // shakes at full charge
            ps.translate(shiver, WINDUP_RAISE * f, WINDUP_PULL * f);
            rotateAroundHand(ps, side, Axis.XP.rotationDegrees(WINDUP_DEGREES * f));
        } else if (swingStart >= 0) {
            float elapsed = mc.level.getGameTime() - swingStart + pt;
            if (elapsed >= 0.0f && elapsed < SWING_TICKS) {
                float windAngle = WINDUP_DEGREES * swingCharge;
                float angle;
                float raise;

                if (elapsed < HIT_DELAY_TICKS) {
                    // Swing down from windup angle to SLAM_DEGREES right as the 5-tick delay finishes
                    float downT = ease(elapsed / HIT_DELAY_TICKS);
                    angle = Mth.lerp(downT, windAngle, SLAM_DEGREES);
                    raise = WINDUP_RAISE * swingCharge * (1.0f - downT);
                } else {
                    // Recover from SLAM_DEGREES back to neutral after the impact lands
                    float recT = ease((elapsed - HIT_DELAY_TICKS) / RECOVERY_TICKS);
                    angle = Mth.lerp(recT, SLAM_DEGREES, 0.0f);
                    raise = -0.08f * Mth.sin(recT * Mth.PI);
                }

                ps.translate(0.0f, raise, 0.0f);
                rotateAroundHand(ps, side, Axis.XP.rotationDegrees(angle));
            }
        }
    }
}