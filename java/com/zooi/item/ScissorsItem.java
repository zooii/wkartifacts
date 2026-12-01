package com.zooi.wkartifacts.item;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.zooi.wkartifacts.WKArtifacts;
import com.zooi.wkartifacts.artifact.ArtifactFx;
import com.zooi.wkartifacts.entity.ScissorsEntity;
import com.zooi.wkartifacts.entity.SpearEntity;
import com.zooi.wkartifacts.event.PeripheryEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.common.ToolAction;
import net.minecraftforge.common.ToolActions;
import net.tunamods.customglint.common.CustomGlint;
import org.jetbrains.annotations.NotNull;
import java.util.List;
import java.util.UUID;
public class ScissorsItem extends SwordItem {
    // ======================= TUNING =======================
    public static final int TAP_MAX_TICKS = 7;          // released before this = a quick snip
    public static final int SEVER_TICKS = 40;           // held this long (2 s) = Phantom State on release
    public static final int AWAKEN_KILLS = 25;
    private static final float MELEE_BONUS = 5.0f;          // added to the 1.0 base: 1.5 damage
    private static final float PHANTOM_MELEE_BONUS = 2.0f;  // 3.0 damage
    private static final double PHANTOM_REACH = 3.0;
    private static final double ATTACK_SPEED_MOD = -1.6;    // 2.4 attacks per second
    // snip (right-click tap)
    private static final float SNIP_DAMAGE = 5.0f;
    private static final float PHANTOM_SNIP_DAMAGE = 9.0f;
    private static final double SNIP_RANGE = 3.6;
    private static final double PHANTOM_SNIP_RANGE = 6.0;
    private static final double SNIP_MIN_DOT = 0.7;         // how wide the cone is (0.7 is about 45 degrees to each side)
    private static final int SNIP_COOLDOWN = 14;
    // throw
    private static final float THROW_SPEED = 0.9f;
    private static final float THROW_RECOIL = 0.9f;
    private static final float PHANTOM_THROW_RECOIL = 1.6f;
    private static final int THROW_COOLDOWN = 8;
    // Phantom State
    private static final float PHANTOM_COST = 6.0f;         // 3 hearts. It never kills you
    private static final int PHANTOM_TICKS = 600;           // 30 seconds
    private static final int PHANTOM_COOLDOWN_TICKS = 1800; // 90 seconds before it can be used again
    // awakened scissors
    private static final int AWAKEN_STRIKE_INTERVAL = 40;
    private static final double AWAKEN_RANGE = 4.5;
    private static final float AWAKEN_DAMAGE = 2.0f;
    public static final double FLOAT_SIDE = 0.9;
    public static final double FLOAT_FRONT = 0.15;
    public static final double FLOAT_HEIGHT = 0.8;
    // ======================================================

