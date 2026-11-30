package com.zooi.wkartifacts.entity;

import com.zooi.wkartifacts.WKArtifacts;
import com.zooi.wkartifacts.artifact.ArtifactFx;
import com.zooi.wkartifacts.item.ScissorsItem;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import java.util.HashSet;
import java.util.Set;

public class ScissorsEntity extends AbstractArrow implements ItemSupplier {

    // ======================= TUNING =======================
    private static final int MAX_OUT_TICKS = 12;           // how long it flies out (about 24 blocks)
    private static final double MAX_RANGE = 45.0;
    private static final float STEER = 0.35f;              // how strongly it bends toward your crosshair (0 = straight line)
    private static final double STEER_DISTANCE = 40.0;
    private static final double RETURN_SPEED = 1.5;
    private static final double PHANTOM_RETURN_SPEED = 1.9;
    private static final double CATCH_DISTANCE = 1.8;
    private static final int MAX_RETURN_TICKS = 160;
    private static final float THROW_DAMAGE = 9.0f;
    private static final float PHANTOM_THROW_DAMAGE = 14.0f;
    private static final float RETURN_DAMAGE_MULT = 0.7f;  // damage on the way back
    private static final float CATCH_RECOIL = 1.2f;
    private static final float PHANTOM_CATCH_RECOIL = 2.0f;
    // ======================================================

