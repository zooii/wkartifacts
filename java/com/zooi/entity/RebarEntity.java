package com.zooi.wkartifacts.entity;
import com.zooi.wkartifacts.WKArtifacts;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import org.jetbrains.annotations.NotNull;

public class RebarEntity extends AbstractArrow implements ItemSupplier {
    private static final EntityDataAccessor<ItemStack> DATA_ITEM_STACK =
            SynchedEntityData.defineId(RebarEntity.class, EntityDataSerializers.ITEM_STACK);
    public RebarEntity(EntityType<? extends RebarEntity> type, Level level) {
        super(type, level);
        this.setBaseDamage(4.0D);
    }
    public RebarEntity(Level level, LivingEntity owner, ItemStack stack) {
        super(WKArtifacts.REBAR_ENTITY.get(), owner, level);
        this.setRebarItem(stack);
        this.pickup = Pickup.ALLOWED;
        this.setBaseDamage(4.0D);

    }
    public static void applyRecoil(Player player, float strength) {
        if (player.isCrouching()) {
            strength *= 0.2F;
        }
        Vec3 look = player.getLookAngle();
        double pushX = -look.x * strength;
        double pushZ = -look.z * strength;
        double pushY;
        if (look.y < -0.2D) {
            pushY = Math.abs(look.y) * strength * 0.6D;
        } else if (look.y > 0.2D) {
            pushY = -0.15D * (player.isCrouching() ? 0.2D : 1.0D);
        } else {
            pushY = 0.1D * (player.isCrouching() ? 0.0D : 1.0D);
        }
        player.push(pushX, pushY, pushZ);
        player.hurtMarked = true;
    }
    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_ITEM_STACK, new ItemStack(WKArtifacts.REBAR.get()));
    }
    public void setRebarItem(ItemStack stack) {
        if (!stack.isEmpty()) {
            this.entityData.set(DATA_ITEM_STACK, stack.copyWithCount(1));
        }
    }
    @Override
    public @NotNull ItemStack getItem() {
        return this.entityData.get(DATA_ITEM_STACK);
    }
    @Override
    protected @NotNull ItemStack getPickupItem() {
        return getItem().copy();
    }
    @Override
    public void addAdditionalSaveData(@NotNull CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.put("RebarItem", getItem().save(new CompoundTag()));
    }
    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("RebarItem", 10)) {
            setRebarItem(ItemStack.of(tag.getCompound("RebarItem")));
        }
    }
    @Override
    public void tick() {
        super.tick();
        this.setNoGravity(true);
        Vec3 motion = this.getDeltaMovement();
        if (motion.lengthSqr() > 0.001D) {
            double horizontalDist = motion.horizontalDistance();
            this.setYRot((float) (Mth.atan2(motion.x, motion.z) * (180.0D / Math.PI)));
            this.setXRot((float) (Mth.atan2(motion.y, horizontalDist) * (180.0D / Math.PI)));
        }
    }
    @Override
    protected void onHitBlock(@NotNull BlockHitResult result) {
        super.onHitBlock(result);
    }
    @Override
    protected @NotNull SoundEvent getDefaultHitGroundSoundEvent() {
        return WKArtifacts.REBAR_IMPACT.get();
    }
    @Override
    protected void onHitEntity(@NotNull EntityHitResult result) {
        if (this.level().isClientSide) return;
        if (result.getEntity() instanceof LivingEntity victim) {
            victim.hurt(this.damageSources().arrow(this, this.getOwner()), 8.0F);

            this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                    WKArtifacts.REBAR_RICOCHET.get(), SoundSource.NEUTRAL, 1.0F, 1.2F);
            this.discard();
        }
    }

    @Override
    public @NotNull Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
