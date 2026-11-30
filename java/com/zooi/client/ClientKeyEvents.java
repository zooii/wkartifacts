package com.zooi.wkartifacts.client;
import com.zooi.wkartifacts.WKArtifacts;
import com.zooi.wkartifacts.event.RhoBlessingEvents;
import com.zooi.wkartifacts.event.TrinketEvents;
import com.zooi.wkartifacts.item.RhoBlessingItem;
import com.zooi.wkartifacts.network.C2SDoubleJumpPacket;
import com.zooi.wkartifacts.network.C2SJudgementFlightPacket;
import com.zooi.wkartifacts.network.NetworkHandler;
import com.zooi.wkartifacts.network.ToggleRemoteModePacket;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
@Mod.EventBusSubscriber(modid = WKArtifacts.MOD_ID,value = Dist.CLIENT,bus = Mod.EventBusSubscriber.Bus.FORGE)
public class ClientKeyEvents {
    private static boolean wasJumpKeyDown = false;
    private static boolean canDoubleJump = false;
    private static boolean isFlightActive = false;
    @SubscribeEvent
    public static void onKeyInput(InputEvent.Key event) {
        if (KeyBindings.REMOTE_MODE_KEY.consumeClick()) {
            NetworkHandler.INSTANCE.sendToServer(new ToggleRemoteModePacket());
        }
    }
    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {return;}
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null) {
            wasJumpKeyDown = false;
            canDoubleJump = false;
            isFlightActive = false;
            return;
        }
        boolean jumpKeyDown = mc.options.keyJump.isDown();
        boolean isSneaking = mc.options.keyShift.isDown();
        boolean inAir = !player.onGround() && !player.isInWater() && !player.onClimbable();
        boolean newJumpPress = jumpKeyDown && !wasJumpKeyDown;
        int judgementLvl = RhoBlessingEvents.getBlessingLevel(player,RhoBlessingItem.BlessingType.JUDGEMENT);
        if (!inAir && isFlightActive) {
            isFlightActive = false;
            NetworkHandler.INSTANCE.sendToServer(new C2SJudgementFlightPacket(false));
        }
        if (newJumpPress && inAir && isSneaking && judgementLvl > 0) {
            isFlightActive = !isFlightActive;
            NetworkHandler.INSTANCE.sendToServer(new C2SJudgementFlightPacket(isFlightActive));
        }
        if (!inAir) {
            canDoubleJump = false;
        } else if (!jumpKeyDown) {
            canDoubleJump = true;
        }
        if (newJumpPress && canDoubleJump && !isFlightActive && inAir) {
            int overwhelmedLvl = RhoBlessingEvents.getBlessingLevel(player, RhoBlessingItem.BlessingType.OVERWHELMED);
            boolean pumpReady = TrinketEvents.bestPumpCharge(player) >= TrinketEvents.PUMP_READY && !TrinketEvents.isInRhoChallenge(player);
            if (overwhelmedLvl > 0 || pumpReady) {
                NetworkHandler.INSTANCE.sendToServer(new C2SDoubleJumpPacket());
                canDoubleJump = false;
            }
        }
        ClientSoundHandler.tickScissorsLoiter(player);
        wasJumpKeyDown = jumpKeyDown;
    }
}
