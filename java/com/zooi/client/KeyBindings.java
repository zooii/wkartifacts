package com.zooi.wkartifacts.client;
import com.mojang.blaze3d.platform.InputConstants;
import com.zooi.wkartifacts.WKArtifacts;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;
@Mod.EventBusSubscriber(modid = WKArtifacts.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class KeyBindings {
    public static final String KEY_CATEGORY_WKARTIFACTS = "key.categories." + WKArtifacts.MOD_ID;
    public static final String KEY_REMOTE_MODE = "key." + WKArtifacts.MOD_ID + ".remote_mode";
    public static final KeyMapping REMOTE_MODE_KEY = new KeyMapping(
            KEY_REMOTE_MODE,
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_R,
            KEY_CATEGORY_WKARTIFACTS
    );
    @SubscribeEvent
    public static void registerKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(REMOTE_MODE_KEY);
    }
}