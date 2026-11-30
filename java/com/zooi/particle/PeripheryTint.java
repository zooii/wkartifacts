package com.zooi.wkartifacts.particle;
import com.zooi.wkartifacts.block.PortalPeriphery;
import com.zooi.wkartifacts.block.entity.PCRBlockEntity;
import net.minecraft.client.multiplayer.ClientLevel;
public class PeripheryTint {
    public static final float[] DELTA_TINT = {0.40f, 0.95f, 0.85f};
    public static final float[] RHO_TINT = {1.0f, 0.25f, 0.20f};
    public static final float[] THETA_TINT = {0.55f, 0.50f, 0.95f};
    public static float[] nearest(ClientLevel level, double x, double y, double z) {
        PCRBlockEntity best = null;
        double bestDist = 64.0 * 64.0;
        for (PCRBlockEntity be : PCRBlockEntity.CLIENT_INSTANCES) {
            if (be.isRemoved() || be.getLevel() != level) continue;
            double d = be.getBlockPos().distToCenterSqr(x, y, z);
            if (d < bestDist) {
                bestDist = d;
                best = be;
            }
        }
        PortalPeriphery periphery = best == null ? PortalPeriphery.DELTA : PortalPeriphery.fromName(best.getTargetPeriphery());
        return switch (periphery) {
            case RHO -> RHO_TINT;
            case THETA -> THETA_TINT;
            default -> DELTA_TINT;
        };
    }
}