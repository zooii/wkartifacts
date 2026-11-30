package com.zooi.wkartifacts;
import com.zooi.wkartifacts.client.*;
import com.zooi.wkartifacts.client.gui.PCRScreen;
import com.zooi.wkartifacts.client.render.*;
import com.zooi.wkartifacts.event.TrinketEvents;
import com.zooi.wkartifacts.item.NoteItem;
import com.zooi.wkartifacts.item.RemoteItem;
import com.zooi.wkartifacts.client.model.node;
import com.zooi.wkartifacts.particle.*;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
@Mod.EventBusSubscriber(modid = WKArtifacts.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientSetup {
    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(WKArtifacts.PCR_MENU.get(), PCRScreen::new);
            ItemProperties.register(WKArtifacts.TRANSLOCATOR.get(), new ResourceLocation(WKArtifacts.MOD_ID,"translocator_cooldown"),
                    (stack, level, entity, seed) -> {
                        if (entity instanceof Player player) {
                            if (player.getCooldowns().isOnCooldown(stack.getItem())) {
                                return 1.0F;
                            }
                        }
                        return 0.0F;
                    });
            ItemProperties.register(WKArtifacts.REBAR_SPEAR.get(), new ResourceLocation(WKArtifacts.MOD_ID, "return_rebar_using"),
                    (stack, level, entity, seed) -> {
                        if (entity != null && entity.isUsingItem() && entity.getUseItem() == stack) {
                            return 1.0F;
                        }
                        return 0.0F;
                    });
            ItemProperties.register(WKArtifacts.TRANSLOCATOR.get(), new ResourceLocation(WKArtifacts.MOD_ID,"translocator_using"),
                    (stack, level, entity, seed) -> {
                        if (entity != null && entity.isUsingItem() && entity.getUseItem() == stack) {
                            return 1.0F;
                        }
                        return 0.0F;
                    });
            ItemProperties.register(WKArtifacts.GLOVE.get(), new ResourceLocation(WKArtifacts.MOD_ID,"glove_offhand"),
                    (stack, level, entity, seed) -> {
                        if (entity != null && entity.getOffhandItem() == stack) {
                            return 1.0F;
                        }
                        return 0.0F;
                    }
            );
            ItemProperties.register(WKArtifacts.TIMEPIECE.get(), new ResourceLocation(WKArtifacts.MOD_ID,"timepiece_damage"),
                    (stack, level, entity, seed) -> {
                        if (stack.isEmpty()) return 0.0F;
                        return (float) stack.getDamageValue() / (float) stack.getMaxDamage();
                    }
            );
            ItemProperties.register(WKArtifacts.REMOTE.get(), new ResourceLocation(WKArtifacts.MOD_ID,"remote_charges"),
                    (stack, level, entity, seed) ->
                            RemoteItem.getCharges(stack) / 4.0F
            );
            ItemProperties.register(WKArtifacts.REMOTE.get(), new ResourceLocation(WKArtifacts.MOD_ID,"remote_active"),
                    (stack, level, entity, seed) -> {
                        if (entity != null && entity.isUsingItem() && entity.getUseItem() == stack) {
                            return 1.0F;
                        }
                        return 0.0F;
            });
            ItemProperties.register(WKArtifacts.RAPIER.get(), new ResourceLocation(WKArtifacts.MOD_ID,"rapier_using"),
                    (stack, level, entity, seed) -> {
                        if (entity != null && entity.isUsingItem() && entity.getUseItem() == stack) {
                            return 1.0F;
                        }
                        return 0.0F;
            });
            ItemProperties.register(WKArtifacts.NOTE.get(), new ResourceLocation(WKArtifacts.MOD_ID, "written"),
                    (stack, level, entity, seed) -> NoteItem.isWritten(stack) ? 1.0F : 0.0F
            );
            ItemProperties.register(WKArtifacts.TETHER.get(), new ResourceLocation(WKArtifacts.MOD_ID, "rope_used"),
                    (stack, level ,entity ,seed ) -> TetherRenderer.ropeUsed(entity)
            );
            ItemProperties.register(WKArtifacts.PULSE_PUMP.get(), new ResourceLocation(WKArtifacts.MOD_ID, "cranking"),
                    (stack, level, entity, seed) -> {
                        if (entity instanceof Player player && player.getCooldowns().isOnCooldown(stack.getItem())) {
                            return 1.0F;
                        }
                        return 0.0F;
            });
            ItemProperties.register(WKArtifacts.SCISSORS.get(), new ResourceLocation(WKArtifacts.MOD_ID, "scissors_open"),
                    (stack, level, entity, seed) -> {
                        if (entity != null && entity.isUsingItem() && entity.getUseItem() == stack) {
                            return 1.0F;
                        }
                        return 0.0F;
            });
        });
    }
    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(WKArtifacts.SPEAR_ENTITY.get(), SpearRenderer::new);
        event.registerEntityRenderer(WKArtifacts.SCISSORS_ENTITY.get(), ScissorsRenderer::new);
        event.registerEntityRenderer(WKArtifacts.REBAR_ENTITY.get(), RebarRenderer::new);
        event.registerEntityRenderer(WKArtifacts.REMOTE_NODE_ENTITY.get(), RemoteNodeRenderer::new);
        event.registerEntityRenderer(WKArtifacts.REMOTE_REBAR_ENTITY.get(), RemoteRebarRenderer::new);
        event.registerBlockEntityRenderer(WKArtifacts.GLYPH_CANVAS_BE.get(), GlyphCanvasRenderer::new);
        event.registerBlockEntityRenderer(WKArtifacts.PCR_PORTAL_BE.get(), RiftRenderer::new);
        event.registerBlockEntityRenderer(WKArtifacts.PCR_BE.get(), PCRGhostRenderer::new);
    }
    @SubscribeEvent
    public static void registerParticleFactories(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(WKArtifacts.STAR_PARTICLE.get(), StarParticle.Provider::new);
        event.registerSpriteSet(WKArtifacts.STAR_VOID_PARTICLE.get(), StarVoidParticle.Provider::new);
        event.registerSpriteSet(WKArtifacts.BLOOD_PARTICLE.get(), BloodParticle.Provider::new);
        event.registerSpriteSet(WKArtifacts.SPARK_PARTICLE.get(), SparkParticle.Provider::new);
        event.registerSpriteSet(WKArtifacts.ARC_PARTICLE.get(), ArcParticle.Provider::new);
        event.registerSpriteSet(WKArtifacts.FRACTURE_BEACON_PARTICLE.get(), FractureBeaconParticle.Provider::new);
        event.registerSpriteSet(WKArtifacts.WHITE_LINE_PARTICLE.get(), s -> new LineParticle.Provider(s, LineParticle.WHITE));
        event.registerSpriteSet(WKArtifacts.PINK_LINE_PARTICLE.get(), s -> new LineParticle.Provider(s, LineParticle.PINK));
        event.registerSpriteSet(WKArtifacts.DELTA_BLEND_LINE_PARTICLE.get(), s -> new LineParticle.Provider(s, LineParticle.DELTA_BLEND));
        event.registerSpriteSet(WKArtifacts.REMOTE_NODE_PARTICLE.get(), RemoteNodeParticle.Provider::new);
        event.registerSpriteSet(WKArtifacts.DELTA_LINE_PARTICLE.get(), LineParticle.Provider::new);
        event.registerSpriteSet(WKArtifacts.RHO_LINE_PARTICLE.get(), sprites -> new LineParticle.Provider(sprites, LineParticle.RHO));
        event.registerSpriteSet(WKArtifacts.GLYPH_PARTICLE.get(), GlyphParticle.Provider::new);
    }
    @SubscribeEvent
    public static void registerEntityLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(node.LAYER_LOCATION, node::createBodyLayer);
    }
    @SubscribeEvent
    public static void registerItemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tintIndex) -> {
            if (tintIndex != 1) return 0xFFFFFF;
            float charge = TrinketEvents.getPumpCharge(stack); // 0.0 to 100.0
            return getPulsePumpColor(charge);
        }, WKArtifacts.PULSE_PUMP.get());
    }
    private static int getPulsePumpColor(float charge) {
        if (charge >= 80.0f) {
            return 0x4FE3FF;
        }
        if (charge < 45.0f) {
            float t = Math.max(0.0f, charge / 45.0f);
            int r = 255;
            int g = Math.round(40 + t * 215);
            int b = 40;
            return (r << 16) | (g << 8) | b;
        } else {
            float t = (charge - 45.0f) / 45.0f;
            int r = Math.round(255 * (1.0f - t));
            int g = 255;
            int b = Math.round(45 + t * 45);
            return (r << 16) | (g << 8) | b;
        }
    }
}