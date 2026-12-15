package com.zooi.wkartifacts.event;
import com.zooi.wkartifacts.WKArtifacts;
import com.zooi.wkartifacts.artifact.PlayerTimeData;
import com.zooi.wkartifacts.item.TrinketItem;
import com.zooi.wkartifacts.network.NetworkHandler;
import com.zooi.wkartifacts.network.SonarPingPacket;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.piglin.AbstractPiglin;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingExperienceDropEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerContainerEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.ForgeRegistries;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
@Mod.EventBusSubscriber(modid = WKArtifacts.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class TrinketEvents {
    private static final UUID BETA_BLOCK_REACH = UUID.fromString("a1b2c3d4-e5f6-4a5b-8c7d-9e8f7a6b5c4d");
    private static final UUID BETA_ENTITY_REACH = UUID.fromString("b2c3d4e5-f6a7-5b6c-9d8e-0f1a2b3c4d5e");
    private static final UUID HELMET_KB = UUID.fromString("12345678-1234-1234-1234-123456789abc");
    private static final UUID PHOTO_SPEED = UUID.fromString("c3d4e5f6-a7b8-6c7d-0e1f-2a3b4c5d6e7f");
    private static final UUID MOON_ROCKS_GRAVITY = UUID.fromString("c0a3f890-5b12-4e89-9a21-789f2a01b123");
    public static final float PUMP_READY = 45.0f;
    public static final float PUMP_FULL = 80.0f;
    public static int getTrinketCount(Player player, TrinketItem.TrinketType type) {
        int count = 0;
        for (ItemStack stack : player.getInventory().items) {
            if (stack.getItem() instanceof TrinketItem trinket && trinket.getType() == type) {
                count += stack.getCount();
            }
        }
        for (ItemStack stack : player.getInventory().offhand) {
            if (stack.getItem() instanceof TrinketItem trinket && trinket.getType() == type) {
                count += stack.getCount();
            }
        }
        return count;
    }
    public static boolean hasTrinket(Player player, TrinketItem.TrinketType type) {
        return getTrinketCount(player, type) > 0;
    }
    public static boolean isInRhoChallenge(Player player) {
        return PeripheryEvents.peripheryCheck(player, PeripheryEvents.Periphery.RHO);
    }
    public static double getDiminishingMultiplier(int count) {
        if (count <= 0) return 0.0;
        double multiplier = 1.0;
        for (int i = 1; i < count; i++) {
            multiplier += 1.0 / Math.pow(i + 1, 0.75);
        }
        return multiplier;
    }
    private static void clearRhoTrinketEffects(Player player) {
        AttributeInstance gravity = player.getAttribute(ForgeMod.ENTITY_GRAVITY.get());
        if (gravity != null) {
            gravity.removeModifier(MOON_ROCKS_GRAVITY);
        }

        AttributeInstance blockReach = player.getAttribute(ForgeMod.BLOCK_REACH.get());
        if (blockReach != null) {
            blockReach.removeModifier(BETA_BLOCK_REACH);
        }

        AttributeInstance entityReach = player.getAttribute(ForgeMod.ENTITY_REACH.get());
        if (entityReach != null) {
            entityReach.removeModifier(BETA_ENTITY_REACH);
        }

        AttributeInstance knockback = player.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (knockback != null) {
            knockback.removeModifier(HELMET_KB);
        }

        AttributeInstance movement = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (movement != null) {
            movement.removeModifier(PHOTO_SPEED);
        }
    }
    private static boolean isPump(ItemStack s) {
        return s.getItem() instanceof TrinketItem t && t.getType() == TrinketItem.TrinketType.PULSE_PUMP;
    }
    public static float getPumpCharge(ItemStack s) {
        return s.hasTag() ? s.getTag().getFloat("Charge") : 0.0f;
    }
    public static ItemStack bestPump(Player player) {
        ItemStack best = ItemStack.EMPTY;
        for (ItemStack s : player.getInventory().items) {
            if (isPump(s) && getPumpCharge(s) > getPumpCharge(best)) best = s;
        }
        for (ItemStack s : player.getInventory().offhand) {
            if (isPump(s) && getPumpCharge(s) > getPumpCharge(best)) best = s;
        }
        return best;
    }

    public static float bestPumpCharge(Player player) {
        return getPumpCharge(bestPump(player));
    }
    public static boolean tryPumpJump(ServerPlayer p) {
        if (isInRhoChallenge(p)) return false;
        ItemStack pump = bestPump(p);
        float charge = getPumpCharge(pump);
        if (charge < PUMP_READY) return false;

        pump.getOrCreateTag().putFloat("Charge", 0.0f); // a jump spends all of it

        // 0.42 is a normal jump. Height grows with speed squared, hence the square root
        double t = Math.min(1.0, (charge - PUMP_READY) / (PUMP_FULL - PUMP_READY));
        double vy = 0.62 * Math.sqrt(1.0 + 0.30 * t);
        if (p.hasEffect(MobEffects.JUMP)) {
            vy += 0.1 * (p.getEffect(MobEffects.JUMP).getAmplifier() + 1); // Jump Boost stacks
        }

        Vec3 m = p.getDeltaMovement();
        p.setDeltaMovement(m.x, vy, m.z);
        p.hasImpulse = true;
        p.fallDistance = 0.0F;
        p.connection.send(new ClientboundSetEntityMotionPacket(p));

        p.serverLevel().sendParticles(ParticleTypes.CLOUD, p.getX(), p.getY(), p.getZ(), 8, 0.25, 0.05, 0.25, 0.03);
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), WKArtifacts.DOUBLE_JUMP.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
        return true;
    }
    private static boolean isOre(net.minecraft.world.level.block.state.BlockState state) {
        return state.is(net.minecraft.tags.BlockTags.COAL_ORES)
                || state.is(net.minecraft.tags.BlockTags.IRON_ORES)
                || state.is(net.minecraft.tags.BlockTags.COPPER_ORES)
                || state.is(net.minecraft.tags.BlockTags.GOLD_ORES)
                || state.is(net.minecraft.tags.BlockTags.DIAMOND_ORES)
                || state.is(net.minecraft.tags.BlockTags.EMERALD_ORES)
                || state.is(net.minecraft.tags.BlockTags.REDSTONE_ORES)
                || state.is(net.minecraft.tags.BlockTags.LAPIS_ORES)
                || state.is(net.minecraft.world.level.block.Blocks.NETHER_QUARTZ_ORE)
                || state.is(net.minecraft.world.level.block.Blocks.ANCIENT_DEBRIS);
    }
    public static int getOreColor(net.minecraft.world.level.block.state.BlockState state) {
        String registryName = Objects.requireNonNull(ForgeRegistries.BLOCKS.getKey(state.getBlock())).getPath();
        if (registryName.contains("coal")) return 0x333333;
        if (registryName.contains("iron")) return 0xD8AF93;
        if (registryName.contains("copper")) return 0xE77C56;
        if (registryName.contains("gold")) return 0xFCEE4B;
        if (registryName.contains("redstone")) return 0xFF0000;
        if (registryName.contains("emerald")) return 0x00FF44;
        if (registryName.contains("lapis")) return 0x0044FF;
        if (registryName.contains("diamond")) return 0x22DDFF;
        if (registryName.contains("quartz")) return 0xEEEEEE;
        if (state.is(net.minecraft.world.level.block.Blocks.ANCIENT_DEBRIS)) return 0xB58779;
        return 0x00FFCC;
    }
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide) return;
        Player player = event.player;
        if (isInRhoChallenge(player)) {
            clearRhoTrinketEffects(player);
            return;
        }
        // MOON ROCKS
        AttributeInstance gravityAttr = player.getAttribute(ForgeMod.ENTITY_GRAVITY.get());
        if (gravityAttr != null) {
            gravityAttr.removeModifier(MOON_ROCKS_GRAVITY);
            int count = getTrinketCount(player, TrinketItem.TrinketType.MOON_ROCKS);
            if (count > 0) {
                double multiplier = getDiminishingMultiplier(count);
                double reduction = -Math.min(0.75D, 0.35D * Math.pow(multiplier, 0.5D));
                AttributeModifier modifier = new AttributeModifier(
                        MOON_ROCKS_GRAVITY,
                        "Moon Rocks Gravity Reduction",
                        reduction,
                        AttributeModifier.Operation.MULTIPLY_BASE
                );
                gravityAttr.addTransientModifier(modifier);
            }
        }
        // HEAD LAMP
        if (hasTrinket(player, TrinketItem.TrinketType.HEAD_LAMP) && player.tickCount % 4 == 0) {
            if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
                if (!hasActiveHeadlamp(player)) {
                    NetworkHandler.INSTANCE.send(
                            PacketDistributor.PLAYER.with(() -> serverPlayer),
                            new SonarPingPacket(java.util.Collections.emptyMap())
                    );
                    return;
                }
                Vec3 eyePos = player.getEyePosition();
                Vec3 look = player.getLookAngle();
                Vec3 right = look.cross(new Vec3(0, 1, 0));
                if (right.lengthSqr() < 1e-4) {
                    right = look.cross(new Vec3(1, 0, 0)).normalize();
                } else {
                    right = right.normalize();
                }
                Vec3 up = right.cross(look).normalize();
                java.util.Map<net.minecraft.core.BlockPos, Integer> foundOres = new java.util.HashMap<>();
                double closestDistSq = Double.MAX_VALUE;
                double[] offsets = {-0.5, -0.25, 0.0, 0.25, 0.5};
                net.minecraft.core.BlockPos.MutableBlockPos mutablePos = new net.minecraft.core.BlockPos.MutableBlockPos();
                for (double ox : offsets) {
                    for (double oy : offsets) {
                        Vec3 dir = look
                                .add(up.scale(oy))
                                .add(right.scale(ox))
                                .normalize();
                        long lastPackedPos = Long.MIN_VALUE;
                        for (double dist = 1.0; dist <= 20.0; dist += 0.45) {
                            double rx = eyePos.x + dir.x * dist;
                            double ry = eyePos.y + dir.y * dist;
                            double rz = eyePos.z + dir.z * dist;
                            mutablePos.set(rx, ry, rz);
                            long packed = mutablePos.asLong();
                            if (packed == lastPackedPos) continue;
                            lastPackedPos = packed;
                            net.minecraft.core.BlockPos immutablePos = mutablePos.immutable();
                            if (foundOres.containsKey(immutablePos)) continue;
                            net.minecraft.world.level.block.state.BlockState state = player.level().getBlockState(mutablePos);
                            if (isOre(state)) {
                                int color = getOreColor(state);
                                foundOres.put(immutablePos, color);
                                double distSq = eyePos.distanceToSqr(Vec3.atCenterOf(mutablePos));
                                if (distSq < closestDistSq) {
                                    closestDistSq = distSq;
                                }
                            }
                        }
                    }
                }
                if (!foundOres.isEmpty()) {
                    NetworkHandler.INSTANCE.send(
                            PacketDistributor.PLAYER.with(() -> serverPlayer),
                            new SonarPingPacket(foundOres)
                    );
                }
            }
        }
        // CHALK
        float currentExhaustion = player.getFoodData().getExhaustionLevel();
        if (currentExhaustion > 0.0f && currentExhaustion < 4.0f) {
            player.getFoodData().setExhaustion(Math.max(0.0f, currentExhaustion - (0.05f)));
        }
        // THE BETA
        int betaCount = getTrinketCount(player, TrinketItem.TrinketType.THE_BETA);
        double betaReach = 2.5 * getDiminishingMultiplier(betaCount);
        handleAttributeModifier(player, ForgeMod.BLOCK_REACH.get(), BETA_BLOCK_REACH, "Beta Block Reach", betaReach, betaCount > 0);
        handleAttributeModifier(player, ForgeMod.ENTITY_REACH.get(), BETA_ENTITY_REACH, "Beta Entity Reach", betaReach, betaCount > 0);
        if (!player.level().isClientSide) {
            if (betaCount <= 0) return;
            double multiplier = getDiminishingMultiplier(betaCount);
            double pickupRange = 4.0 * multiplier;
            for (ItemEntity itemEntity : player.level().getEntitiesOfClass(ItemEntity.class,player.getBoundingBox().inflate(pickupRange))) {
                if (itemEntity.getItem().getItem() instanceof com.zooi.wkartifacts.item.RebarSpearItem) {
                    continue;
                }
                if (player.distanceToSqr(itemEntity) > pickupRange * pickupRange) {
                    continue;
                }
                itemEntity.playerTouch(player);
            }
        }
        // HELMET
        int helmetCount = getTrinketCount(player, TrinketItem.TrinketType.HELMET);
        double helmetKb = Math.min(1.0, 0.5 * getDiminishingMultiplier(helmetCount));
        handleAttributeModifier(player, Attributes.KNOCKBACK_RESISTANCE, HELMET_KB, "Helmet KB", helmetKb, helmetCount > 0);
        // YEARNING PHOTO
        int photoCount = getTrinketCount(player, TrinketItem.TrinketType.YEARNING_PHOTO);
        double photoSpeed = 0.02 * getDiminishingMultiplier(photoCount);
        handleAttributeModifier(player, Attributes.MOVEMENT_SPEED, PHOTO_SPEED, "Yearning Photo Speed", photoSpeed, photoCount > 0);
        // MASS DAMPER
        int damperCount = getTrinketCount(player, TrinketItem.TrinketType.MASS_DAMPER);
        if (damperCount > 0 && player.tickCount % 2 == 0) {
            double damperMult = getDiminishingMultiplier(damperCount);
            double radius = 5.0 * Math.min(2.0, 1.0 + (0.2 * (damperMult - 1.0)));
            player.level().getEntitiesOfClass(Monster.class, player.getBoundingBox().inflate(radius), LivingEntity::isAlive)
                    .forEach(target -> {
                        double distance = player.distanceTo(target);
                        if (distance < radius && distance > 0.2) {
                            Vec3 pushDir = target.position().subtract(player.position()).normalize();
                            double strength = 1.0 - (distance / radius);
                            double force = Math.min(0.40, strength * strength * 0.22 * damperMult);
                            target.setDeltaMovement(target.getDeltaMovement().add(pushDir.x * force, 0.05, pushDir.z * force));
                            target.hasImpulse = true;
                        }
                    });
        }
    }
    private static void handleAttributeModifier(Player player, net.minecraft.world.entity.ai.attributes.Attribute attr, UUID uuid, String name, double value, boolean shouldHave) {
        AttributeInstance inst = player.getAttribute(attr);
        if (inst == null) return;
        AttributeModifier existing = inst.getModifier(uuid);
        if (shouldHave) {
            if (existing != null) {
                inst.removeModifier(uuid);
            }
            inst.addTransientModifier(new AttributeModifier(uuid, name, value, AttributeModifier.Operation.ADDITION));
        } else {
            if (existing != null) {
                inst.removeModifier(uuid);
            }
        }
    }
    public static boolean hasActiveHeadlamp(Player player) {
        for (ItemStack stack : player.getInventory().items) {
            if (stack.getItem() instanceof TrinketItem trinket && trinket.getType() == TrinketItem.TrinketType.HEAD_LAMP) {
                return stack.getOrCreateTag().getInt("HeadlampMode") == 0;
            }
        }
        return false;
    }
    private static final Map<UUID, MerchantOffers> ORIGINAL_OFFERS_CACHE = new HashMap<>();
    private static AbstractVillager getVillagerFromMenu(MerchantMenu menu) {
        try {
            for (Field field : MerchantMenu.class.getDeclaredFields()) {
                if (net.minecraft.world.item.trading.Merchant.class.isAssignableFrom(field.getType())) {
                    field.setAccessible(true);
                    Object merchant = field.get(menu);
                    if (merchant instanceof AbstractVillager villager) {
                        return villager;
                    }
                }
            }
        } catch (Exception ignored) {}
        return null;
    }
    @SubscribeEvent
    public static void onContainerOpen(PlayerContainerEvent.Open event) {
        if (event.getContainer() instanceof MerchantMenu menu) {
            Player player = event.getEntity();
            AbstractVillager villager = getVillagerFromMenu(menu);

            if (villager != null) {
                UUID villagerId = villager.getUUID();
                MerchantOffers realOffers = villager.getOffers();

                if (!ORIGINAL_OFFERS_CACHE.containsKey(villagerId)) {
                    ORIGINAL_OFFERS_CACHE.put(villagerId, (MerchantOffers) realOffers.clone());
                }

                if (hasTrinket(player, TrinketItem.TrinketType.EMPLOYEE_ID)) {
                    MerchantOffers customOffers = new MerchantOffers();

                    for (MerchantOffer oldOffer : ORIGINAL_OFFERS_CACHE.get(villagerId)) {
                        MerchantOffer employeeOffer = new MerchantOffer(
                                new ItemStack(WKArtifacts.EMPLOYEE_ID.get(), 1),
                                ItemStack.EMPTY,
                                oldOffer.getResult().copy(),
                                oldOffer.getUses(),
                                oldOffer.getMaxUses(),
                                oldOffer.getXp(),
                                oldOffer.getPriceMultiplier()
                        );
                        customOffers.add(employeeOffer);
                    }

                    // Mutate menu list only
                    menu.getOffers().clear();
                    menu.getOffers().addAll(customOffers);
                } else {
                    menu.getOffers().clear();
                    menu.getOffers().addAll((MerchantOffers) ORIGINAL_OFFERS_CACHE.get(villagerId).clone());
                }
            }
        }
    }

    @SubscribeEvent
    public static void onContainerClose(PlayerContainerEvent.Close event) {
        if (event.getContainer() instanceof MerchantMenu menu) {
            Player player = event.getEntity();

            // Return Employee ID from input slot if left inside
            ItemStack inputSlotItem = menu.getSlot(0).getItem();
            if (inputSlotItem.is(WKArtifacts.EMPLOYEE_ID.get())) {
                menu.getSlot(0).set(ItemStack.EMPTY);
                if (!player.getInventory().add(inputSlotItem)) {
                    player.drop(inputSlotItem, false);
                }
            }

            AbstractVillager villager = getVillagerFromMenu(menu);
            if (villager != null) {
                UUID villagerId = villager.getUUID();
                if (ORIGINAL_OFFERS_CACHE.containsKey(villagerId)) {
                    villager.getOffers().clear();
                    villager.getOffers().addAll((MerchantOffers) ORIGINAL_OFFERS_CACHE.get(villagerId).clone());
                    ORIGINAL_OFFERS_CACHE.remove(villagerId);
                }
            }
        }
    }
    @SubscribeEvent
    public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        Player player = event.getEntity();
        if (isInRhoChallenge(player)) {
            return;
        }
        int carabinerCount = getTrinketCount(player, TrinketItem.TrinketType.CARABINER);
        if (carabinerCount <= 0) return;
        double multiplier = getDiminishingMultiplier(carabinerCount);
        float baseSpeed = event.getOriginalSpeed();
        float speed = baseSpeed * (float) (1.0 + multiplier);
        if (!player.onGround() || player.isInWater() || player.onClimbable()) {
            speed *= (float) (2.5f * multiplier);
        }
        event.setNewSpeed(speed);
    }
    // HELMET
    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        if (event.getEntity() instanceof Player player) {
            if (isInRhoChallenge(player)) {
                return;
            }
            int count = getTrinketCount(player, TrinketItem.TrinketType.HELMET);
            if (count > 0) {
                double mult = getDiminishingMultiplier(count);
                float damageMult = (float) Math.max(0.60, 1.0 - (0.15 * mult));
                event.setAmount(event.getAmount() * damageMult);
            }
        }
    }
    @SubscribeEvent
    public static void onMobTarget(LivingChangeTargetEvent event) {
        if (event.getNewTarget() instanceof Player player) {
            if (isInRhoChallenge(player)) {
                return;
            }
            if (hasTrinket(player, TrinketItem.TrinketType.EMPLOYEE_ID)) {
                if (event.getEntity() instanceof AbstractPiglin || event.getEntity() instanceof EnderMan) {
                    event.setCanceled(true);
                }
            }
        }
    }
    // GOLD NUGGET
    @SubscribeEvent
    public static void onXpDrop(LivingExperienceDropEvent event) {
        if (event.getAttackingPlayer() != null) {
            if (isInRhoChallenge(event.getAttackingPlayer())) {
                return;
            }
            int count = getTrinketCount(event.getAttackingPlayer(), TrinketItem.TrinketType.TRINKET_GOLD_NUGGET);
            if (count > 0) {
                double mult = getDiminishingMultiplier(count);
                event.setDroppedExperience((int) (event.getDroppedExperience() * (1.0 + mult)));
            }
        }
    }
    // MOON ROCKS
    @SubscribeEvent
    public static void onLivingFallDamage(LivingHurtEvent event) {
        if (event.getEntity() instanceof Player player) {
            if (isInRhoChallenge(player)) {
                return;
            }
            if (event.getSource().is(net.minecraft.world.damagesource.DamageTypes.FALL)) {
                int count = getTrinketCount(player, TrinketItem.TrinketType.MOON_ROCKS);
                if (count > 0) {
                    double mult = getDiminishingMultiplier(count);
                    float damageMult = (float) (1.0D - Math.min(0.60D, 0.15D * Math.sqrt(mult)));
                    event.setAmount(event.getAmount() * damageMult);
                }
            }
        }
    }
    // GOLD NUGGET
    @SubscribeEvent
    public static void onAnvilRepair(net.minecraftforge.event.entity.player.AnvilRepairEvent event) {
        if (isInRhoChallenge(event.getEntity())) {
            return;
        }
        if (hasTrinket(event.getEntity(), TrinketItem.TrinketType.TRINKET_GOLD_NUGGET)) {
            event.setBreakChance(0.0f);
            ItemStack output = event.getOutput();
            if (!output.isEmpty() && output.hasTag()) {
                assert output.getTag() != null;
                output.getTag().remove("RepairCost");
            }
        }
    }
    @Mod.EventBusSubscriber(modid = WKArtifacts.MOD_ID)
    public static class ModEvents {
        @SubscribeEvent
        public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
            if (event.phase == TickEvent.Phase.END && event.side.isServer()) {
                PlayerTimeData.recordFrame(event.player);
            }
        }
    }
}