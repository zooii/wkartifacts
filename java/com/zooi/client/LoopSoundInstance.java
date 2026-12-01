package com.zooi.wkartifacts.client;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BlockEntity;
public class LoopSoundInstance extends AbstractTickableSoundInstance {
    private final Entity entity;
    private final Item item;
    private final BlockEntity blockEntity;
    // 1. Player Item-Bound Sound (e.g., Charging/Using item loops)
    public LoopSoundInstance(Player player, Item item, SoundEvent soundEvent, float volume, float pitch) {
        super(soundEvent, SoundSource.PLAYERS, player.level().getRandom());
        this.entity = player;
        this.item = item;
        this.blockEntity = null;
        this.looping = true;
        this.delay = 0;
        this.volume = volume;
        this.pitch = pitch;
        this.x = player.getX();
        this.y = player.getY();
        this.z = player.getZ();
    }
    // 2. Generic Entity Sound (Includes looping parameter to prevent constructor clashes)
    public LoopSoundInstance(Entity entity, SoundEvent soundEvent, SoundSource source, float volume, float pitch, boolean looping) {
        super(soundEvent, source, entity.level().getRandom());
        this.entity = entity;
        this.item = null;
        this.blockEntity = null;
        this.looping = looping;
        this.delay = 0;
        this.volume = volume;
        this.pitch = pitch;
        this.x = entity.getX();
        this.y = entity.getY();
        this.z = entity.getZ();
    }
    // 3. BlockEntity Sound (e.g., Portals or Machines)
    public LoopSoundInstance(BlockEntity be, SoundEvent soundEvent, SoundSource source, float volume, float pitch) {
        super(soundEvent, source, be.getLevel() != null ? be.getLevel().getRandom() : RandomSource.create());
        this.entity = null;
        this.item = null;
        this.blockEntity = be;
        this.looping = true;
        this.delay = 0;
        this.volume = volume;
        this.pitch = pitch;
        this.x = be.getBlockPos().getX() + 0.5D;
        this.y = be.getBlockPos().getY() + 0.5D;
        this.z = be.getBlockPos().getZ() + 0.5D;
    }
    // 4. Global Dimension Ambient / Background Music Loop (Non-Positional)
    public LoopSoundInstance(SoundEvent soundEvent, float volume, float pitch) {
        super(soundEvent, SoundSource.AMBIENT, RandomSource.create());
        this.entity = null;
        this.item = null;
        this.blockEntity = null;
        this.looping = true;
        this.delay = 0;
        this.volume = volume;
        this.pitch = pitch;
        this.relative = true;
        this.attenuation = Attenuation.NONE;
        this.x = 0.0D;
        this.y = 0.0D;
        this.z = 0.0D;
    }
    @Override
    public void tick() {
        if (this.blockEntity != null) {
            if (this.blockEntity.isRemoved() || this.blockEntity.getLevel() == null) {
                this.stop();
            }
            return;
        }
        if (this.entity == null) {
            return;
        }
        if (this.entity.isRemoved() || !this.entity.isAlive()) {
            this.stop();
            return;
        }
        if (this.item != null && this.entity instanceof Player player) {
            if (!player.isUsingItem() || player.getUseItem().getItem() != this.item) {
                this.stop();
                return;
            }
        }
        this.x = this.entity.getX();
        this.y = this.entity.getY();
        this.z = this.entity.getZ();
    }
}