    private static final EntityDataAccessor<ItemStack> DATA_ITEM_STACK =
            SynchedEntityData.defineId(ScissorsEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<Boolean> DATA_IS_RETURNING =
            SynchedEntityData.defineId(ScissorsEntity.class, EntityDataSerializers.BOOLEAN);

    private final Set<Integer> hitIds = new HashSet<>();
    private int outTicks = 0;
    private int returnTicks = 0;
    private boolean loopSoundStarted = false;
    public ScissorsEntity(EntityType<? extends ScissorsEntity> type, Level level) {
        super(type, level);
        this.pickup = Pickup.DISALLOWED;
    }

    public ScissorsEntity(Level level, LivingEntity owner, ItemStack stack) {
        super(WKArtifacts.SCISSORS_ENTITY.get(), owner, level);
        this.pickup = Pickup.DISALLOWED;
        this.setScissorsItem(stack);
    }

    // ------------------------------------------------------------------ data

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_ITEM_STACK, new ItemStack(WKArtifacts.SCISSORS.get()));
        this.entityData.define(DATA_IS_RETURNING, false);
    }

    public void setScissorsItem(ItemStack stack) {
        if (!stack.isEmpty()) this.entityData.set(DATA_ITEM_STACK, stack.copy());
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

    @Override
    public void addAdditionalSaveData(@NotNull CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.put("ScissorsItem", getItem().save(new CompoundTag()));
        tag.putBoolean("IsReturning", isReturning());
    }

    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("ScissorsItem", 10)) setScissorsItem(ItemStack.of(tag.getCompound("ScissorsItem")));
        if (tag.contains("IsReturning")) this.entityData.set(DATA_IS_RETURNING, tag.getBoolean("IsReturning"));
    }

    @Override
    protected float getWaterInertia() {
        return 0.99F;
    }

    @Override
    public void playerTouch(@NotNull Player player) {
        // never picked up by touching: it comes back by itself
    }

    // Never hit the same entity twice in one pass
    @Override
    protected boolean canHitEntity(@NotNull Entity e) {
        return !hitIds.contains(e.getId()) && super.canHitEntity(e);
    }

    // ------------------------------------------------------------------ tick

    @Override
    public void tick() {
        super.tick();
        this.setNoGravity(true);
        this.inGround = false;

        Vec3 prev = new Vec3(this.xo, this.yo, this.zo);
        Vec3 curr = this.position();

        if (this.level() instanceof ServerLevel sl) {
            trail(sl, prev, curr);
        }
        // face along the direction of travel (the renderer uses this)
        Vec3 motion = this.getDeltaMovement();
        if (motion.lengthSqr() > 0.001D) {
            this.setYRot((float) (Mth.atan2(motion.x, motion.z) * (180.0D / Math.PI)));
            this.setXRot((float) (Mth.atan2(motion.y, motion.horizontalDistance()) * (180.0D / Math.PI)));
        }
        if (this.level().isClientSide) {
            // every client that can see the scissors hears the flying loop, from first tick until they're caught
            if (!loopSoundStarted) {
                loopSoundStarted = true;
                net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(
                        net.minecraftforge.api.distmarker.Dist.CLIENT,
                        () -> () -> com.zooi.wkartifacts.client.ClientSoundHandler.playScissorsFlyingLoop(this)
                );
            }
            return;
        }
        outTicks++;
        if (!(this.getOwner() instanceof Player player) || !player.isAlive() || player.level() != this.level()) {
            // the owner is gone: don't lose the scissors
            if (outTicks > 40) {
                this.spawnAtLocation(getItem().copy());
                this.discard();
            } else {
                this.setDeltaMovement(this.getDeltaMovement().scale(0.9D));
            }
            return;
        }
        if (!isReturning()) {
            steer(player);
            if (outTicks >= MAX_OUT_TICKS || this.position().distanceTo(player.position()) > MAX_RANGE) {
                startReturning();
            }
        } else {
            returnToOwner(player);
        }
    }

    // Bends the flight toward where the owner is looking ("follows the cursor")
    private void steer(Player player) {
        Vec3 target = player.getEyePosition().add(player.getLookAngle().scale(STEER_DISTANCE));
        Vec3 want = target.subtract(this.position());
        if (want.lengthSqr() < 1.0E-4) return;
        Vec3 v = this.getDeltaMovement();
        double speed = v.length();
        if (speed < 1.0E-4) return;
        this.setDeltaMovement(v.normalize().add(want.normalize().scale(STEER)).normalize().scale(speed));
        this.hasImpulse = true;
    }

    private void returnToOwner(Player player) {
        this.setNoPhysics(true); // passes through blocks on the way back
        this.inGround = false;
        returnTicks++;

        // damage anything along the return path
        AABB sweep = this.getBoundingBox().expandTowards(this.getDeltaMovement()).inflate(0.35);
        for (LivingEntity e : this.level().getEntitiesOfClass(LivingEntity.class, sweep,
                x -> x != player && x.isAlive() && !hitIds.contains(x.getId()))) {
            damage(e, player);
        }

        Vec3 to = player.getEyePosition().subtract(this.position());
        double dist = to.length();
        if (dist < CATCH_DISTANCE || returnTicks > MAX_RETURN_TICKS) {
            catchIt(player);
            return;
        }

        double speed = ScissorsItem.isPhantom(getItem()) ? PHANTOM_RETURN_SPEED : RETURN_SPEED;
        Vec3 dir = to.scale(1.0 / dist);
        Vec3 cur = this.getDeltaMovement();
        Vec3 nv = cur.lengthSqr() < 0.05D ? dir.scale(speed) : cur.normalize().add(dir.scale(0.5D)).normalize().scale(speed);
        this.setDeltaMovement(nv);
        this.hasImpulse = true;
    }

    private void catchIt(Player player) {
        float recoil = ScissorsItem.isPhantom(getItem()) ? PHANTOM_CATCH_RECOIL : CATCH_RECOIL;
        SpearEntity.applyRecoil(player, recoil);
        player.getPersistentData().putInt("WKA_NFTicks", 15);

        ItemStack back = getItem().copy();
        if (!player.getInventory().add(back)) player.drop(back, false);

        this.level().playSound(null, player.getX(), player.getY(), player.getZ(), WKArtifacts.SCISSORS_RETURN_CATCH.get(), SoundSource.PLAYERS, 1.0f, 1.0f);
        if (this.level() instanceof ServerLevel sl) {
            ArtifactFx.stars(sl, player.getEyePosition(), 8, 0.2);
        }
        this.discard();
    }

    public void startReturning() {
        if (isReturning()) return;
        this.entityData.set(DATA_IS_RETURNING, true);
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(), WKArtifacts.SCISSORS_RETURNING.get(), SoundSource.PLAYERS, 1.0f, 1.0f);
        this.hitIds.clear(); // it may hit things again on the way back
        this.inGround = false;
        this.setDeltaMovement(Vec3.ZERO);
        this.hasImpulse = true;
    }

    // ------------------------------------------------------------------ hits

    @Override
    protected void onHitEntity(@NotNull EntityHitResult result) {
        if (this.level().isClientSide) return;
        if (!(result.getEntity() instanceof LivingEntity victim)) return;
        Entity owner = this.getOwner();
        if (victim == owner) return;
        damage(victim, owner);
        this.setDeltaMovement(this.getDeltaMovement().scale(0.94D)); // loses a little speed per enemy
    }

    @Override
    protected void onHitBlock(@NotNull BlockHitResult result) {
        // outbound: hitting a wall turns it around instead of sticking in
        if (!this.level().isClientSide && !isReturning()) {
            ArtifactFx.play(this.level(), this.getX(), this.getY(), this.getZ(), ArtifactFx.hit(), 0.8f, 1.3f);
            startReturning();
        }
    }

    private void damage(LivingEntity victim, Entity owner) {
        hitIds.add(victim.getId());
        ItemStack s = getItem();
        boolean phantom = ScissorsItem.isPhantom(s);
        float dmg = (phantom ? PHANTOM_THROW_DAMAGE : THROW_DAMAGE) * (isReturning() ? RETURN_DAMAGE_MULT : 1.0f);

        if (victim.hurt(this.damageSources().arrow(this, owner), dmg)) {
            ArtifactFx.play(this.level(), victim.getX(), victim.getY(), victim.getZ(), ArtifactFx.hit(), 1.0f, 1.0f);
            if (this.level() instanceof ServerLevel sl) {
                ArtifactFx.stars(sl, victim.getBoundingBox().getCenter(), 6, 0.25);
            }
            if (victim.getHealth() <= 0.0f) {
                ItemStack c = s.copy();
                if (ScissorsItem.addKill(c) && owner instanceof ServerPlayer sp) ScissorsItem.wake(sp);
                setScissorsItem(c);
            }
        }
    }

    // ------------------------------------------------------------------ visuals

    // A glowing line plus a scatter of colorful stars behind it
    private void trail(ServerLevel sl, Vec3 prev, Vec3 curr) {
        Vec3 d = curr.subtract(prev);
        if (d.lengthSqr() < 0.01D) return;
        ArtifactFx.deltaLine(sl, prev, curr);
        for (int i = 0; i < 3; i++) {
            Vec3 p = prev.add(d.scale(sl.random.nextDouble()))
                    .add((sl.random.nextDouble() - 0.5) * 0.3, (sl.random.nextDouble() - 0.5) * 0.3, (sl.random.nextDouble() - 0.5) * 0.3);
            sl.sendParticles(WKArtifacts.STAR_PARTICLE.get(), p.x, p.y, p.z, 0,
                    (sl.random.nextDouble() - 0.5) * 0.06, (sl.random.nextDouble() - 0.5) * 0.06, (sl.random.nextDouble() - 0.5) * 0.06, 1.0);
        }
    }
}