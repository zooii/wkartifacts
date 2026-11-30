package com.zooi.wkartifacts.entity;
import com.zooi.wkartifacts.WKArtifacts;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import org.jetbrains.annotations.NotNull;
public class RemoteRebarEntity extends AbstractArrow {
    public RemoteRebarEntity(EntityType<? extends RemoteRebarEntity> type, Level level) {
        super(type, level);
        this.setBaseDamage(4.0D);
    }
    public RemoteRebarEntity(Level level, LivingEntity owner) {
        super(WKArtifacts.REMOTE_REBAR_ENTITY.get(), owner, level);
        this.pickup = Pickup.DISALLOWED; // Pure ability: cannot be picked up
        this.setBaseDamage(4.0D);
    }
    @Override
    protected @NotNull ItemStack getPickupItem() {
        return ItemStack.EMPTY; // No item drop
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
        if (this.level() instanceof net.minecraft.server.level.ServerLevel serverLevel) {
            Vec3 prev = new Vec3(this.xo, this.yo, this.zo);
            if (prev.distanceToSqr(this.position()) > 0.01D) {
                com.zooi.wkartifacts.artifact.ArtifactFx.line(serverLevel, WKArtifacts.WHITE_LINE_PARTICLE.get(), prev, this.position());
            }
        }
    }
    @Override
    protected void onHitBlock(@NotNull BlockHitResult result) {
        super.onHitBlock(result);
        this.discard();
    }
    @Override
    protected void onHitEntity(@NotNull EntityHitResult result) {
        if (this.level().isClientSide) return;
        if (result.getEntity() instanceof LivingEntity victim) {
            victim.hurt(this.damageSources().arrow(this, this.getOwner()), 8.0F);
            this.discard();
        }
    }
    @Override
    public @NotNull Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}