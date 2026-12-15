package com.zooi.wkartifacts.event;
import com.zooi.wkartifacts.WKArtifacts;
import com.zooi.wkartifacts.artifact.ArtifactFx;
import com.zooi.wkartifacts.item.RhoBlessingItem;
import com.zooi.wkartifacts.network.NetworkHandler;
import com.zooi.wkartifacts.network.S2CRhoBlessingSyncPacket;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
@Mod.EventBusSubscriber(modid = WKArtifacts.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class RhoBlessingEvents {
    private static final UUID TERROR_SPEED_UUID = UUID.fromString("e1a2b3c4-d5e6-7f8a-9b0c-1d2e3f4a5b6c");
    private static final UUID OVERWHELMED_SPEED_UUID = UUID.fromString("f2b3c4d5-e6f7-8a9b-0c1d-2e3f4a5b6c7d");
    private static final UUID JUDGEMENT_GRAVITY_UUID = UUID.fromString("a3c8d4e1-7b62-4f19-91d3-8e52f0c74a21");
    private static final Map<UUID, Integer> OVERWHELMED_CHARGE = new HashMap<>();
    public static double getDiminishingMultiplier(int count) {
        if (count <= 0) return 0.0D;
        double multiplier = 1.0D;
        for (int i = 1; i < count; i++) {
            multiplier += 1.0D / Math.pow(i + 1, 0.75D);
        }
        return multiplier;
    }
    private static void glyphs(ServerLevel level,double x,double y,double z,int count,double spread) {
        for (int i = 0; i < count; i++) {
            double spawnX = x + (level.random.nextDouble() - 0.5) * spread;
            double spawnY = y + level.random.nextDouble() * 0.25;
            double spawnZ = z + (level.random.nextDouble() - 0.5) * spread;
            double angle = level.random.nextDouble() * Math.PI * 2.0;
            double outwardSpeed = 0.025 + level.random.nextDouble() * 0.075;
            level.sendParticles(WKArtifacts.GLYPH_PARTICLE.get(),spawnX, spawnY, spawnZ,0,-1.0, angle, outwardSpeed,1.0);
        }
    }
    public static int getBlessingCount(Player player, RhoBlessingItem.BlessingType type) {
        if (PeripheryEvents.peripheryCheck(player, PeripheryEvents.Periphery.values())) {
            return 0;
        }
        int count = 0;
        for (ItemStack stack : player.getInventory().items) {
            if (stack.getItem() instanceof RhoBlessingItem perk && perk.getBlessingType() == type) {
                count += stack.getCount();
            }
        }
        for (ItemStack stack : player.getInventory().offhand) {
            if (stack.getItem() instanceof RhoBlessingItem perk && perk.getBlessingType() == type) {
                count += stack.getCount();
            }
        }
        return type.getMaxLevel() > 0 ? Math.min(count, type.getMaxLevel()) : count;
    }

    public static int getBlessingLevel(Player player, RhoBlessingItem.BlessingType type) {
        return getBlessingCount(player, type);
    }
    @SubscribeEvent
    public static void onPlayerHurt(LivingHurtEvent event) {
        if (event.getEntity() instanceof Player player && !player.level().isClientSide) {
            // --- PARANOIA ---
            int paranoiaCount = getBlessingCount(player, RhoBlessingItem.BlessingType.PARANOIA);
            if (paranoiaCount > 0) {
                double mult = getDiminishingMultiplier(paranoiaCount);
                float reduction = (float) (0.15D * mult);
                event.setAmount(event.getAmount() * (1.0F - Math.min(0.75F, reduction)));
            }
            // --- NEEDLES ---
            int needlesCount = getBlessingCount(player, RhoBlessingItem.BlessingType.NEEDLES);
            if (needlesCount > 0 && event.getSource().getEntity() instanceof LivingEntity attacker && attacker != player) {
                double mult = getDiminishingMultiplier(needlesCount);
                float reflectDamage = (float) (2.0D * mult);
                attacker.hurt(WKArtifacts.nonAxial(player.level(), player), reflectDamage);
                if (player.level() instanceof ServerLevel serverLevel) {
                    glyphs(serverLevel, player.getX(), player.getY(), player.getZ(), 6, 1);
                }
                player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                        net.minecraft.sounds.SoundEvents.THORNS_HIT, SoundSource.PLAYERS, 0.8F, 1.2F);
            }
        }
    }
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Player player = event.player;
        if (PeripheryEvents.peripheryCheck(player, PeripheryEvents.Periphery.values())) {
            AttributeInstance movement = player.getAttribute(Attributes.MOVEMENT_SPEED);
            if (movement != null) {
                movement.removeModifier(TERROR_SPEED_UUID);
                movement.removeModifier(OVERWHELMED_SPEED_UUID);
            }
            removeJudgementGravity(player, false);
            player.getPersistentData().remove("OverwhelmedCharge");
            player.getPersistentData().putBoolean("JudgementFlight", false);
            player.getPersistentData().putInt("JudgementFlapTimer", 0);
            return;
        }
        // --- TERROR ---
        int terrorCount = getBlessingCount(player, RhoBlessingItem.BlessingType.TERROR);
        double terrorMult = getDiminishingMultiplier(terrorCount);
        double terrorSpeed = 0.08D * terrorMult;
        updateAttribute(player, Attributes.MOVEMENT_SPEED, TERROR_SPEED_UUID, "Terror Speed", terrorSpeed, terrorCount > 0);

        // --- OVERWHELMED ---
        if (!player.level().isClientSide) {
            int overwhelmedCount = getBlessingCount(player, RhoBlessingItem.BlessingType.OVERWHELMED);
            CompoundTag persistentData = player.getPersistentData();
            if (overwhelmedCount > 0) {
                int chargeTicks = persistentData.getInt("OverwhelmedCharge");
                boolean isReady = persistentData.getBoolean("OverwhelmedReady");
                if (player.onGround()) {
                    int previousCharge = chargeTicks;
                    chargeTicks = Math.min(chargeTicks + 2, 100);
                    persistentData.putInt("OverwhelmedCharge", chargeTicks);
                    if (previousCharge < 100 && chargeTicks >= 100 && !isReady) {
                        persistentData.putBoolean("OverwhelmedReady", true);
                        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                                WKArtifacts.BLESSING_DOUBLE_JUMP_CHARGE.get(), SoundSource.PLAYERS, 0.4F, 1.0F);
                    }
                }
                double chargePercent = chargeTicks / 100.0D;
                double overwhelmedMult = getDiminishingMultiplier(overwhelmedCount);
                double speedBonus = Math.min(0.30D, 0.75D * chargePercent * overwhelmedMult);
                updateAttribute(player, Attributes.MOVEMENT_SPEED, OVERWHELMED_SPEED_UUID, "Overwhelmed Speed", speedBonus, true);
            } else {
                persistentData.remove("OverwhelmedCharge");
                persistentData.remove("OverwhelmedReady");
                updateAttribute(player, Attributes.MOVEMENT_SPEED, OVERWHELMED_SPEED_UUID, "Overwhelmed Speed", 0.0D, false);
            }
        }
        // --- JUDGEMENT ---
        if (!player.level().isClientSide) {
            int judgementLvl = getBlessingLevel(player, RhoBlessingItem.BlessingType.JUDGEMENT);
            boolean wasFlying = player.getPersistentData().getBoolean("JudgementFlight");
            if (judgementLvl <= 0) {
                if (wasFlying) {
                    setJudgementFlight(player, false);
                }
                removeJudgementGravity(player, false);
            } else if (player.onGround() || player.isInWater() || player.onClimbable() || player.isSpectator()) {
                if (wasFlying) {
                    setJudgementFlight(player, false);
                } else {
                    removeJudgementGravity(player, false);
                }
            } else if (wasFlying) {
                applyJudgementGravity(player);
                int flapTimer = player.getPersistentData().getInt("JudgementFlapTimer") + 1;
                if (flapTimer >= 10) {
                    flapTimer = 0;
                    executeJudgementFlap(player);
                }
                player.getPersistentData().putInt("JudgementFlapTimer", flapTimer);
                if (player.tickCount % 40 == 0) {
                    if (player.getFoodData().getFoodLevel() > 0) {
                        player.getFoodData().setFoodLevel(player.getFoodData().getFoodLevel() - 3);
                    } else {
                        player.hurt(player.damageSources().starve(), 2.0F);
                    }
                }
            } else {
                removeJudgementGravity(player, false);
            }
        }
    }
    public static void setJudgementFlight(Player player, boolean active) {
        if (player.level().isClientSide) return;
        if (active && (getBlessingLevel(player, RhoBlessingItem.BlessingType.JUDGEMENT) <= 0
                || player.onGround() || player.isInWater()
                || player.onClimbable() || player.isSpectator())) {
            active = false;
        }
        boolean previous = player.getPersistentData().getBoolean("JudgementFlight");
        player.getPersistentData().putBoolean("JudgementFlight", active);
        if (!player.isCreative() && !player.isSpectator()) {
            player.getAbilities().mayfly = active;
            player.getAbilities().flying = active;
            player.onUpdateAbilities();
        }
        if (!active) {
            player.getPersistentData().putInt("JudgementFlapTimer", 0);
            removeJudgementGravity(player, true);
        } else {
            applyJudgementGravity(player);
            if (!previous) {
                player.getPersistentData().putInt("JudgementFlapTimer", 0);
                player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                        WKArtifacts.BLESSING_JUDGEMENT_ACTIVATE.get(),
                        SoundSource.PLAYERS, 1.3F, 1.0F);
                executeJudgementFlap(player);
            }
        }
        if (player instanceof ServerPlayer serverPlayer) {
            S2CRhoBlessingSyncPacket packet = new S2CRhoBlessingSyncPacket(player.getId(), active);
            NetworkHandler.INSTANCE.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> serverPlayer), packet);
        }
    }
    private static void applyJudgementGravity(Player player) {
        AttributeInstance gravityAttr = player.getAttribute(ForgeMod.ENTITY_GRAVITY.get());
        if (gravityAttr != null) {
            gravityAttr.removeModifier(JUDGEMENT_GRAVITY_UUID);
            AttributeModifier modifier = new AttributeModifier(
                    JUDGEMENT_GRAVITY_UUID,
                    "Judgement Gravity Reduction",
                    -0.80D,
                    AttributeModifier.Operation.MULTIPLY_BASE
            );
            gravityAttr.addTransientModifier(modifier);
        }

        if (player.level() instanceof ServerLevel serverLevel) {
            spawnJudgementCrossTrail(serverLevel, player);
        }
    }
    private static void spawnJudgementCrossTrail(ServerLevel level, Player player) {
        double yOffset = player.getBbHeight() * 0.55D; // chest/back height
        Vec3 prevPos = new Vec3(player.xo, player.yo + yOffset, player.zo);
        Vec3 currPos = new Vec3(player.getX(), player.getY() + yOffset, player.getZ());

        // Use movement direction if moving fast enough, otherwise fallback to look direction
        Vec3 displacement = currPos.subtract(prevPos);
        Vec3 forward = displacement.lengthSqr() > 0.0025D ? displacement.normalize() : player.getLookAngle().normalize();
        Vec3 worldUp = Math.abs(forward.y) > 0.95D ? new Vec3(1.0D, 0.0D, 0.0D) : new Vec3(0.0D, 1.0D, 0.0D);
        Vec3 right = forward.cross(worldUp).normalize();
        Vec3 up = right.cross(forward).normalize();
        double radius = 0.85D;
        double spinSpeed = 0.38D;
        double prevBaseAngle = (player.tickCount - 1) * spinSpeed;
        double currBaseAngle = player.tickCount * spinSpeed;
        int arms = 8;
        for (int i = 0; i < arms; i++) {
            double armOffset = i * (Math.PI * 2.0D / arms);

            double prevAngle = prevBaseAngle + armOffset;
            Vec3 prevPoint = prevPos
                    //.subtract(forward.scale(0.35D))
                    .add(right.scale(Math.cos(prevAngle) * radius))
                    .add(up.scale(Math.sin(prevAngle) * radius));
            double currAngle = currBaseAngle + armOffset;
            Vec3 currPoint = currPos
                    //.subtract(forward.scale(0.35D))
                    .add(right.scale(Math.cos(currAngle) * radius))
                    .add(up.scale(Math.sin(currAngle) * radius));

            ArtifactFx.line(level, WKArtifacts.RHO_LINE_PARTICLE.get(), prevPoint, currPoint);
        }
    }
    private static void removeJudgementGravity(Player player, boolean grantNfticks) {
        AttributeInstance gravityAttr = player.getAttribute(ForgeMod.ENTITY_GRAVITY.get());
        if (gravityAttr != null) {
            gravityAttr.removeModifier(JUDGEMENT_GRAVITY_UUID);
        }
        if (!player.isCreative() && !player.isSpectator()) {
            player.getAbilities().mayfly = false;
            player.getAbilities().flying = false;
            player.onUpdateAbilities();
        }
        if (grantNfticks) {
            player.getPersistentData().putInt("WKA_NFTicks", 20);
        }
    }

    private static void executeJudgementFlap(Player player) {
        float pitch = player.getXRot();
        float yaw = player.getYRot();
        double pitchDir = -Math.sin(Math.toRadians(pitch));
        double verticalForce = 0.10D + (pitchDir * 0.30D);
        float forward = player.zza;
        float strafe = player.xxa;
        if (Math.abs(forward) < 0.01F && Math.abs(strafe) < 0.01F) {
            forward = 1.0F;
        }
        float yawRad = (float) Math.toRadians(yaw);
        double moveX = -Math.sin(yawRad) * forward + Math.cos(yawRad) * strafe;
        double moveZ = Math.cos(yawRad) * forward + Math.sin(yawRad) * strafe;
        double inputLength = Math.sqrt(moveX * moveX + moveZ * moveZ);
        double pushX = 0.0D;
        double pushZ = 0.0D;
        if (inputLength > 0.001D) {
            pushX = (moveX / inputLength) * 0.35D;
            pushZ = (moveZ / inputLength) * 0.35D;
        }
        Vec3 movement = player.getDeltaMovement();
        double newY = movement.y * 0.2D + verticalForce;
        player.setDeltaMovement(movement.x + pushX, newY, movement.z + pushZ);
        player.hasImpulse = true;
        player.fallDistance = 0.0F;

        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.connection.send(new ClientboundSetEntityMotionPacket(player));
            ServerLevel serverLevel = serverPlayer.serverLevel();
            var rnd = player.getRandom();
            CompoundTag data = player.getPersistentData();
            int flaps = data.getInt("JudgementFlapCount") + 1;
            data.putInt("JudgementFlapCount", flaps);

            Vec3 look = player.getLookAngle().normalize();
            Vec3 reference = Math.abs(look.y) > 0.95D ? new Vec3(1.0D, 0.0D, 0.0D) : new Vec3(0.0D, 1.0D, 0.0D);
            Vec3 right = look.cross(reference).normalize();
            Vec3 up = right.cross(look).normalize();

            double phase = rnd.nextDouble() * Math.PI * 2.0 + flaps * 0.9;
            double rotations = 1.3 + rnd.nextDouble() * 1.4;
            double radius = 0.80 + rnd.nextDouble() * 0.80;
            double length = 1.5 + rnd.nextDouble() * 0.9;
            int points = 14;
            Vec3 origin = new Vec3(player.getX(), player.getEyeY(), player.getZ());

            for (int strand = 0; strand < 2; strand++) {
                Vec3 prev = null;
                for (int i = 0; i <= points; i++) {
                    double progress = (double) i / points;
                    double angle = phase + strand * Math.PI + progress * Math.PI * 2.0 * rotations;
                    double r = radius * (0.3 + 0.7 / progress); // narrow at the player, widening away from them
                    Vec3 p = origin.add(look.scale(0.3 + progress * length))
                            .add(right.scale(Math.cos(angle) * r))
                            .add(up.scale(Math.sin(angle) * r));
                    if (prev != null) ArtifactFx.line(serverLevel, WKArtifacts.RHO_LINE_PARTICLE.get(), prev, p);
                    prev = p;
                }
            }
        }
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), WKArtifacts.BLESSING_JUDGEMENT_FLAP.get(), SoundSource.PLAYERS, 1.5F, 0.9F + player.getRandom().nextFloat() * 0.2F);
    }

    private static void updateAttribute(Player player, Attribute attr, UUID uuid, String name, double val, boolean active) {
        AttributeInstance inst = player.getAttribute(attr);
        if (inst == null) return;
        AttributeModifier existing = inst.getModifier(uuid);
        if (active) {
            if (existing != null) inst.removeModifier(uuid);
            inst.addTransientModifier(new AttributeModifier(uuid, name, val, AttributeModifier.Operation.MULTIPLY_BASE));
        } else if (existing != null) {
            inst.removeModifier(uuid);
        }
    }

    public static int getCharge(Player player) { return OVERWHELMED_CHARGE.getOrDefault(player.getUUID(), 0); }
    public static void setCharge(Player player, int charge) { OVERWHELMED_CHARGE.put(player.getUUID(), charge); }
    public static void clearCharge(Player player) { OVERWHELMED_CHARGE.remove(player.getUUID()); }
}