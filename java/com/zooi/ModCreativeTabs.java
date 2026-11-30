package com.zooi.wkartifacts;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegisterEvent;
@Mod.EventBusSubscriber(modid = WKArtifacts.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class ModCreativeTabs {
    @SubscribeEvent
    public static void registerTabs(RegisterEvent event) {
        event.register(net.minecraft.core.registries.Registries.CREATIVE_MODE_TAB, helper -> helper.register(
                new ResourceLocation(WKArtifacts.MOD_ID, "wkartifacts_tab"),
                net.minecraft.world.item.CreativeModeTab.builder()
                        .icon(() -> new ItemStack(WKArtifacts.STRANGE_DISK.get()))
                        .title(Component.translatable("itemGroup.wkartifacts_tab"))
                        .displayItems((parameters, output) -> {
                            output.accept(WKArtifacts.REBAR_SPEAR.get().getDefaultInstance());
                            output.accept(WKArtifacts.SLEDGEHAMMER.get().getDefaultInstance());
                            output.accept(WKArtifacts.CLEAVER.get().getDefaultInstance());
                            output.accept(WKArtifacts.TRANSLOCATOR.get().getDefaultInstance());
                            output.accept(WKArtifacts.BLINK_EYE.get().getDefaultInstance());
                            output.accept(WKArtifacts.TIMEPIECE.get().getDefaultInstance());
                            output.accept(WKArtifacts.GLOVE.get().getDefaultInstance());
                            output.accept(WKArtifacts.REMOTE.get().getDefaultInstance());
                            output.accept(WKArtifacts.RAPIER.get().getDefaultInstance());
                            output.accept(WKArtifacts.SCISSORS.get().getDefaultInstance());
                            output.accept(WKArtifacts.TETHER.get().getDefaultInstance());
                            output.accept(WKArtifacts.ABSENCE.get().getDefaultInstance());
                            output.accept(WKArtifacts.MEAT.get());
                            output.accept(WKArtifacts.REBAR.get());
                            output.accept(WKArtifacts.FOOD_CAN.get());
                            output.accept(WKArtifacts.NOTE.get());
                            output.accept(WKArtifacts.COMPLEX_CIRCUIT.get());
                            output.accept(WKArtifacts.GLYPH_CANVAS.get());
                            output.accept(WKArtifacts.PCR_ITEM.get());
                            output.accept(WKArtifacts.RHO_ALTAR_ITEM.get());
                            output.accept(WKArtifacts.BLESSING_NEEDLES.get().getDefaultInstance());
                            output.accept(WKArtifacts.BLESSING_PARANOIA.get().getDefaultInstance());
                            output.accept(WKArtifacts.BLESSING_TERROR.get().getDefaultInstance());
                            output.accept(WKArtifacts.BLESSING_OVERWHELMED.get().getDefaultInstance());
                            output.accept(WKArtifacts.BLESSING_JUDGEMENT.get().getDefaultInstance());
                            output.accept(WKArtifacts.STRANGE_DISK.get().getDefaultInstance());
                            output.accept(WKArtifacts.DISK_FRAGMENT.get().getDefaultInstance());
                            output.accept(WKArtifacts.ERSATZ_MATTER.get().getDefaultInstance());
                            output.accept(WKArtifacts.DARK_MATTER.get().getDefaultInstance());
                            output.accept(WKArtifacts.SACRIFICIAL_DUE.get().getDefaultInstance());
                            output.accept(WKArtifacts.THE_BETA.get().getDefaultInstance());
                            output.accept(WKArtifacts.MOON_ROCKS.get().getDefaultInstance());
                            output.accept(WKArtifacts.CARABINER.get().getDefaultInstance());
                            output.accept(WKArtifacts.CHALK.get().getDefaultInstance());
                            output.accept(WKArtifacts.EMPLOYEE_ID.get().getDefaultInstance());
                            output.accept(WKArtifacts.MASS_DAMPER.get().getDefaultInstance());
                            output.accept(WKArtifacts.HELMET.get().getDefaultInstance());
                            output.accept(WKArtifacts.CLIMBING_SHOES.get().getDefaultInstance());
                            output.accept(WKArtifacts.YEARNING_PHOTO.get().getDefaultInstance());
                            output.accept(WKArtifacts.TRINKET_GOLD_NUGGET.get().getDefaultInstance());
                            output.accept(WKArtifacts.CALMING_BUDDY.get().getDefaultInstance());
                            output.accept(WKArtifacts.HEAD_LAMP.get().getDefaultInstance());
                            output.accept(WKArtifacts.POUCH.get().getDefaultInstance());
                            output.accept(WKArtifacts.PULSE_PUMP.get().getDefaultInstance());
                        })
                        .build()
        ));
    }
}