    private static final UUID PHANTOM_REACH_UUID = UUID.fromString("3f1c9a52-7d4e-4b8a-9c21-6e5d0a7b1c33");
    public ScissorsItem(Tier tier, int attackDamageModifier, float attackSpeedModifier, Properties properties) {
        super(tier, attackDamageModifier, attackSpeedModifier, properties);
    }
    // ------------------------------------------------------------------ state stored on the stack
    public static boolean isPhantom(ItemStack s) {
        return s.hasTag() && s.getTag().getBoolean("Phantom");
    }
    public static boolean isAwake(ItemStack s) {
        return s.hasTag() && s.getTag().getBoolean("Awake");
    }
    /** Counts a kill. Returns true if this kill woke the scissors up. */
    public static boolean addKill(ItemStack s) {
        CompoundTag t = s.getOrCreateTag();
        int k = t.getInt("Kills") + 1;
        t.putInt("Kills", k);
        if (k >= AWAKEN_KILLS && !t.getBoolean("Awake")) {
            t.putBoolean("Awake", true);
            return true;
        }
        return false;
    }
    public static Vec3 floatTarget(Player p, float partial) {
        double yaw = Math.toRadians(p.getViewYRot(partial));
        double fx = -Math.sin(yaw), fz = Math.cos(yaw);
        return p.getPosition(partial).add(fz * FLOAT_SIDE + fx * FLOAT_FRONT, p.getBbHeight() * FLOAT_HEIGHT, -fx * FLOAT_SIDE + fz * FLOAT_FRONT);
    }
    public static void wake(ServerPlayer p) {
        String result = p.serverLevel().random.nextBoolean() ? "THE SCISSORS STIR. THEY ARE HUNGRY" : "THE TOOL AWAKENS IN YOUR HAND";
        p.displayClientMessage(Component.literal(result).withStyle(Style.EMPTY.withColor(TextColor.parseColor("#C42121"))), true);
        //ArtifactFx.play(p.level(), p.getX(), p.getY(), p.getZ(), SFX, 1.0f, 1.0f);
        if (p.level() instanceof ServerLevel sl) {
            ArtifactFx.stars(sl, p.position().add(0.0, p.getBbHeight() * 0.8, 0.0), 14, 0.25);
        }
    }
    private static boolean canSever(ItemStack stack, ServerLevel level) {
        return !isPhantom(stack) && level.getGameTime() >= stack.getOrCreateTag().getLong("PhantomReady");
    }
    // ------------------------------------------------------------------ glint (0 = normal, 1 = phantom, 2 = ready to sever)
    private static void setGlint(ItemStack stack, int mode) {
        int cur = stack.getOrCreateTag().getInt("GlintMode");
        if (CustomGlint.has(stack) && cur == mode) return;
        stack.getOrCreateTag().putInt("GlintMode", mode);
        int[] colors = switch (mode) {
            case 1 -> new int[]{0xFFCDFFF1, 0xFFFFFFFF};
            case 2 -> new int[]{0xFFFF8A3D, 0xFFFF3C3C};
            default -> new int[]{0xFF87E0C8, 0xFFCDFFF1};
        };
        CustomGlint.write(stack, CustomGlint.AURORA, colors, 1.0f, true, 1.0f, false);
        CustomGlint.setGlowColors(stack, colors);
    }
    @Override
    public @NotNull ItemStack getDefaultInstance() {
        ItemStack stack = super.getDefaultInstance();
        setGlint(stack, 0);
        return stack;
    }
    // ------------------------------------------------------------------ item basics
    @Override
    public @NotNull Multimap<Attribute, AttributeModifier> getAttributeModifiers(@NotNull EquipmentSlot slot, @NotNull ItemStack stack) {
        if (slot != EquipmentSlot.MAINHAND) return super.getAttributeModifiers(slot, stack);
        boolean phantom = isPhantom(stack);
        ImmutableMultimap.Builder<Attribute, AttributeModifier> b = ImmutableMultimap.builder();
        b.put(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Weapon modifier",
                phantom ? PHANTOM_MELEE_BONUS : MELEE_BONUS, AttributeModifier.Operation.ADDITION));
        b.put(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_UUID, "Weapon modifier",
                ATTACK_SPEED_MOD, AttributeModifier.Operation.ADDITION));
        if (phantom) {
            b.put(ForgeMod.ENTITY_REACH.get(), new AttributeModifier(PHANTOM_REACH_UUID, "Phantom reach",
                    PHANTOM_REACH, AttributeModifier.Operation.ADDITION));
        }
        return b.build();
    }
    @Override
    public boolean canPerformAction(@NotNull ItemStack stack, @NotNull ToolAction toolAction) {
        if (toolAction == ToolActions.SWORD_SWEEP) return isPhantom(stack); // only the phantom hand cuts several at once
        return super.canPerformAction(stack, toolAction);
    }
    @Override
    public boolean hurtEnemy(@NotNull ItemStack stack, @NotNull LivingEntity target, @NotNull LivingEntity attacker) {
        boolean r = super.hurtEnemy(stack, target, attacker);
        if (!attacker.level().isClientSide && target.getHealth() <= 0.0f && attacker instanceof ServerPlayer p) {
            if (addKill(stack)) wake(p);
        }
        return r;
    }
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        if (slotChanged) return true;
        return oldStack.getItem() != newStack.getItem();
    }
    @Override
    public @NotNull UseAnim getUseAnimation(@NotNull ItemStack stack) {
        return UseAnim.BOW;
    }
    @Override
    public int getUseDuration(@NotNull ItemStack stack) {
        return 72000;
    }
    @Override
    public @NotNull Component getName(@NotNull ItemStack stack) {
        return Component.translatable(this.getDescriptionId(stack)).withStyle(WKArtifacts.DeltaStyle);
    }
    @Override
    public boolean onEntitySwing(ItemStack stack, LivingEntity entity) {
        Level level = entity.level();
        if (level.isClientSide && entity instanceof Player player) {
            if (player.swingTime == 0 && player.getAttackStrengthScale(0.5F) >= 0.9F) {
                ArtifactFx.play(level, player.getX(), player.getY(), player.getZ(), WKArtifacts.SCISSORS_SWING_NC.get(), 0.8F, 1.1f);
            }
        }
        return super.onEntitySwing(stack, entity);
    }
    @Override
    public void appendHoverText(@NotNull ItemStack stack, Level level, List<Component> tooltip, @NotNull TooltipFlag flag) {
        tooltip.add(Component.translatable("item.wkartifacts.DeltaPeriphery").withStyle(WKArtifacts.DeltaStyle)
                .append(Component.literal("  ").append(Component.translatable("item.wkartifacts.scissors.designation")).withStyle(WKArtifacts.DeltaStyle)));
        tooltip.add(Component.translatable("item.wkartifacts.scissors.desc"));
        if (isPhantom(stack)) {
            tooltip.add(Component.literal("§bPhantom hand"));
        }
        if (isAwake(stack)) {
            tooltip.add(Component.literal("§3Awake"));
        } else {
            int k = stack.hasTag() ? stack.getTag().getInt("Kills") : 0;
            tooltip.add(Component.literal("§7Kills: " + k + "/" + AWAKEN_KILLS));
        }
        super.appendHoverText(stack, level, tooltip, flag);
    }
    @Override
    public boolean isEnchantable(@NotNull ItemStack stack) { return false; }
    @Override
    public boolean isBookEnchantable(ItemStack stack, ItemStack book) { return false; }
    @Override
    public boolean canApplyAtEnchantingTable(ItemStack stack, net.minecraft.world.item.enchantment.Enchantment enchantment) { return false; }
    @Override
    public boolean canBeDepleted() { return false; }
    // ------------------------------------------------------------------ ticking
    @Override
    public void inventoryTick(@NotNull ItemStack stack, @NotNull Level level, @NotNull Entity entity, int slot, boolean selected) {
        if (level.isClientSide) {
            if (!CustomGlint.has(stack)) setGlint(stack, isPhantom(stack) ? 1 : 0);
        } else if (entity instanceof ServerPlayer p && level instanceof ServerLevel sl) {
            CompoundTag t = stack.getOrCreateTag();
            long now = sl.getGameTime();
            // the phantom hand fades
            if (t.getBoolean("Phantom") && now >= t.getLong("PhantomEnd")) {
                t.putBoolean("Phantom", false);
                t.putLong("PhantomReady", now + PHANTOM_COOLDOWN_TICKS);
                p.displayClientMessage(Component.literal("§7The phantom hand fades."), true);
                ArtifactFx.stars(sl, p.position().add(0.0, p.getBbHeight() * 0.7, 0.0), 8, 0.15);
            }

            boolean ready = selected && p.isCrouching() && p.isUsingItem() && p.getUseItem().getItem() == this
                    && p.getTicksUsingItem() >= SEVER_TICKS && canSever(stack, sl);
            setGlint(stack, ready ? 2 : (isPhantom(stack) ? 1 : 0));

            // awakened: floats beside you and strikes anything close
            if (isAwake(stack) && slot >= 0 && slot <= 8) {
                Vec3 floating = floatTarget(p, 1.0f);
                if (now % 10 == 0) {
                    ArtifactFx.stars(sl, floating, 1, 0.03);
                }
                if (now % AWAKEN_STRIKE_INTERVAL == 0) {
                    LivingEntity best = null;
                    double bd = Double.MAX_VALUE;
                    for (Monster m : sl.getEntitiesOfClass(Monster.class, p.getBoundingBox().inflate(AWAKEN_RANGE), LivingEntity::isAlive)) {
                        double d = m.distanceToSqr(p);
                        if (d < bd) {
                            bd = d;
                            best = m;
                        }
                    }
                    if (best != null && best.hurt(sl.damageSources().playerAttack(p), AWAKEN_DAMAGE)) {
                        Vec3 tc = best.position().add(0.0, best.getBbHeight() * 0.5, 0.0);
                        ArtifactFx.deltaLine(sl, floating, tc);
                        ArtifactFx.stars(sl, tc, 4, 0.15);
                        ArtifactFx.play(sl, floating.x, floating.y, floating.z, WKArtifacts.SCISSORS_HIT.get(), 1.0f, 1.0f);
                        if (best.getHealth() <= 0.0f) addKill(stack);
                    }
                }
            }
        }
        super.inventoryTick(stack, level, entity, slot, selected);
    }

    // ------------------------------------------------------------------ use

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, Player player, @NotNull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (PeripheryEvents.peripheryCheck(player, PeripheryEvents.Periphery.RHO)) {
            if (level.isClientSide) {
                player.displayClientMessage(Component.literal("§4NOTHING HERE TO CUT."), true);
            }
            return InteractionResultHolder.fail(stack);
        } else if (PeripheryEvents.peripheryCheck(player, PeripheryEvents.Periphery.values())) {
            if (level.isClientSide) {
                player.displayClientMessage(Component.literal("§cA strange force prevents you from using this."), true);
            }
            return InteractionResultHolder.fail(stack);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void onUseTick(@NotNull Level level, @NotNull LivingEntity entity, @NotNull ItemStack stack, int count) {
        if (!(entity instanceof ServerPlayer p) || !(level instanceof ServerLevel sl)) return;
        // the 2-second mark: the scissors are ready to cut
        if (p.getTicksUsingItem() == SEVER_TICKS && p.isCrouching() && canSever(stack, sl)) {
            //ArtifactFx.play(sl, p.getX(), p.getY(), p.getZ(), SFX, 1.0f, 1.0f);
            ArtifactFx.stars(sl, p.getEyePosition().add(p.getLookAngle().scale(0.7)), 10, 0.2);
        }
    }

    @Override
    public void releaseUsing(@NotNull ItemStack stack, @NotNull Level level, @NotNull LivingEntity entity, int timeLeft) {
        if (level.isClientSide || !(entity instanceof ServerPlayer p) || !(level instanceof ServerLevel sl)) return;
        int ticks = this.getUseDuration(stack) - timeLeft;
        if (ticks < TAP_MAX_TICKS) {
            snip(sl, p, stack);
        } else if (ticks >= SEVER_TICKS && canSever(stack, sl) && p.isCrouching()) {
            sever(sl, p, stack);
        } else {
            throwScissors(sl, p, stack);
        }
    }

    // ------------------------------------------------------------------ snip

    private void snip(ServerLevel sl, ServerPlayer p, ItemStack stack) {
        boolean ph = isPhantom(stack);
        double range = ph ? PHANTOM_SNIP_RANGE : SNIP_RANGE;
        float dmg = ph ? PHANTOM_SNIP_DAMAGE : SNIP_DAMAGE;
        Vec3 eye = p.getEyePosition();
        Vec3 look = p.getLookAngle();

        AABB box = p.getBoundingBox().expandTowards(look.scale(range)).inflate(1.5);
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, box, x -> x != p && x.isAlive())) {
            Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
            double d = to.length();
            if (d < 1.0E-4 || d > range + e.getBbWidth() * 0.5) continue;
            if (to.scale(1.0 / d).dot(look) < SNIP_MIN_DOT) continue;
            if (e.hurt(sl.damageSources().playerAttack(p), dmg)) {
                e.push(look.x * 0.5, 0.2, look.z * 0.5);
                e.hurtMarked = true;
                ArtifactFx.stars(sl, e.getBoundingBox().getCenter(), 6, 0.25);
                if (e.getHealth() <= 0.0f && addKill(stack)) wake(p);
            }
        }

        // the blades "jump out": a fan of lines
        Vec3 hand = eye.add(look.scale(0.7)).add(0.0, -0.25, 0.0);
        Vec3 right = look.cross(new Vec3(0.0, 1.0, 0.0));
        if (right.lengthSqr() > 1.0E-4) {
            right = right.normalize();
            for (int i = -2; i <= 2; i++) {
                Vec3 tip = eye.add(look.scale(range * 0.85)).add(right.scale(i * range * 0.16));
                ArtifactFx.deltaLine(sl, hand, tip);
            }
        }
        sl.playSound(null, p.getX(), p.getY(), p.getZ(),
                (ph ? WKArtifacts.SCISSORS_SWING : WKArtifacts.SCISSORS_SWING_NC).get(),
                SoundSource.PLAYERS, 1.0f, 0.95f + sl.random.nextFloat() * 0.1f);
        p.getCooldowns().addCooldown(this, SNIP_COOLDOWN);
    }
    // ------------------------------------------------------------------ throw
    private void throwScissors(ServerLevel sl, ServerPlayer p, ItemStack stack) {
        ScissorsEntity s = new ScissorsEntity(sl, p, stack.copy());
        s.shootFromRotation(p, p.getXRot(), p.getYRot(), 0.0f, THROW_SPEED, 0.0f);
        sl.addFreshEntity(s);
        ArtifactFx.play(sl, p.getX(), p.getY(), p.getZ(), WKArtifacts.REBAR_THROW.get(), 0.7f, 1.0f);
        SpearEntity.applyRecoil(p, isPhantom(stack) ? PHANTOM_THROW_RECOIL : THROW_RECOIL);
        p.getPersistentData().putInt("WKA_NFTicks", 40); // fall-damage grace for recoil jumps, like the spear
        stack.shrink(1);
        p.getCooldowns().addCooldown(this, THROW_COOLDOWN);
    }
    // ------------------------------------------------------------------ sever (Phantom State)
    private void sever(ServerLevel sl, ServerPlayer p, ItemStack stack) {
        if (p.getHealth() <= PHANTOM_COST + 1.0f) {
            p.displayClientMessage(Component.literal("§cYou are too weak to cut."), true);
            p.getCooldowns().addCooldown(this, 20);
            return;
        }
        p.setHealth(p.getHealth() - PHANTOM_COST); // the price (never lethal)

        CompoundTag t = stack.getOrCreateTag();
        t.putBoolean("Phantom", true);
        t.putLong("PhantomEnd", sl.getGameTime() + PHANTOM_TICKS);
        setGlint(stack, 1);

        Vec3 body = p.position().add(0.0, p.getBbHeight() * 0.6, 0.0);
        sl.sendParticles(ParticleTypes.DAMAGE_INDICATOR, body.x, body.y, body.z, 8, 0.3, 0.4, 0.3, 0.1);
        ArtifactFx.stars(sl, body, 16, 0.3);
        ArtifactFx.play(sl, p.getX(), p.getY(), p.getZ(), WKArtifacts.SCISSORS_SEVER.get(), 1.0f, 1.0f);
        p.displayClientMessage(Component.literal("§3A phantom hand closes around the scissors."), true);
        p.getCooldowns().addCooldown(this, 20);
    }

}