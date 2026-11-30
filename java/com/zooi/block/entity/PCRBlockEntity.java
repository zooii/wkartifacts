package com.zooi.wkartifacts.block.entity;
import com.zooi.wkartifacts.WKArtifacts;
import com.zooi.wkartifacts.block.PCRBlock;
import com.zooi.wkartifacts.block.PCRPortalBlock;
import com.zooi.wkartifacts.block.PortalPeriphery;
import com.zooi.wkartifacts.menu.PCRMenu;
import com.zooi.wkartifacts.worldgen.structure.DeltaStructureManager;
import com.zooi.wkartifacts.worldgen.structure.PCRAssembly;
import com.zooi.wkartifacts.worldgen.structure.RhoStructureManager;
import com.zooi.wkartifacts.worldgen.structure.ThetaStructureManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class PCRBlockEntity extends BlockEntity implements MenuProvider {
    public static final int CHARGE_DURATION_TICKS = 200;
    private static final double MIN_PCR_DISTANCE_SQ = 64.0D * 64.0D;
    private static final Set<PCRBlockEntity> ACTIVE_INSTANCES = ConcurrentHashMap.newKeySet();
    private static final float OPEN_AMBIENT_LEVEL = 0.35f;   // how lively the sparks and arcs stay while the rift is open (0 to 1)
    private static final float OPEN_SHOCK_RADIUS = 7.0f;     // shockwave when the rift opens (blocks from the rift)
    private static final float OPEN_SHOCK_DAMAGE = 6.0f;     // max damage, 2 per heart
    private static final float COLLAPSE_SHOCK_RADIUS = 12.0f;
    private static final float COLLAPSE_SHOCK_DAMAGE = 10.0f;
    private int cooldownTicks = 0;
    private int chargeTicks = 0;
    private boolean active = false;
    private String targetPeriphery = "DELTA";
    private BlockPos targetDestination = BlockPos.ZERO;
    private List<PCRAssembly.Problem> ghostProblems = List.of();
    private long ghostLastScan = Long.MIN_VALUE / 2;
    public static final Set<PCRBlockEntity> CLIENT_INSTANCES = ConcurrentHashMap.newKeySet();
    private long chargeStartTime = -1L; // game time when the last charge began
    private long breakdownTime = -1L;   // game time of the last collapse
    public long getChargeStartTime() {
        return chargeStartTime;
    }
    public long getBreakdownTime() {
        return breakdownTime;
    }
    public float getChargeProgress(float partialTick) {
        if (this.level == null || this.chargeTicks <= 0 || this.chargeStartTime < 0) return -1.0f;
        float p = (this.level.getGameTime() + partialTick - this.chargeStartTime) / (float) CHARGE_DURATION_TICKS;
        return Mth.clamp(p, 0.0f, 1.0f);
    }
    private void syncToClients() {
        if (this.level != null && !this.level.isClientSide()) {
            this.level.sendBlockUpdated(this.worldPosition, getBlockState(), getBlockState(), 3);
        }
    }
    public static boolean isTooCloseToAnother(Level level, BlockPos pos, @Nullable PCRBlockEntity excluding) {
        if (level.isClientSide()) return false;
        for (PCRBlockEntity other : ACTIVE_INSTANCES) {
            if (other == excluding || other.isRemoved() || other.getLevel() != level) continue;
            if (other.getBlockPos().distSqr(pos) < MIN_PCR_DISTANCE_SQ) {
                return true;
            }
        }
        return false;
    }
    @Override
    public void onLoad() {
        super.onLoad();
        if (this.level != null) {
            if (this.level.isClientSide()) {
                CLIENT_INSTANCES.add(this);
            } else {
                ACTIVE_INSTANCES.add(this);
            }
        }
    }
    @Override
    public void setRemoved() {
        super.setRemoved();
        CLIENT_INSTANCES.remove(this);
        ACTIVE_INSTANCES.remove(this);
    }
    @Override
    public CompoundTag getUpdateTag() {
        return this.saveWithoutMetadata();
    }
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
    public PCRBlockEntity(BlockPos pos, BlockState state) {
        super(WKArtifacts.PCR_BE.get(), pos, state);
        this.targetDestination = pos;
    }
    public List<PCRAssembly.Problem> getGhostProblems() { return ghostProblems;}
    public long getGhostLastScan() {
        return ghostLastScan;
    }
    public void setGhosts(List<PCRAssembly.Problem> ghosts, long time) {
        this.ghostProblems = ghosts;
        this.ghostLastScan = time;
    }
    @Override
    public AABB getRenderBoundingBox() {
        int reach = PCRAssembly.get().getReach() + 1;
        return new AABB(this.worldPosition).inflate(reach);
    }
    public void setTargetDestination(String periphery, BlockPos targetPos) {
        this.targetPeriphery = periphery;
        this.targetDestination = targetPos;
        this.setChanged();
    }
    public String getTargetPeriphery() {
        return targetPeriphery;
    }
    public BlockPos getTargetDestination() {
        return targetDestination;
    }
    public boolean isActive() {
        return this.active;
    }
    public void setActive(boolean active) {
        this.active = active;
        setChanged();
    }
    public boolean isCharging() {
        return this.chargeTicks > 0;
    }
    public int getChargeTicks() {
        return this.chargeTicks;
    }
    public void startCharging() {
        this.active = false;
        this.chargeTicks = CHARGE_DURATION_TICKS;
        this.chargeStartTime = this.level != null ? this.level.getGameTime() : -1L;
        setChanged();
        syncToClients();
    }
    protected final ContainerData dataAccess = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> isActive() ? 1 : 0;
                case 1 -> getRemainingCooldownTicks();
                case 2 -> getTargetDestination() != null ? getTargetDestination().getX() : 0;
                case 3 -> getTargetDestination() != null ? getTargetDestination().getY() : 0;
                case 4 -> getTargetDestination() != null ? getTargetDestination().getZ() : 0;
                case 5 -> getChargeTicks();
                default -> 0;
            };
        }
        @Override
        public void set(int index, int value) {}
        @Override
        public int getCount() {
            return 6;
        }
    };
    public ContainerData getDataAccess() {
        return this.dataAccess;
    }
    public void triggerBreakdownCooldown() {
        this.active = false;
        this.cooldownTicks = 36000; //30m
        setChanged();
        this.breakdownTime = this.level != null ? this.level.getGameTime() : -1L;
        syncToClients();
        if (this.level instanceof ServerLevel serverLevel) {
            serverLevel.playSound(null, PCRAssembly.get().portalPos(this.worldPosition, getBlockState().getValue(PCRBlock.FACING)), WKArtifacts.PCR_BREAKDOWN.get(), SoundSource.BLOCKS, 1.0F, 0.8F);
            BlockState state = getBlockState();
            Direction facing = state.hasProperty(PCRBlock.FACING) ? state.getValue(PCRBlock.FACING) : Direction.NORTH;
            Direction forward = facing.getOpposite();
            BlockPos centerPos = this.worldPosition.relative(forward, 1);
            double cx = centerPos.getX() + 0.5D;
            double cy = centerPos.getY() + 0.5D;
            double cz = centerPos.getZ() + 0.5D;
            serverLevel.sendParticles(ParticleTypes.EXPLOSION_EMITTER, cx, cy, cz, 1, 0.0, 0.0, 0.0, 0.0);
            serverLevel.sendParticles(ParticleTypes.LARGE_SMOKE, cx, cy, cz, 20, 0.4, 0.4, 0.4, 0.05);
            serverLevel.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, cx, cy, cz, 15, 0.3, 0.5, 0.3, 0.02);
        }
    }
    public boolean isOnCooldown() {
        return this.cooldownTicks > 0;
    }
    public int getRemainingCooldownTicks() {
        return this.cooldownTicks;
    }
    public String getFormattedCooldown() {
        int totalSeconds = this.cooldownTicks / 20;
        int hours = totalSeconds / 3600;
        int minutes = (totalSeconds % 3600) / 60;
        int seconds = totalSeconds % 60;
        return String.format("%02dh %02dm %02ds", hours, minutes, seconds);
    }
    public static void serverTick(Level level, BlockPos pos, BlockState state, PCRBlockEntity be) {
        if (be.chargeTicks > 0) {
            be.chargeTicks--;
            be.setChanged();
            if (level instanceof ServerLevel chargeLevel) {
                be.chargeServerEffects(chargeLevel);
            }
            if (be.chargeTicks == 0 && level instanceof ServerLevel serverLevel) {
                be.openPortal(serverLevel);
                be.syncToClients();
            }
        }
        if (be.cooldownTicks > 0) {
            be.cooldownTicks--;
            be.setChanged();
        }
    }
    private void openPortal(ServerLevel serverLevel) {
        Direction facing = getBlockState().getValue(PCRBlock.FACING);
        PCRAssembly assembly = PCRAssembly.get();
        if (!assembly.findMissing(serverLevel, this.worldPosition, facing).isEmpty()) {
            serverLevel.playSound(null, this.worldPosition, WKArtifacts.PCR_ERROR.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
            return;
        }
        PortalPeriphery periphery = PortalPeriphery.fromName(this.targetPeriphery);
        ResourceKey<Level> targetDimKey = switch (periphery) {
            case RHO -> WKArtifacts.RHO_KEY;
            case THETA -> WKArtifacts.THETA_KEY;
            default -> WKArtifacts.DELTA_KEY;
        };
        BlockPos courseOrigin = switch (periphery) {
            case RHO -> RhoStructureManager.COURSE_ORIGIN;
            case THETA -> ThetaStructureManager.COURSE_ORIGIN;
            default -> DeltaStructureManager.COURSE_ORIGIN;
        };
        BlockPos portalPos = assembly.portalPos(this.worldPosition, facing);
        BlockState portalState = WKArtifacts.PCR_PORTAL_BLOCK.get().defaultBlockState()
                .setValue(PCRPortalBlock.FACING, facing)
                .setValue(PCRPortalBlock.PERIPHERY, periphery);
        serverLevel.setBlockAndUpdate(portalPos, portalState);
        if (serverLevel.getBlockEntity(portalPos) instanceof PCRPortalBlockEntity portalBE) {
            portalBE.setDestination(targetDimKey, courseOrigin);
            portalBE.setLinkedPortal(targetDimKey, courseOrigin);
            portalBE.setSourcePCRPos(this.worldPosition);
        }
        this.active = true;
        setChanged();
        serverLevel.playSound(null, portalPos, WKArtifacts.PCR_PORTAL.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
        structureBurst(serverLevel, 24, 70, 7);
        shockwave(serverLevel, Vec3.atCenterOf(portalPos), OPEN_SHOCK_RADIUS, OPEN_SHOCK_DAMAGE, 1.2f);
    }
    private BlockPos randomStructureBlock(RandomSource random) {
        PCRAssembly assembly = PCRAssembly.get();
        if (!assembly.isLoaded() || !getBlockState().hasProperty(PCRBlock.FACING)) return null;
        List<PCRAssembly.Requirement> reqs = assembly.requirementsFor(getBlockState().getValue(PCRBlock.FACING));
        if (reqs.isEmpty()) return null;
        return this.worldPosition.offset(reqs.get(random.nextInt(reqs.size())).offset);
    }
    private static Vec3 surfacePoint(Level level, BlockPos block, RandomSource random) {
        for (int tries = 0; tries < 3; tries++) {
            Direction d = Direction.getRandom(random);
            if (!level.getBlockState(block.relative(d)).isAir()) continue;
            double jx = d.getAxis() == Direction.Axis.X ? 0.0D : (random.nextDouble() - 0.5D) * 0.8D;
            double jy = d.getAxis() == Direction.Axis.Y ? 0.0D : (random.nextDouble() - 0.5D) * 0.8D;
            double jz = d.getAxis() == Direction.Axis.Z ? 0.0D : (random.nextDouble() - 0.5D) * 0.8D;
            return new Vec3(block.getX() + 0.5D + d.getStepX() * 0.55D + jx,
                    block.getY() + 0.5D + d.getStepY() * 0.55D + jy,
                    block.getZ() + 0.5D + d.getStepZ() * 0.55D + jz);
        }
        return null;
    }
    private Vec3 riftCenter() {
        Direction facing = getBlockState().getValue(PCRBlock.FACING);
        return Vec3.atCenterOf(PCRAssembly.get().portalPos(this.worldPosition, facing));
    }
    public static void clientTick(Level level, BlockPos pos, BlockState state, PCRBlockEntity be) {
        be.spawnAmbientEffects();
    }
    private void spawnAmbientEffects() {
        if (this.level == null || !PCRAssembly.get().isLoaded() || !getBlockState().hasProperty(PCRBlock.FACING)) return;
        float charge = getChargeProgress(0.0f);
        boolean open = charge < 0.0f && this.active;
        if (charge < 0.0f && !open) {
            this.sparkEmitters.clear();
            return;
        }
        float p = charge >= 0.0f ? charge : OPEN_AMBIENT_LEVEL;
        RandomSource random = this.level.random;
        Vec3 rift = riftCenter();
        if (random.nextFloat() < 0.01f + 0.10f * p * p) {
            for (Vec3[] bolt : planDischarge(this.level, random, rift)) {
                this.level.addParticle(WKArtifacts.ARC_PARTICLE.get(), bolt[0].x, bolt[0].y, bolt[0].z,
                        bolt[1].x - bolt[0].x, bolt[1].y - bolt[0].y, bolt[1].z - bolt[0].z);
            }
        }
        int maxEmitters = 1 + (int) (7 * p);
        if (this.sparkEmitters.size() < maxEmitters && random.nextFloat() < 0.04f + 0.30f * p) {
            SparkEmitter e = newSparkEmitter(random);
            if (e != null) this.sparkEmitters.add(e);
        }
        Iterator<SparkEmitter> it = this.sparkEmitters.iterator();
        while (it.hasNext()) {
            SparkEmitter e = it.next();
            if (--e.ticksLeft <= 0) {
                it.remove();
                continue;
            }
            Vec3 toRift = rift.subtract(e.pos);
            if (toRift.lengthSqr() < 0.01D) continue;
            toRift = toRift.normalize();
            int n = 1 + (random.nextFloat() < 0.5f ? 1 : 0);
            for (int i = 0; i < n; i++) {
                Vec3 spread = new Vec3(random.nextDouble() * 2.0D - 1.0D, random.nextDouble() * 2.0D - 1.0D, random.nextDouble() * 2.0D - 1.0D).scale(0.35D);
                Vec3 v = toRift.scale(0.8D).add(e.normal.scale(0.5D)).add(spread).normalize().scale(0.15D + random.nextDouble() * 0.30D);
                this.level.addParticle(WKArtifacts.SPARK_PARTICLE.get(), e.pos.x, e.pos.y, e.pos.z, v.x, v.y, v.z);
            }
        }
    }
    // Called every tick while charging
    private void chargeServerEffects(ServerLevel serverLevel) {
        float p = 1.0f - this.chargeTicks / (float) CHARGE_DURATION_TICKS;
        RandomSource random = serverLevel.random;
//        if (this.chargeTicks % 20 == 0) {
//            serverLevel.playSound(null, this.worldPosition, SoundEvents.BEACON_AMBIENT, SoundSource.BLOCKS, 1.5f, 0.5f + p);
//        }
        if (random.nextFloat() < 0.05f + 0.25f * p * p) {
            BlockPos at = randomStructureBlock(random);
            if (at != null) {
                serverLevel.playSound(null, at, WKArtifacts.PCR_DISCHARGE.get(), SoundSource.BLOCKS, 0.25f + 0.3f * p, 1.4f + random.nextFloat() * 0.6f);
            }
        }
    }
    private void structureBurst(ServerLevel serverLevel, int explosions, int sparks, int arcs) {
        RandomSource random = serverLevel.random;
        if (!PCRAssembly.get().isLoaded()) return;
        Vec3 rift = riftCenter();
        for (int i = 0; i < explosions; i++) {
            BlockPos b = randomStructureBlock(random);
            Vec3 p = b == null ? null : surfacePoint(serverLevel, b, random);
            if (p == null) continue;
            serverLevel.sendParticles(ParticleTypes.EXPLOSION, p.x, p.y, p.z, 1, 0.0, 0.0, 0.0, 0.0);
            if (random.nextInt(3) == 0) {
                serverLevel.sendParticles(ParticleTypes.LARGE_SMOKE, p.x, p.y, p.z, 2, 0.2, 0.2, 0.2, 0.02);
            }
        }
        for (int i = 0; i < sparks; i++) {
            BlockPos b = randomStructureBlock(random);
            Vec3 p = b == null ? null : surfacePoint(serverLevel, b, random);
            if (p == null) continue;
            Vec3 v = new Vec3(random.nextDouble() * 2.0D - 1.0D, random.nextDouble() * 1.4D - 0.3D, random.nextDouble() * 2.0D - 1.0D).normalize().scale(0.25D + random.nextDouble() * 0.55D);
            // count 0 = the three numbers are the velocity
            serverLevel.sendParticles(WKArtifacts.SPARK_PARTICLE.get(), p.x, p.y, p.z, 0, v.x, v.y, v.z, 1.0);
        }
        for (int i = 0; i < arcs; i++) {
            for (Vec3[] bolt : planDischarge(serverLevel, random, rift)) {
                // count 0 = the three numbers are the vector from start to end of the bolt
                serverLevel.sendParticles(WKArtifacts.ARC_PARTICLE.get(), bolt[0].x, bolt[0].y, bolt[0].z, 0,
                        bolt[1].x - bolt[0].x, bolt[1].y - bolt[0].y, bolt[1].z - bolt[0].z, 1.0);
            }
        }
    }
    private void shockwave(ServerLevel serverLevel, Vec3 center, float radius, float maxDamage, float knockback) {
        AABB box = new AABB(center, center).inflate(radius);
        for (Player player : serverLevel.getEntitiesOfClass(Player.class, box)) {
            double dist = player.position().distanceTo(center);
            if (dist > radius) continue;
            float f = 1.0f - (float) (dist / radius);
            f *= f;
            player.hurt(WKArtifacts.nonAxial(serverLevel), maxDamage * f);
            Vec3 away = player.position().subtract(center);
            away = new Vec3(away.x, 0.0D, away.z);
            if (away.lengthSqr() > 1.0E-6D) away = away.normalize();
            player.push(away.x * knockback * f, 0.4D * f, away.z * knockback * f);
            player.hurtMarked = true;
        }
    }
    private final List<SparkEmitter> sparkEmitters = new ArrayList<>();
    private static class SparkEmitter {
        final Vec3 pos;
        final Vec3 normal; // which way the block face points
        int ticksLeft;
        SparkEmitter(Vec3 pos, Vec3 normal, int ticksLeft) {
            this.pos = pos;
            this.normal = normal;
            this.ticksLeft = ticksLeft;
        }
    }
    // Picks a random exposed block face and starts a burst there (about 0.7 to 1.4 seconds)
    private SparkEmitter newSparkEmitter(RandomSource random) {
        BlockPos block = randomStructureBlock(random);
        if (block == null || this.level == null) return null;
        for (int tries = 0; tries < 4; tries++) {
            Direction d = Direction.getRandom(random);
            if (!this.level.getBlockState(block.relative(d)).isAir()) continue;
            Vec3 normal = new Vec3(d.getStepX(), d.getStepY(), d.getStepZ());
            double jx = d.getStepX() != 0 ? 0.0D : (random.nextDouble() - 0.5D) * 0.7D;
            double jy = d.getStepY() != 0 ? 0.0D : (random.nextDouble() - 0.5D) * 0.7D;
            double jz = d.getStepZ() != 0 ? 0.0D : (random.nextDouble() - 0.5D) * 0.7D;
            Vec3 pos = Vec3.atCenterOf(block).add(normal.scale(0.55D)).add(jx, jy, jz);
            return new SparkEmitter(pos, normal, 14 + random.nextInt(14));
        }
        return null;
    }
    // One crackling discharge: a single flash point firing 2 to 4 bolts at different targets.
    // Each entry is {start, end}. Half of them fan out from the rift, the rest fire into it.
    private List<Vec3[]> planDischarge(Level lvl, RandomSource random, Vec3 rift) {
        List<Vec3[]> out = new ArrayList<>();
        int bolts = 2 + random.nextInt(3);
        boolean fromRift = random.nextFloat() < 0.45f;
        Vec3 origin;
        if (fromRift) {
            origin = rift.add((random.nextDouble() - 0.5D) * 0.4D, (random.nextDouble() - 0.5D) * 1.2D, (random.nextDouble() - 0.5D) * 0.4D);
        } else {
            BlockPos b = randomStructureBlock(random);
            origin = b == null ? null : surfacePoint(lvl, b, random);
        }
        if (origin == null) return out;
        for (int i = 0; i < bolts; i++) {
            Vec3 target = null;
            if (!fromRift && i == 0) {
                target = rift.add((random.nextDouble() - 0.5D) * 0.5D, (random.nextDouble() - 0.5D) * 1.0D, (random.nextDouble() - 0.5D) * 0.5D);
            } else {
                for (int tries = 0; tries < 6 && target == null; tries++) {
                    BlockPos b = randomStructureBlock(random);
                    Vec3 c = b == null ? null : surfacePoint(lvl, b, random);
                    if (c != null) {
                        double d = c.distanceToSqr(origin);
                        if (d > 4.0D && d < 256.0D) target = c; // between 2 and 16 blocks
                    }
                }
            }
            if (target != null) out.add(new Vec3[]{origin, target});
        }
        return out;
    }
    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putString("TargetPeriphery", targetPeriphery);
        tag.putInt("TargetX", targetDestination.getX());
        tag.putInt("TargetY", targetDestination.getY());
        tag.putInt("TargetZ", targetDestination.getZ());
        tag.putInt("CooldownTicks", this.cooldownTicks);
        tag.putInt("ChargeTicks", this.chargeTicks);
        tag.putBoolean("IsActive", this.active);
        tag.putLong("ChargeStart", this.chargeStartTime);
        tag.putLong("BreakdownTime", this.breakdownTime);
    }
    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        this.targetPeriphery = tag.getString("TargetPeriphery");
        int x = tag.getInt("TargetX");
        int y = tag.getInt("TargetY");
        int z = tag.getInt("TargetZ");
        this.cooldownTicks = tag.getInt("CooldownTicks");
        this.chargeTicks = tag.getInt("ChargeTicks");
        this.active = tag.getBoolean("IsActive");
        this.targetDestination = new BlockPos(x, y, z);
        this.chargeStartTime = tag.contains("ChargeStart") ? tag.getLong("ChargeStart") : -1L;
        this.breakdownTime = tag.contains("BreakdownTime") ? tag.getLong("BreakdownTime") : -1L;
    }
    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new PCRMenu(containerId, playerInventory, this, this.dataAccess);
    }
    @Override
    public Component getDisplayName() {
        return Component.literal("§6Periphery Catalyst Reactor Controller");
    }
}