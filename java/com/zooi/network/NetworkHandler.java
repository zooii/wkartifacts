package com.zooi.wkartifacts.network;
import com.zooi.wkartifacts.WKArtifacts;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;
public class NetworkHandler {
    private static final String PROTOCOL_VERSION = "1";
    private static int packetId = 0;
    public static final SimpleChannel INSTANCE = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(WKArtifacts.MOD_ID, "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals
    );
    public static void register() {
        INSTANCE.registerMessage(
                packetId++,
                RecallPacket.class,
                RecallPacket::encode,
                RecallPacket::new,
                RecallPacket::handle
        );
        INSTANCE.registerMessage(
                packetId++,
                ToggleRemoteModePacket.class,
                ToggleRemoteModePacket::encode,
                ToggleRemoteModePacket::new,
                ToggleRemoteModePacket::handle
        );
        INSTANCE.registerMessage(
                packetId++,
                UpdateNotePacket.class,
                UpdateNotePacket::encode,
                UpdateNotePacket::decode,
                UpdateNotePacket::handle
        );
        INSTANCE.registerMessage(
                packetId++,
                SonarPingPacket.class,
                SonarPingPacket::encode,
                SonarPingPacket::new,
                SonarPingPacket::handle
        );
        INSTANCE.registerMessage(
                packetId++,
                ActivatePCRPacket.class,
                ActivatePCRPacket::encode,
                ActivatePCRPacket::new,
                ActivatePCRPacket::handle
        );
        INSTANCE.registerMessage(
                packetId++,
                C2SDoubleJumpPacket.class,
                C2SDoubleJumpPacket::encode,
                C2SDoubleJumpPacket::new,
                C2SDoubleJumpPacket::handle
        );
        INSTANCE.registerMessage(
                packetId++,
                C2SJudgementFlightPacket.class,
                C2SJudgementFlightPacket::encode,
                C2SJudgementFlightPacket::new,
                C2SJudgementFlightPacket::handle
        );
        INSTANCE.registerMessage(
                packetId++,
                S2CRhoBlessingSyncPacket.class,
                S2CRhoBlessingSyncPacket::encode,
                S2CRhoBlessingSyncPacket::new,
                S2CRhoBlessingSyncPacket::handle
        );
        INSTANCE.registerMessage(
                packetId++,
                S2CNonAxialDamagePacket.class,
                S2CNonAxialDamagePacket::encode,
                S2CNonAxialDamagePacket::new,
                S2CNonAxialDamagePacket::handle
        );
        INSTANCE.registerMessage(
                packetId++,
                AuraSyncPacket.class,
                AuraSyncPacket::encode,
                AuraSyncPacket::new,
                AuraSyncPacket::handle
        );
        INSTANCE.registerMessage(
                packetId++,
                TetherSyncPacket.class,
                TetherSyncPacket::encode,
                TetherSyncPacket::new,
                TetherSyncPacket::handle
        );
        INSTANCE.registerMessage(
                packetId++,
                SledgeFractureSyncPacket.class,
                SledgeFractureSyncPacket::encode,
                SledgeFractureSyncPacket::new,
                SledgeFractureSyncPacket::handle
        );
        INSTANCE.registerMessage(
                packetId++,
                S2CAbsencePhasePacket.class,
                S2CAbsencePhasePacket::encode,
                S2CAbsencePhasePacket::new,
                S2CAbsencePhasePacket::handle
        );

    }
}