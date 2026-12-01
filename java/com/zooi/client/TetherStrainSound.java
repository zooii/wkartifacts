package com.zooi.wkartifacts.client;
import com.zooi.wkartifacts.WKArtifacts;
import com.zooi.wkartifacts.client.render.TetherRenderer;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
public class TetherStrainSound extends AbstractTickableSoundInstance {
    private static TetherStrainSound ACTIVE;
    private static final float START = 0.55f; // strain begins at this fraction of the rope (a bit before the line reddens... tune)
    private final Player player;
    public static boolean isRunning() {
        return ACTIVE != null && !ACTIVE.isStopped();
    }
    public TetherStrainSound(Player player) {
        super(WKArtifacts.TETHER_STRAIN_LOOP.get(), SoundSource.PLAYERS, player.level().getRandom());
        this.player = player;
        this.looping = true;
        this.delay = 0;
        this.volume = 0.0f;
        this.pitch = 1.0f;
        this.x = player.getX();
        this.y = player.getY();
        this.z = player.getZ();
        ACTIVE = this;
    }
    @Override
    public boolean canStartSilent() {
        return true; // it starts at volume 0 and fades in as the rope tightens
    }
    @Override
    public void tick() {
        if (!this.player.isAlive() || this.player.isRemoved() || !TetherRenderer.hasTether(this.player)) {
            this.stop();
            return;
        }
        float strain = Mth.clamp((TetherRenderer.ropeUsed(this.player) - START) / (1.0f - START), 0.0f, 1.0f);
        this.volume = strain * 0.9f;
        this.pitch = 0.8f + 0.5f * strain;
        this.x = this.player.getX();
        this.y = this.player.getY();
        this.z = this.player.getZ();
    }
}