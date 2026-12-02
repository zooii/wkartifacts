package com.zooi.wkartifacts.entity;
import com.zooi.wkartifacts.WKArtifacts;
import com.zooi.wkartifacts.item.RebarSpearItem;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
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
import org.jetbrains.annotations.NotNull;
import java.util.HashSet;
import java.util.Set;
public class SpearEntity extends AbstractArrow implements ItemSupplier {
    private static final EntityDataAccessor<ItemStack> DATA_ITEM_STACK = SynchedEntityData.defineId(SpearEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<Boolean> DATA_IS_RETURNING = SynchedEntityData.defineId(SpearEntity.class, EntityDataSerializers.BOOLEAN);
    private final Set<Integer> hitIds = new HashSet<>();
    private boolean loopSoundStarted = false;
    public SpearEntity(EntityType<? extends SpearEntity> type, Level level) {
        super(type, level);
    }
    public SpearEntity(Level level, LivingEntity owner, ItemStack stack) {
        super(WKArtifacts.SPEAR_ENTITY.get(), owner, level);
        this.setSpearItem(stack);
    }
    public static void applyRecoil(Player player, float strength) {
        if (player.isCrouching()) {
            strength *= 0.2F;
        }
        Vec3 look = player.getLookAngle();
        double pushX = -look.x * strength;
        double pushZ = -look.z * strength;
        double pushY;
        if (look.y < -0.2f) {
            pushY = Math.abs(look.y) * strength * 0.6f;
        } else if (look.y > 0.2f) {
            pushY = -0.15f * (player.isCrouching() ? 0.2f : 1.0f);
        } else {
            pushY = 0.1f * (player.isCrouching() ? 0.0f : 1.0f);
        }
        player.push(pushX, pushY, pushZ);
        player.hurtMarked = true;
    }
    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_ITEM_STACK, new ItemStack(WKArtifacts.REBAR_SPEAR.get()));
        this.entityData.define(DATA_IS_RETURNING, false);
    }
    public void setSpearItem(ItemStack stack) {
        if (!stack.isEmpty()) {
            this.entityData.set(DATA_ITEM_STACK, stack.copy());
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
    public boolean isReturning() {
        return this.entityData.get(DATA_IS_RETURNING);
    }
    public void setReturning(boolean returning) {
        this.entityData.set(DATA_IS_RETURNING, returning);
    }
    @Override
    public void playerTouch(@NotNull Player player) {
        if (this.isReturning()) {
            return;
        }
        super.playerTouch(player);
    }
    @Override
    public void addAdditionalSaveData(@NotNull CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.put("SpearItem", getItem().save(new CompoundTag()));
        tag.putBoolean("IsReturning", isReturning());
    }
    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("SpearItem", 10)) {
            setSpearItem(ItemStack.of(tag.getCompound("SpearItem")));
        }
        if (tag.contains("IsReturning")) {
            setReturning(tag.getBoolean("IsReturning"));
        }
    }
    @Override
    protected float getWaterInertia() {
        return 0.99F;
    }
    @Override
    public void tick() {
        super.tick();
        boolean returning = isReturning();
        this.setNoGravity(true);
        if (this.level() instanceof net.minecraft.server.level.ServerLevel serverLevel && !this.inGround) {
            Vec3 prevPos = new Vec3(this.xo, this.yo, this.zo);
            Vec3 currPos = this.position();
            Vec3 displacement = currPos.subtract(prevPos);

            if (displacement.lengthSqr() > 0.01f) {
                // Optional: keep the center streak along the spear shaft
                serverLevel.sendParticles(
                        WKArtifacts.RHO_LINE_PARTICLE.get(),
                        prevPos.x, prevPos.y, prevPos.z,
                        0,
                        displacement.x, displacement.y, displacement.z,
                        1.0f
                );

                // 4 rotating cross points trailing behind the spear
                spawnRotatingCrossTrail(serverLevel, prevPos, currPos, displacement.normalize());
            }
        }
        Vec3 motion = this.getDeltaMovement();
        if (motion.lengthSqr() > 0.001D) {
            double horizontalDist = motion.horizontalDistance();
            float targetYaw = (float) (Mth.atan2(motion.x, motion.z) * (180.0f / Math.PI));
            float targetPitch = (float) (Mth.atan2(motion.y, horizontalDist) * (180.0f / Math.PI));
            this.setYRot(targetYaw);
            this.setXRot(targetPitch);
        }
        if (!this.level().isClientSide) {
            if (!returning && !this.inGround) {
                if (this.isInWater() && motion.lengthSqr() < 0.1f) {
                    this.startReturning();
                }
            }
            if (this.getOwner() instanceof Player player) {
                if (player.isDeadOrDying()) {
                    this.setDeltaMovement(Vec3.ZERO);
                    return;
                }
                if (player.level() != this.level()) {return;}
                double distanceFromOwner = this.position().distanceTo(player.position());
                if (!returning && distanceFromOwner > 120.0f) {
                    this.startReturning();
                }
                if (this.inGround && !returning && this.inGroundTime >= 100) {
                    this.startReturning();
                }
            }
            if (returning) {
                if (this.getOwner() instanceof Player player) {
                    if (player.isDeadOrDying() || player.level() != this.level()) {return;}
                    this.inGround = false;
                    if (!this.level().noCollision(this.getBoundingBox())) {
                        Vec3 pushOutDir = player.getEyePosition().subtract(this.position()).normalize().scale(0.4f);
                        this.setPos(this.getX() + pushOutDir.x, this.getY() + pushOutDir.y, this.getZ() + pushOutDir.z);
                    }
                    Vec3 vectorToPlayer = player.getEyePosition().subtract(this.position());
                    double distance = vectorToPlayer.length();
                    net.minecraft.world.phys.AABB sweep = this.getBoundingBox().expandTowards(this.getDeltaMovement()).inflate(0.35);
                    for (LivingEntity e : this.level().getEntitiesOfClass(LivingEntity.class, sweep,
                            x -> x != player && x.isAlive() && !hitIds.contains(x.getId()))) {
                        applySpearHit(e, player);
                    }
                    if (distance < 2.0f) {
                        applyRecoil(player, 3.0F);
                        player.getPersistentData().putInt("WKA_NFTicks", 15);
                        if (!player.getInventory().add(this.getPickupItem())) {
                            player.drop(this.getPickupItem(), false);
                        }
                        this.level().playSound(null,player,WKArtifacts.REBAR_CATCH.get(),SoundSource.NEUTRAL,1.0F,1.0F);
                        this.discard();
                    } else {
                        double speed = 1.75f;
                        Vec3 targetDirection = vectorToPlayer.normalize();
                        Vec3 currentVel = this.getDeltaMovement();
                        Vec3 newVel;
                        if (currentVel.lengthSqr() < 0.05f) {
                            newVel = targetDirection.scale(speed);
                        } else {
                            Vec3 blended = currentVel.normalize().add(targetDirection.scale(0.45f)).normalize();
                            newVel = blended.scale(speed);
                        }
                        this.setDeltaMovement(newVel);
                        this.hasImpulse = true;
                    }
                }
            }
        } else {
            if (returning && !this.loopSoundStarted) {
                this.loopSoundStarted = true;
                net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(
                        net.minecraftforge.api.distmarker.Dist.CLIENT,
                        () -> () -> com.zooi.wkartifacts.client.ClientSoundHandler.playRebarCallbackLoop(this)
                );
            }
        }
    }
    private void spawnRotatingCrossTrail(net.minecraft.server.level.ServerLevel level, Vec3 prevPos, Vec3 currPos, Vec3 forward) {
        // Build perpendicular right & up axes around the spear's flight direction
        Vec3 worldUp = Math.abs(forward.y) > 0.95f ? new Vec3(1.0f, 0.0f, 0.0f) : new Vec3(0.0f, 1.0f, 0.0f);
        Vec3 right = forward.cross(worldUp).normalize();
        Vec3 up = right.cross(forward).normalize();
        double radius = 0.42f;     // Cross arm distance from the spear shaft
        double spinSpeed = 0.35f;  // Radians rotated per tick
        double prevBaseAngle = (this.tickCount - 1) * spinSpeed;
        double currBaseAngle = this.tickCount * spinSpeed;
        for (int i = 0; i < 8; i++) {
            double armOffset = i * (Math.PI / 4.0f); // 90 degrees apart (+)
            // Where this cross point was last tick
            double prevAngle = prevBaseAngle + armOffset;
            Vec3 prevPoint = prevPos
                    .add(right.scale(Math.cos(prevAngle) * radius))
                    .add(up.scale(Math.sin(prevAngle) * radius));
            // Where this cross point is now
            double currAngle = currBaseAngle + armOffset;
            Vec3 currPoint = currPos
                    .add(right.scale(Math.cos(currAngle) * radius))
                    .add(up.scale(Math.sin(currAngle) * radius));

            Vec3 trail = currPoint.subtract(prevPoint);
            level.sendParticles(WKArtifacts.RHO_LINE_PARTICLE.get(),prevPoint.x, prevPoint.y, prevPoint.z,0,trail.x, trail.y, trail.z,1.0f);
        }
    }
    @Override
    protected void onHitBlock(@NotNull BlockHitResult result) {
        if (isReturning()) {
            if (!this.level().isClientSide) {
                Vec3 motion = this.getDeltaMovement();
                Vec3 normal = Vec3.atLowerCornerOf(result.getDirection().getNormal());
                double dot = motion.dot(normal);
                Vec3 bounceMotion = motion.subtract(normal.scale(2.0f * dot)).scale(0.85f);
                if (bounceMotion.lengthSqr() < 0.2f) {
                    bounceMotion = normal.scale(0.6f);
                }
                Vec3 hitPos = result.getLocation().add(normal.scale(0.15f));
                this.setPos(hitPos.x, hitPos.y, hitPos.z);
                this.setDeltaMovement(bounceMotion);
                this.inGround = false;
                this.hasImpulse = true;
                this.level().playSound(
                        null,
                        this.getX(),
                        this.getY(),
                        this.getZ(),
                        WKArtifacts.REBAR_RICOCHET.get(),
                        SoundSource.NEUTRAL,
                        1.0F,
                        1.2F
                );
            }
            return;
        }
        super.onHitBlock(result);
    }
    @Override
    protected @NotNull SoundEvent getDefaultHitGroundSoundEvent() {
        return WKArtifacts.REBAR_IMPACT.get();
    }
    @Override
    protected void onHitEntity(@NotNull EntityHitResult result) {
        if (this.level().isClientSide) {return;}
        if (!(result.getEntity() instanceof LivingEntity victim)) {return;}
        Entity owner = this.getOwner();
        if (victim == owner || hitIds.contains(victim.getId())) {return;}

        this.inGround = false;
        applySpearHit(victim, owner);
    }
    private void applySpearHit(LivingEntity victim, Entity owner) {
        hitIds.add(victim.getId());
        int heat = RebarSpearItem.getHeat(this.getItem());
        float damage = (isReturning() ? 10.0F : 16.0F) + (heat / 15.0F);
        victim.hurt(this.damageSources().arrow(this, owner), damage);
        ItemStack spearStack = this.getItem().copy();
        RebarSpearItem.addHeat(spearStack, -5);
        this.setSpearItem(spearStack);
        this.level().playSound(
                null,
                this.getX(),
                this.getY(),
                this.getZ(),
                WKArtifacts.REBAR_RICOCHET.get(),
                SoundSource.NEUTRAL,
                1.2F,
                1.0F
        );
    }
    public void startReturning() {
        if (!isReturning()) {
            setReturning(true);
            this.hitIds.clear();
            this.inGround = false;
            this.setDeltaMovement(Vec3.ZERO);
            this.hasImpulse = true;
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(), WKArtifacts.REBAR_CATCH.get(), SoundSource.NEUTRAL, 0.5F, 1.0F);
        }
    }
    @Override
    protected boolean canHitEntity(@NotNull Entity e) {
        return !hitIds.contains(e.getId()) && super.canHitEntity(e);
    }
    public boolean isEmbedded() {
        return this.inGround;
    }
}