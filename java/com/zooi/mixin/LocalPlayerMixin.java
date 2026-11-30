package com.zooi.wkartifacts.mixin;
import com.zooi.wkartifacts.event.TrinketEvents;
import com.zooi.wkartifacts.item.TrinketItem;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(LocalPlayer.class)
public class LocalPlayerMixin {
    @Inject(
            method = "aiStep",
            at = @At("HEAD")
    )
    private void wkArtifacts$yearningPhotoMomentum(CallbackInfo ci) {
        LocalPlayer player = (LocalPlayer) (Object) this;
        if (!TrinketEvents.hasTrinket(
                player,
                TrinketItem.TrinketType.YEARNING_PHOTO
        )) {
            return;
        }
        if (player.isSpectator() || player.isPassenger()) {
            return;
        }
        float forward = player.zza;
        float strafe = player.xxa;
        if (Math.abs(forward) < 0.01F &&
                Math.abs(strafe) < 0.01F) {
            return;
        }
        Vec3 look = player.getLookAngle();
        Vec3 forwardDirection = new Vec3(
                look.x,
                0.0D,
                look.z
        );
        if (forwardDirection.lengthSqr() < 0.0001D) {
            return;
        }
        forwardDirection = forwardDirection.normalize();
        Vec3 rightDirection = new Vec3(
                forwardDirection.z,
                0.0D,
                -forwardDirection.x
        );
        Vec3 desiredDirection =
                forwardDirection.scale(forward)
                        .add(rightDirection.scale(strafe));
        if (desiredDirection.lengthSqr() < 0.0001D) {
            return;
        }
        desiredDirection = desiredDirection.normalize();
        Vec3 velocity = player.getDeltaMovement();
        double horizontalSpeed = Math.sqrt(
                velocity.x * velocity.x +
                        velocity.z * velocity.z
        );
        if (horizontalSpeed > 0.01D) {
            Vec3 newHorizontalVelocity =
                    desiredDirection.scale(horizontalSpeed);

            player.setDeltaMovement(
                    newHorizontalVelocity.x,
                    velocity.y,
                    newHorizontalVelocity.z
            );
        }
    }
}