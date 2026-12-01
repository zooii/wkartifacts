package com.zooi.wkartifacts.client;
import com.zooi.wkartifacts.WKArtifacts;
import com.zooi.wkartifacts.block.PCRPortalBlock;
import com.zooi.wkartifacts.block.PortalPeriphery;
import com.zooi.wkartifacts.item.ScissorsItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
@Mod.EventBusSubscriber(modid = WKArtifacts.MOD_ID, value = Dist.CLIENT)
public class ClientSoundHandler {
    private static LoopSoundInstance deltaAmbientLoop = null;
    private static LoopSoundInstance rhoAmbientLoop = null;
    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            stopDeltaAmbient();
            stopRhoAmbient();
            return;
        }
        boolean inDelta = mc.level.dimension().equals(WKArtifacts.DELTA_KEY);
        boolean inRho = mc.level.dimension().equals(WKArtifacts.RHO_KEY);
        if (inDelta) {
            if (deltaAmbientLoop == null || deltaAmbientLoop.isStopped()) {
                deltaAmbientLoop = new LoopSoundInstance(WKArtifacts.PERIPHERY_DELTA_LOOP.get(),0.5F,1.0F);
                mc.getSoundManager().play(deltaAmbientLoop);
            }
        } else {
            stopDeltaAmbient();
        }
        if (inRho) {
            if (rhoAmbientLoop == null || rhoAmbientLoop.isStopped()) {
                rhoAmbientLoop = new LoopSoundInstance(WKArtifacts.PERIPHERY_RHO_LOOP.get(), 0.5F, 1.0F);
                mc.getSoundManager().play(rhoAmbientLoop);
            }
        } else {
            stopRhoAmbient();
        }
    }
    public static void stopDeltaAmbient() {
        if (deltaAmbientLoop != null && !deltaAmbientLoop.isStopped()) {
            Minecraft.getInstance().getSoundManager().stop(deltaAmbientLoop);
            deltaAmbientLoop = null;
        }
    }
    public static void stopRhoAmbient() {
        if (rhoAmbientLoop != null && !rhoAmbientLoop.isStopped()) {
             Minecraft.getInstance().getSoundManager().stop(rhoAmbientLoop);
             rhoAmbientLoop = null;
        }
    }
    @SubscribeEvent
    public static void onPlaySound(PlaySoundEvent event) {
        SoundInstance sound = event.getSound();
        if (sound == null || sound.getSource() != SoundSource.MUSIC) {return;}
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {return;}
        ResourceKey<Level> dimension = mc.level.dimension();
        if (dimension.equals(WKArtifacts.DELTA_KEY) || dimension.equals(WKArtifacts.RHO_KEY) || dimension.equals(WKArtifacts.THETA_KEY)) {
            event.setResult(null);
        }
    }
    public static void playPortalLoop(BlockEntity blockEntity) {
        if (blockEntity.getLevel() == null) return;
        boolean isMonolith = (blockEntity.getBlockState().hasProperty(PCRPortalBlock.PERIPHERY) && blockEntity.getBlockState().getValue(PCRPortalBlock.PERIPHERY) == PortalPeriphery.RHO);
        var sound = isMonolith ? WKArtifacts.PCR_MONOLITH_PORTAL_LOOP.get() : WKArtifacts.PCR_PORTAL_LOOP.get();
        Minecraft.getInstance().getSoundManager().play(new LoopSoundInstance(blockEntity,sound,SoundSource.BLOCKS,0.7F,1.0F));
    }
    public static void playTranslocatorLoop(Player player, Item item) {
        Minecraft.getInstance().getSoundManager().play(
                new LoopSoundInstance(player, item, WKArtifacts.TRANSLOCATOR_LOOP.get(), 0.8F, 1.0F)
        );
    }
    public static void playBlinkEyeLoop(Player player, Item item) {
        Minecraft.getInstance().getSoundManager().play(
                new LoopSoundInstance(player, item, WKArtifacts.BLINK_EYE_LOOP.get(), 0.8F, 1.0F)
        );
    }
    public static void playTimepieceLoop(Player player, Item item) {
        Minecraft.getInstance().getSoundManager().play(
                new LoopSoundInstance(player, item, WKArtifacts.TIMEPIECE_ACTIVE_LOOP.get(), 0.4F, 1.0F)
        );
    }
    public static void playGloveLoop(Player player) {
        Minecraft.getInstance().getSoundManager().play(
                new LoopSoundInstance(player, WKArtifacts.GLOVE_ACTIVATE.get(), SoundSource.PLAYERS, 1.0F, 1.0F, false)
        );
    }
    public static void stopGloveLoop() {
        Minecraft.getInstance().getSoundManager().stop(WKArtifacts.GLOVE_ACTIVATE.get().getLocation(), SoundSource.PLAYERS);
    }
    public static void playRemoteLoop(Player player, Item item) {
        Minecraft.getInstance().getSoundManager().play(
                new LoopSoundInstance(player, item, WKArtifacts.REMOTE_ACTIVE_LOOP.get(), 0.6F, 1.0F)
        );
    }
    public static void playRapierLoop(Player player, Item item) {
        Minecraft.getInstance().getSoundManager().play(
                new LoopSoundInstance(player, item, WKArtifacts.RAPIER_CHARGE_LOOP.get(), 0.6F, 1.0F)
        );
    }
    public static void playRebarCallbackLoop(Entity entity) {
        Minecraft.getInstance().getSoundManager().play(
                new LoopSoundInstance(entity, WKArtifacts.REBAR_CALLBACK_LOOP.get(), SoundSource.NEUTRAL, 1.0F, 1.0F, true)
        );
    }
    public static void playRemoteNodeLoop(Entity entity) {
        Minecraft.getInstance().getSoundManager().play(
                new LoopSoundInstance(entity, WKArtifacts.REMOTE_NODE_LOOP.get(), SoundSource.BLOCKS, 0.7F, 1.0F, true)
        );
    }
    public static void playTetherStrainLoop(Player player) {
        if (TetherStrainSound.isRunning()) return;
        Minecraft.getInstance().getSoundManager().play(new TetherStrainSound(player));
    }
    public static void playScissorsFlyingLoop(Entity entity) {
        Minecraft.getInstance().getSoundManager().play(
                new LoopSoundInstance(entity, WKArtifacts.SCISSORS_FLYING_LOOP.get(), SoundSource.NEUTRAL, 1.0F, 1.0F, true)
        );
    }
    private static LoopSoundInstance loiterSound = null;
    public static void tickScissorsLoiter(Player player) {
        boolean awake = false;
        for (ItemStack s : player.getInventory().items) {
            if (s.getItem() instanceof ScissorsItem && ScissorsItem.isAwake(s)) { awake = true; break; }
        }
        if (!awake) {
            for (ItemStack s : player.getInventory().offhand) {
                if (s.getItem() instanceof ScissorsItem && ScissorsItem.isAwake(s)) { awake = true; break; }
            }
        }
        SoundManager sounds = Minecraft.getInstance().getSoundManager();
        if (awake && player.getInventory().getSelected().getItem() instanceof ScissorsItem) {
            if (loiterSound == null || !sounds.isActive(loiterSound)) {
                loiterSound = new LoopSoundInstance(player, WKArtifacts.SCISSORS_LOITERING_LOOP.get(), SoundSource.PLAYERS, 0.02F, 1.0F, true);
                sounds.play(loiterSound);
            }
        } else if (loiterSound != null) {
            sounds.stop(loiterSound);
            loiterSound = null;
        }
    }
    public static boolean isJumpKeyDown() {
        return Minecraft.getInstance().options.keyJump.isDown();
    }
}