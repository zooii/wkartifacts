package com.zooi.wkartifacts;
import com.mojang.serialization.Codec;
import com.zooi.wkartifacts.block.GlyphCanvasBlock;
import com.zooi.wkartifacts.block.PCRBlock;
import com.zooi.wkartifacts.block.PCRPortalBlock;
import com.zooi.wkartifacts.block.RhoAltarBlock;
import com.zooi.wkartifacts.block.entity.GlyphCanvasBlockEntity;
import com.zooi.wkartifacts.block.entity.PCRBlockEntity;
import com.zooi.wkartifacts.block.entity.PCRPortalBlockEntity;
import com.zooi.wkartifacts.block.entity.RhoAltarBlockEntity;
import com.zooi.wkartifacts.entity.*;
import com.zooi.wkartifacts.item.*;
import com.zooi.wkartifacts.loot.AddTableLootModifier;
import com.zooi.wkartifacts.menu.PCRMenu;
import com.zooi.wkartifacts.network.NetworkHandler;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.jetbrains.annotations.Nullable;

import java.util.List;

@Mod(WKArtifacts.MOD_ID)
public class WKArtifacts {
    // --- AUX/MISC ---
    public static final String MOD_ID = "wkartifacts";
    public static final Style DeltaStyle = Style.EMPTY.withColor(TextColor.parseColor("#4FFFD3"));
    public static final Style EyeStyle = Style.EMPTY.withColor(TextColor.parseColor("#FF7C7C"));
    public static final Style ThetaStyle = Style.EMPTY.withColor(TextColor.parseColor("#372F77"));
    public static final Style RhoStyle = Style.EMPTY.withColor(TextColor.parseColor("#AA0000"));
    public static final List<String> DELTA_ARTIFACTS = List.of("glove", "timepiece", "remote", "rapier", "scissors", "tether");
    public static final List<String> RHO_ARTIFACTS = List.of("return_rebar", "cleaver", "translocator", "sledgehammer");
    public static final List<String> THETA_ARTIFACTS = List.of("absence");
    // --- REGISTRIES ---
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, MOD_ID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, MOD_ID);
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, MOD_ID);
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, MOD_ID);
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, MOD_ID);
    public static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, MOD_ID);
    public static final DeferredRegister<Codec<? extends IGlobalLootModifier>> LOOT_MODIFIER_SERIALIZERS = DeferredRegister.create(ForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, MOD_ID);
    // --- BLOCKS ---
    public static final RegistryObject<Block> GLYPH_CANVAS_BLOCK = BLOCKS.register("glyph_canvas",
            () -> new GlyphCanvasBlock(BlockBehaviour.Properties.of().noCollission().instabreak()));
    public static final RegistryObject<Block> PCR_BLOCK = BLOCKS.register("pcr",
            () -> new PCRBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .instrument(NoteBlockInstrument.IRON_XYLOPHONE)
                    .requiresCorrectToolForDrops()
                    .strength(5.0F, 6.0F)));
    public static final RegistryObject<Block> RHO_ALTAR = BLOCKS.register("rho_altar",
            () -> new RhoAltarBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .instrument(NoteBlockInstrument.IRON_XYLOPHONE)
                    .requiresCorrectToolForDrops()
                    .strength(5.0F, 6.0F)));
    public static final RegistryObject<Block> PCR_PORTAL_BLOCK = BLOCKS.register("pcr_portal",
            () -> new PCRPortalBlock(BlockBehaviour.Properties.of().noCollission().strength(3.0F, 6.0F).noLootTable().lightLevel(s -> 15)));
    // --- BLOCK ENTITIES ---
    public static final RegistryObject<BlockEntityType<GlyphCanvasBlockEntity>> GLYPH_CANVAS_BE =
            BLOCK_ENTITIES.register("glyph_canvas_be",
                    () -> BlockEntityType.Builder.of(GlyphCanvasBlockEntity::new, GLYPH_CANVAS_BLOCK.get()).build(null));
    public static final RegistryObject<BlockEntityType<PCRBlockEntity>> PCR_BE =
            BLOCK_ENTITIES.register("pcr_be",
                    () -> BlockEntityType.Builder.of(PCRBlockEntity::new, PCR_BLOCK.get()).build(null));
    public static final RegistryObject<BlockEntityType<PCRPortalBlockEntity>> PCR_PORTAL_BE =
            BLOCK_ENTITIES.register("pcr_portal_be",
                    () -> BlockEntityType.Builder.of(PCRPortalBlockEntity::new, PCR_PORTAL_BLOCK.get()).build(null));
    public static final RegistryObject<BlockEntityType<RhoAltarBlockEntity>> RHO_ALTAR_BE =
            BLOCK_ENTITIES.register("rho_altar_br",
                    () -> BlockEntityType.Builder.of(RhoAltarBlockEntity::new, RHO_ALTAR.get()).build(null));
    // --- MENUS ---
    public static final RegistryObject<MenuType<PCRMenu>> PCR_MENU = MENUS.register("pcr_menu",
            () -> IForgeMenuType.create(PCRMenu::new));
    // --- ITEMS ---
    public static final RegistryObject<Item> TRANSLOCATOR = ITEMS.register("translocator",
            () -> new TranslocatorItem(new Item.Properties().stacksTo(1).fireResistant()));
    public static final RegistryObject<Item> REBAR_SPEAR = ITEMS.register("return_rebar",
            () -> new RebarSpearItem(Tiers.DIAMOND, 5, -3.0F, new Item.Properties().fireResistant()));
    public static final RegistryObject<Item> SLEDGEHAMMER = ITEMS.register("sledgehammer",
            () -> new SledgehammerItem(Tiers.DIAMOND, 6, -3.5F, new Item.Properties().fireResistant()));
    public static final RegistryObject<Item> TIMEPIECE = ITEMS.register("timepiece",
            () -> new TimepieceItem(new Item.Properties().stacksTo(1).fireResistant()));
    public static final RegistryObject<Item> GLOVE = ITEMS.register("glove",
            () -> new GloveItem(new Item.Properties().stacksTo(1).fireResistant()));
    public static final RegistryObject<Item> REMOTE = ITEMS.register("remote",
            () -> new RemoteItem(new Item.Properties().stacksTo(1).fireResistant()));
    public static final RegistryObject<Item> RAPIER = ITEMS.register("rapier",
            () -> new RapierItem(Tiers.DIAMOND, 4, -2.2F, new Item.Properties().fireResistant()));
    public static final RegistryObject<Item> SCISSORS = ITEMS.register("scissors",
            () -> new ScissorsItem(Tiers.DIAMOND, 4, -2.2F, new Item.Properties().fireResistant()));
    public static final RegistryObject<Item> ABSENCE = ITEMS.register("absence",
            () -> new AbsenceItem(new Item.Properties().stacksTo(1).fireResistant()));
    public static final RegistryObject<Item> CLEAVER = ITEMS.register("cleaver",
            () -> new CleaverItem(Tiers.DIAMOND, 4, -2.6F, new Item.Properties().fireResistant()));
    public static final RegistryObject<Item> TETHER = ITEMS.register("tether",
            () -> new TetherItem(new Item.Properties().stacksTo(1).fireResistant()));
    public static final RegistryObject<Item> GLYPH_CANVAS = ITEMS.register("glyph_canvas",
            () -> new GlyphCanvasItem(new Item.Properties().stacksTo(16).fireResistant()));
    public static final RegistryObject<Item> PCR_ITEM = ITEMS.register("pcr",
            () -> new BlockItem(PCR_BLOCK.get(), new Item.Properties()));
    public static final RegistryObject<Item> RHO_ALTAR_ITEM = ITEMS.register("rho_altar",
            () -> new BlockItem(RHO_ALTAR.get(), new Item.Properties().fireResistant()));
    public static final RegistryObject<Item> REBAR = ITEMS.register("rebar",
            () -> new RebarItem(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> REMOTE_REBAR = ITEMS.register("remote_rebar",
            () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> BLINK_EYE = ITEMS.register("blink_eye",
            () -> new BlinkEyeItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> MEAT = ITEMS.register("meat",
            () -> new MeatItem(new Item.Properties()));
    public static final RegistryObject<Item> FOOD_CAN = ITEMS.register("food_can",
            () -> new FoodCanItem(new Item.Properties()));
    public static final RegistryObject<Item> NOTE = ITEMS.register("note",
            () -> new NoteItem(new Item.Properties()));

    public static final RegistryObject<Item> THE_BETA = ITEMS.register("the_beta", () -> new TrinketItem(TrinketItem.TrinketType.THE_BETA, new Item.Properties()));
    public static final RegistryObject<Item> MOON_ROCKS = ITEMS.register("moon_rocks", () -> new TrinketItem(TrinketItem.TrinketType.MOON_ROCKS, new Item.Properties()));
    public static final RegistryObject<Item> CARABINER = ITEMS.register("carabiner", () -> new TrinketItem(TrinketItem.TrinketType.CARABINER, new Item.Properties()));
    public static final RegistryObject<Item> CHALK = ITEMS.register("chalk", () -> new TrinketItem(TrinketItem.TrinketType.CHALK, new Item.Properties()));
    public static final RegistryObject<Item> EMPLOYEE_ID = ITEMS.register("employee_id", () -> new TrinketItem(TrinketItem.TrinketType.EMPLOYEE_ID, new Item.Properties()));
    public static final RegistryObject<Item> MASS_DAMPER = ITEMS.register("mass_damper", () -> new TrinketItem(TrinketItem.TrinketType.MASS_DAMPER, new Item.Properties()));
    public static final RegistryObject<Item> HELMET = ITEMS.register("helmet", () -> new TrinketItem(TrinketItem.TrinketType.HELMET, new Item.Properties()));
    public static final RegistryObject<Item> CLIMBING_SHOES = ITEMS.register("climbing_shoes", () -> new TrinketItem(TrinketItem.TrinketType.CLIMBING_SHOES, new Item.Properties()));
    public static final RegistryObject<Item> YEARNING_PHOTO = ITEMS.register("yearning_photo", () -> new TrinketItem(TrinketItem.TrinketType.YEARNING_PHOTO, new Item.Properties()));
    public static final RegistryObject<Item> TRINKET_GOLD_NUGGET = ITEMS.register("trinket_gold_nugget", () -> new TrinketItem(TrinketItem.TrinketType.TRINKET_GOLD_NUGGET, new Item.Properties()));
    public static final RegistryObject<Item> CALMING_BUDDY = ITEMS.register("calming_buddy", () -> new TrinketItem(TrinketItem.TrinketType.CALMING_BUDDY, new Item.Properties()));
    public static final RegistryObject<Item> HEAD_LAMP = ITEMS.register("head_lamp", () -> new TrinketItem(TrinketItem.TrinketType.HEAD_LAMP, new Item.Properties()));
    public static final RegistryObject<Item> POUCH = ITEMS.register("trinket_pouch", () -> new PouchItem(new Item.Properties(), TrinketItem.TrinketType.TRINKET_POUCH));
    public static final RegistryObject<Item> PULSE_PUMP = ITEMS.register("pulse_pump", () -> new TrinketItem(TrinketItem.TrinketType.PULSE_PUMP, new Item.Properties()));

    public static final RegistryObject<Item> BLESSING_NEEDLES = ITEMS.register("blessing_needles", () -> new RhoBlessingItem(new Item.Properties(), RhoBlessingItem.BlessingType.NEEDLES));
    public static final RegistryObject<Item> BLESSING_PARANOIA = ITEMS.register("blessing_paranoia", () -> new RhoBlessingItem(new Item.Properties(), RhoBlessingItem.BlessingType.PARANOIA));
    public static final RegistryObject<Item> BLESSING_TERROR = ITEMS.register("blessing_terror", () -> new RhoBlessingItem(new Item.Properties(), RhoBlessingItem.BlessingType.TERROR));
    public static final RegistryObject<Item> BLESSING_OVERWHELMED = ITEMS.register("blessing_overwhelmed", () -> new RhoBlessingItem(new Item.Properties(), RhoBlessingItem.BlessingType.OVERWHELMED));
    public static final RegistryObject<Item> BLESSING_JUDGEMENT = ITEMS.register("blessing_judgement", () -> new RhoBlessingItem(new Item.Properties(), RhoBlessingItem.BlessingType.JUDGEMENT));

    public static final RegistryObject<Item> STRANGE_DISK = ITEMS.register("strange_disk", () -> new PeripheryMaterialItem(PeripheryMaterialItem.MaterialType.STRANGE_DISK, new Item.Properties()));
    public static final RegistryObject<Item> COMPLEX_CIRCUIT = ITEMS.register("complex_circuit", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> DISK_FRAGMENT = ITEMS.register("disk_fragment", () -> new PeripheryMaterialItem(PeripheryMaterialItem.MaterialType.STRANGE_DISK, new Item.Properties()));
    public static final RegistryObject<Item> ERSATZ_MATTER = ITEMS.register("ersatz_matter", () -> new PeripheryMaterialItem(PeripheryMaterialItem.MaterialType.ERSATZ_MATTER, new Item.Properties()));
    public static final RegistryObject<Item> DARK_MATTER = ITEMS.register("dark_matter", () -> new PeripheryMaterialItem(PeripheryMaterialItem.MaterialType.DARK_MATTER, new Item.Properties()));
    public static final RegistryObject<Item> SACRIFICIAL_DUE = ITEMS.register("sacrificial_due", () -> new PeripheryMaterialItem(PeripheryMaterialItem.MaterialType.SACRIFICIAL_DUE, new Item.Properties()));
    // --- ENTITIES ---
    public static final RegistryObject<EntityType<SpearEntity>> SPEAR_ENTITY = ENTITY_TYPES.register("spear_entity",
            () -> EntityType.Builder.<SpearEntity>of(SpearEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    .clientTrackingRange(4)
                    .updateInterval(20)
                    .build("spear_entity"));
    public static final RegistryObject<EntityType<ScissorsEntity>> SCISSORS_ENTITY = ENTITY_TYPES.register("scissors",
            () -> EntityType.Builder.<ScissorsEntity>of(ScissorsEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    .clientTrackingRange(4)
                    .updateInterval(1)
                    .build("scissors"));
    public static final RegistryObject<EntityType<RebarEntity>> REBAR_ENTITY = ENTITY_TYPES.register("rebar_entity",
            () -> EntityType.Builder.<RebarEntity>of(RebarEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    .clientTrackingRange(4)
                    .updateInterval(20)
                    .build("rebar_entity"));
    public static final RegistryObject<EntityType<RemoteNodeEntity>> REMOTE_NODE_ENTITY = ENTITY_TYPES.register("remote_node",
            () -> EntityType.Builder.<RemoteNodeEntity>of(RemoteNodeEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    .clientTrackingRange(8)
                    .updateInterval(1)
                    .build("remote_node"));
    public static final RegistryObject<EntityType<RemoteRebarEntity>> REMOTE_REBAR_ENTITY = ENTITY_TYPES.register("remote_rebar",
            () -> EntityType.Builder.<RemoteRebarEntity>of(RemoteRebarEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    .clientTrackingRange(8)
                    .updateInterval(20)
                    .build("remote_rebar"));
    // --- SOUNDS ---
    public static final RegistryObject<SoundEvent> TRANSLOCATOR_START = registerSound("translocator_start");
    public static final RegistryObject<SoundEvent> TRANSLOCATOR_LOOP = registerSound("translocator_loop");
    public static final RegistryObject<SoundEvent> TRANSLOCATOR_USE = registerSound("translocator_use");
    public static final RegistryObject<SoundEvent> TRANSLOCATOR_EMPTY = registerSound("translocator_empty");
    public static final RegistryObject<SoundEvent> TRANSLOCATOR_READY = registerSound("translocator_ready");
    public static final RegistryObject<SoundEvent> TRANSLOCATOR_GIB = registerSound("translocator_gib");
    public static final RegistryObject<SoundEvent> TRANSLOCATOR_FRAG_READY = registerSound("translocator_frag_ready");
    public static final RegistryObject<SoundEvent> SLEDGEHAMMER_SWING = registerSound("sledgehammer_swing");
    public static final RegistryObject<SoundEvent> SLEDGEHAMMER_HIT_HEAVY = registerSound("sledgehammer_hit_heavy");
    public static final RegistryObject<SoundEvent> SLEDGEHAMMER_HIT_LIGHT = registerSound("sledgehammer_hit_light");
    public static final RegistryObject<SoundEvent> SLEDGEHAMMER_HIT_FRACTURE = registerSound("sledgehammer_hit_fracture");
    public static final RegistryObject<SoundEvent> SLEDGEHAMMER_RIFT_TEAR = registerSound("sledgehammer_rift_tear");
    public static final RegistryObject<SoundEvent> SLEDGEHAMMER_RIFT_TRAVERSE = registerSound("sledgehammer_rift_traverse");
    public static final RegistryObject<SoundEvent> REBAR_THROW = registerSound("rebar_throw");
    public static final RegistryObject<SoundEvent> SPEAR_THROW = registerSound("spear_throw");
    public static final RegistryObject<SoundEvent> REBAR_CATCH = registerSound("rebar_catch");
    public static final RegistryObject<SoundEvent> REBAR_CALLBACK_LOOP = registerSound("rebar_callback_loop");
    public static final RegistryObject<SoundEvent> REBAR_IMPACT = registerSound("rebar_impact");
    public static final RegistryObject<SoundEvent> REBAR_RICOCHET = registerSound("rebar_ricochet");
    public static final RegistryObject<SoundEvent> TIMEPIECE_ACTIVE_LOOP = registerSound("timepiece_active_loop");
    public static final RegistryObject<SoundEvent> TIMEPIECE_EMPTY = registerSound("timepiece_empty");
    public static final RegistryObject<SoundEvent> TIMEPIECE_TOGGLE = registerSound("timepiece_toggle");
    public static final RegistryObject<SoundEvent> TIMEPIECE_TOGGLE_OFF = registerSound("timepiece_toggle_off");
    public static final RegistryObject<SoundEvent> GLOVE_ACTIVATE = registerSound("eva_glove_activate");
    public static final RegistryObject<SoundEvent> GLOVE_DEACTIVATE = registerSound("eva_glove_deactivate");
    public static final RegistryObject<SoundEvent> GLOVE_LOWCHARGE = registerSound("eva_glove_lowcharge");
    public static final RegistryObject<SoundEvent> GLOVE_RECHARGED = registerSound("eva_glove_recharged");
    public static final RegistryObject<SoundEvent> REMOTE_ACTIVATE = registerSound("remote_activate");
    public static final RegistryObject<SoundEvent> REMOTE_RECHARGE = registerSound("remote_recharge");
    public static final RegistryObject<SoundEvent> REMOTE_ACTIVE_LOOP = registerSound("remote_active_loop");
    public static final RegistryObject<SoundEvent> REMOTE_NODE_LOOP = registerSound("remote_node_loop");
    public static final RegistryObject<SoundEvent> REMOTE_EMPTY = registerSound("remote_empty");
    public static final RegistryObject<SoundEvent> REMOTE_REBAR_THROW = registerSound("remote_rebar_throw");
    public static final RegistryObject<SoundEvent> RAPIER_SWING = registerSound("rapier_swing");
    public static final RegistryObject<SoundEvent> RAPIER_POGO = registerSound("rapier_pogo");
    public static final RegistryObject<SoundEvent> RAPIER_CHARGE_LOOP = registerSound("rapier_charge_loop");
    public static final RegistryObject<SoundEvent> RAPIER_CHARGE = registerSound("rapier_chargedash");
    public static final RegistryObject<SoundEvent> CLEAVER_HIT = registerSound("cleaver_hit");
    public static final RegistryObject<SoundEvent> CLEAVER_LASTHIT = registerSound("cleaver_lasthit");
    public static final RegistryObject<SoundEvent> CLEAVER_MEAT_EAT = registerSound("cleaver_meat_eat");
    public static final RegistryObject<SoundEvent> CLEAVER_PROC = registerSound("cleaver_proc");
    public static final RegistryObject<SoundEvent> CLEAVER_SWING = registerSound("cleaver_swing");
    public static final RegistryObject<SoundEvent> SCISSORS_FLYING_LOOP = registerSound("scissors_flying_loop");
    public static final RegistryObject<SoundEvent> SCISSORS_LOITERING_LOOP = registerSound("scissors_loitering_loop");
    public static final RegistryObject<SoundEvent> SCISSORS_RETURNING = registerSound("scissors_returning");
    public static final RegistryObject<SoundEvent> SCISSORS_RETURN_CATCH = registerSound("scissors_return_catch");
    public static final RegistryObject<SoundEvent> SCISSORS_SWING_NC = registerSound("scissors_swing_nc");
    public static final RegistryObject<SoundEvent> SCISSORS_SWING = registerSound("scissors_swing");
    public static final RegistryObject<SoundEvent> SCISSORS_SEVER = registerSound("scissors_sever");
    public static final RegistryObject<SoundEvent> SCISSORS_HIT = registerSound("scissors_hit");
    public static final RegistryObject<SoundEvent> TETHER_STRAIN_LOOP = registerSound("tether_strain_loop");
    public static final RegistryObject<SoundEvent> TETHER_BREAKOFF = registerSound("tether_breakoff");
    public static final RegistryObject<SoundEvent> TETHER_HOOK = registerSound("tether_hook");
    public static final RegistryObject<SoundEvent> ABSENCE_PHASE = registerSound("absence_phase");
    public static final RegistryObject<SoundEvent> ABSENCE_PHASE_OTHER = registerSound("absence_phase_other");
    public static final RegistryObject<SoundEvent> CB_ACTIVATE = registerSound("cb_activate");
    public static final RegistryObject<SoundEvent> PP_CHARGE = registerSound("pp_charge");
    public static final RegistryObject<SoundEvent> BLINK_EYE_USE = registerSound("blink_eye_use");
    public static final RegistryObject<SoundEvent> BLINK_EYE_START = registerSound("blink_eye_start");
    public static final RegistryObject<SoundEvent> BLINK_EYE_DESTROY = registerSound("blink_eye_destroy");
    public static final RegistryObject<SoundEvent> BLINK_EYE_LOOP = registerSound("blink_eye_loop");
    public static final RegistryObject<SoundEvent> FOOD_CAN_EAT = registerSound("food_can_eat");
    public static final RegistryObject<SoundEvent> PCR_BREAKDOWN = registerSound("pcr_breakdown");
    public static final RegistryObject<SoundEvent> PCR_PORTAL = registerSound("pcr_portal");
    public static final RegistryObject<SoundEvent> PCR_PORTAL_LOOP = registerSound("pcr_portal_loop");
    public static final RegistryObject<SoundEvent> PCR_MONOLITH_PORTAL_LOOP = registerSound("pcr_monolith_portal_loop");
    public static final RegistryObject<SoundEvent> PCR_DISCHARGE = registerSound("pcr_discharge");
    public static final RegistryObject<SoundEvent> PCR_ERROR = registerSound("pcr_error");
    public static final RegistryObject<SoundEvent> RHO_ALTAR_ACTIVATE = registerSound("rho_altar_activate");
    public static final RegistryObject<SoundEvent> RHO_ALTAR_CONSUME = registerSound("rho_altar_consume");
    public static final RegistryObject<SoundEvent> RHO_ALTAR_REJECT = registerSound("rho_altar_reject");
    public static final RegistryObject<SoundEvent> PERIPHERY_DELTA_LOOP = registerSound("periphery_delta_loop");
    public static final RegistryObject<SoundEvent> PERIPHERY_RHO_LOOP = registerSound("periphery_rho_loop");
    public static final RegistryObject<SoundEvent> DOUBLE_JUMP = registerSound("blessing_double_jump");
    public static final RegistryObject<SoundEvent> BLESSING_DOUBLE_JUMP_CHARGE = registerSound("blessing_double_jump_charge");
    public static final RegistryObject<SoundEvent> BLESSING_JUDGEMENT_ACTIVATE = registerSound("blessing_judgement_activate");
    public static final RegistryObject<SoundEvent> BLESSING_JUDGEMENT_FLAP = registerSound("blessing_judgement_flap");
    public static final RegistryObject<SoundEvent> DAMAGE_NON_AXIAL = registerSound("damage_non_axial");
    public static final RegistryObject<SoundEvent> COMP_KEYPRESS = registerSound("comp_keypress");
    public static final RegistryObject<SoundEvent> COMP_STARTUP = registerSound("comp_startup");
    public static final RegistryObject<SoundEvent> SILENT = registerSound("silent");
    private static RegistryObject<SoundEvent> registerSound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(MOD_ID, name)));
    }
    // --- PARTICLES ---
    public static final RegistryObject<SimpleParticleType> STAR_PARTICLE = PARTICLES.register("star", () -> new SimpleParticleType(true));
    public static final RegistryObject<SimpleParticleType> STAR_VOID_PARTICLE = PARTICLES.register("star_void", () -> new SimpleParticleType(true));
    public static final RegistryObject<SimpleParticleType> BLOOD_PARTICLE = PARTICLES.register("blood", () -> new SimpleParticleType(true));
    public static final RegistryObject<SimpleParticleType> SPARK_PARTICLE = PARTICLES.register("spark", () -> new SimpleParticleType(true));
    public static final RegistryObject<SimpleParticleType> ARC_PARTICLE = PARTICLES.register("arc", () -> new SimpleParticleType(true));
    public static final RegistryObject<SimpleParticleType> DELTA_ARC_PARTICLE = PARTICLES.register("delta_arc", () -> new SimpleParticleType(true));
    public static final RegistryObject<SimpleParticleType> WHITE_LINE_PARTICLE = PARTICLES.register("white_line", () -> new SimpleParticleType(true));
    public static final RegistryObject<SimpleParticleType> PINK_LINE_PARTICLE = PARTICLES.register("pink_line", () -> new SimpleParticleType(true));
    public static final RegistryObject<SimpleParticleType> THETA_LINE_PARTICLE = PARTICLES.register("theta_line", () -> new SimpleParticleType(true));
    public static final RegistryObject<SimpleParticleType> DELTA_BLEND_LINE_PARTICLE = PARTICLES.register("delta_blend_line", () -> new SimpleParticleType(true));
    public static final RegistryObject<SimpleParticleType> REMOTE_NODE_PARTICLE = PARTICLES.register("remote_node", () -> new SimpleParticleType(true));
    public static final RegistryObject<SimpleParticleType> DELTA_LINE_PARTICLE = PARTICLES.register("delta_line", () -> new SimpleParticleType(true));
    public static final RegistryObject<SimpleParticleType> RHO_LINE_PARTICLE = PARTICLES.register("rho_line", () -> new SimpleParticleType(true));
    public static final RegistryObject<SimpleParticleType> GLYPH_PARTICLE = PARTICLES.register("glyph", () -> new SimpleParticleType(true));
    public static final RegistryObject<SimpleParticleType> FRACTURE_BEACON_PARTICLE = PARTICLES.register("fracture_beacon", () -> new SimpleParticleType(false));
    // --- LOOT TABLE ---
    public static final RegistryObject<Codec<AddTableLootModifier>> ADD_TABLE =
            LOOT_MODIFIER_SERIALIZERS.register("add_table", AddTableLootModifier.CODEC);
    // --- DAMAGE TYPES --- byen = by entity
    public static final ResourceKey<DamageType> NON_AXIAL = ResourceKey.create(Registries.DAMAGE_TYPE,new ResourceLocation(MOD_ID, "non_axial"));
    public static final ResourceKey<DamageType> NON_AXIAL_BYEN = ResourceKey.create(Registries.DAMAGE_TYPE,new ResourceLocation(MOD_ID, "non_axial_byen"));
    public static final ResourceKey<DamageType> VOIDED = ResourceKey.create(Registries.DAMAGE_TYPE,new ResourceLocation(MOD_ID, "voided"));
    public static final ResourceKey<DamageType> VOIDED_BYEN = ResourceKey.create(Registries.DAMAGE_TYPE,new ResourceLocation(MOD_ID, "voided_byen"));
    public static final ResourceKey<DamageType> TELEFRAGGED = ResourceKey.create(Registries.DAMAGE_TYPE,new ResourceLocation(MOD_ID, "telefrag"));
    public static final ResourceKey<DamageType> TELEFRAGGED_BYEN = ResourceKey.create(Registries.DAMAGE_TYPE,new ResourceLocation(MOD_ID, "telefrag_byen"));
    public static DamageSource nonAxial(Level level) {
        return new DamageSource(
                level.registryAccess()
                        .registryOrThrow(net.minecraft.core.registries.Registries.DAMAGE_TYPE)
                        .getHolderOrThrow(WKArtifacts.NON_AXIAL)
        );
    }
    public static DamageSource nonAxial(Level level, Entity attacker) {
        return new DamageSource(
                level.registryAccess()
                        .registryOrThrow(net.minecraft.core.registries.Registries.DAMAGE_TYPE)
                        .getHolderOrThrow(WKArtifacts.NON_AXIAL_BYEN),
                attacker
        );
    }
    public static DamageSource voided(Level level) {
        return new DamageSource(
                level.registryAccess()
                        .registryOrThrow(net.minecraft.core.registries.Registries.DAMAGE_TYPE)
                        .getHolderOrThrow(WKArtifacts.VOIDED)
        );
    }
    public static DamageSource voided(Level level, Entity attacker) {
        return new DamageSource(
                level.registryAccess()
                        .registryOrThrow(net.minecraft.core.registries.Registries.DAMAGE_TYPE)
                        .getHolderOrThrow(WKArtifacts.VOIDED_BYEN),
                attacker
        );
    }
    public static DamageSource telefragged(Level level) {
        return new DamageSource(
                level.registryAccess()
                        .registryOrThrow(net.minecraft.core.registries.Registries.DAMAGE_TYPE)
                        .getHolderOrThrow(WKArtifacts.TELEFRAGGED)
        );
    }
    public static DamageSource telefragged(Level level, Entity attacker) {
        return new DamageSource(
                level.registryAccess()
                        .registryOrThrow(net.minecraft.core.registries.Registries.DAMAGE_TYPE)
                        .getHolderOrThrow(WKArtifacts.TELEFRAGGED_BYEN),
                attacker
        );
    }
    // --- DIMENSIONS ---
    // Delta
    public static final ResourceKey<Level> DELTA_KEY = ResourceKey.create(Registries.DIMENSION,new ResourceLocation(MOD_ID, "delta"));
    public static final ResourceKey<DimensionType> DELTA_TYPE = ResourceKey.create(Registries.DIMENSION_TYPE,new ResourceLocation(MOD_ID, "delta"));
    // Rho
    public static final ResourceKey<Level> RHO_KEY = ResourceKey.create(Registries.DIMENSION,new ResourceLocation(MOD_ID, "rho"));
    public static final ResourceKey<DimensionType> RHO_TYPE = ResourceKey.create(Registries.DIMENSION_TYPE,new ResourceLocation(MOD_ID, "rho"));
    // Theta
    public static final ResourceKey<Level> THETA_KEY = ResourceKey.create(Registries.DIMENSION,new ResourceLocation(MOD_ID, "theta"));
    public static final ResourceKey<DimensionType> THETA_TYPE = ResourceKey.create(Registries.DIMENSION_TYPE,new ResourceLocation(MOD_ID, "theta"));
    // --- CONSTRUCTOR ---
    public WKArtifacts() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        LOOT_MODIFIER_SERIALIZERS.register(modEventBus);
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        BLOCK_ENTITIES.register(modEventBus);
        ENTITY_TYPES.register(modEventBus);
        SOUNDS.register(modEventBus);
        PARTICLES.register(modEventBus);
        MENUS.register(modEventBus);
        NetworkHandler.register();
    }
}