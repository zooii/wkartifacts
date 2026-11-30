package com.zooi.wkartifacts.entity;
import com.zooi.wkartifacts.WKArtifacts;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.jetbrains.annotations.NotNull;
import org.joml.Vector3f;
import java.util.List;
import java.util.UUID;
public class RemoteNodeEntity extends Entity {
    private static final EntityDataAccessor<Integer> AGE = SynchedEntityData.defineId(RemoteNodeEntity.class, EntityDataSerializers.INT);
    private boolean particleSpawned = false;
    public static final int MAX_LIFETIME = 600;
    public static final double BOOST_POWER = 1.5D;
    public static final double MAX_SPEED_CAP = 6.0D;
    private UUID ownerUUID;
    private boolean soundStarted = false;
    public RemoteNodeEntity(EntityType<?> entityType, Level level) {
        super(entityType, level);
        this.noPhysics = true;
    }
    public int getNodeAge() { return this.entityData.get(AGE); }
    public RemoteNodeEntity(Level level, double x, double y, double z, Player owner) {
        this(WKArtifacts.REMOTE_NODE_ENTITY.get(), level);
        this.setPos(x, y, z);
        if (owner != null) {
            this.ownerUUID = owner.getUUID();
        }
    }
    @Override
    protected void defineSynchedData() {
        this.entityData.define(AGE, 0);
    }
    @Override
    public void tick() {
        super.tick();
        int age = this.entityData.get(AGE) + 1;
        this.entityData.set(AGE, age);
        if (this.level().isClientSide) {
            if (!this.soundStarted) {
                net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(
                        net.minecraftforge.api.distmarker.Dist.CLIENT,
                        () -> () -> com.zooi.wkartifacts.client.ClientSoundHandler.playRemoteNodeLoop(this)
                );
                this.soundStarted = true;
            }
            if (!particleSpawned) {
                particleSpawned = true;
                net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                        () -> () -> com.zooi.wkartifacts.particle.RemoteNodeParticle.spawnFor(this));
            }
        }
        if (age >= MAX_LIFETIME) {
            if (!this.level().isClientSide) {
                this.discard();
            }
            return;
        }
        checkEntityInteraction();
    }

    private void checkEntityInteraction() {
        if (this.level().isClientSide) return;
        AABB searchBox = this.getBoundingBox().inflate(1.2D);
        List<LivingEntity> nearbyEntities = this.level().getEntitiesOfClass(LivingEntity.class, searchBox);
        for (LivingEntity target : nearbyEntities) {
            Vec3 boostDirection;
            if (target instanceof Player player) {
                boostDirection = player.getLookAngle();
            } else {
                Vec3 currentVel = target.getDeltaMovement();
                if (currentVel.lengthSqr() > 0.01D) {
                    boostDirection = currentVel.normalize();
                } else {
                    boostDirection = target.position().subtract(this.position()).normalize();
                }
            }
            double currentSpeed = target.getDeltaMovement().length();
            double nextSpeed;
            if (currentSpeed > 0.5D) {
                nextSpeed = Math.pow(currentSpeed, 1.35D) + 0.5D;
            } else {
                nextSpeed = BOOST_POWER;
            }
            nextSpeed = Math.min(nextSpeed, MAX_SPEED_CAP);
            Vec3 boostVec = boostDirection.scale(nextSpeed);
            target.setDeltaMovement(boostVec);
            if (target instanceof Player) {
                target.getPersistentData().putInt("WKA_NFTicks", (int) (30 * boostVec.length()));
            }
            target.fallDistance = 0.0F;
            target.hurtMarked = true;
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                    WKArtifacts.REMOTE_ACTIVATE.get(), SoundSource.PLAYERS, 1.0F, 1.4F);
            if (target instanceof Player) {
                this.discard();
            } else {
                int currentAge = this.entityData.get(AGE);
                int penalty = MAX_LIFETIME / 4;
                if (currentAge + penalty >= MAX_LIFETIME) {
                    this.discard();
                } else {
                    this.entityData.set(AGE, currentAge + penalty);
                }
            }
            break;
        }
    }
    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.entityData.set(AGE, tag.getInt("Age"));
        if (tag.hasUUID("Owner")) {
            this.ownerUUID = tag.getUUID("Owner");
        }
    }
    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Age", this.entityData.get(AGE));
        if (this.ownerUUID != null) {
            tag.putUUID("Owner", this.ownerUUID);
        }
    }
    @Override
    public @NotNull Packet<ClientGamePacketListener> getAddEntityPacket() {
        return new ClientboundAddEntityPacket(this);
    }
}