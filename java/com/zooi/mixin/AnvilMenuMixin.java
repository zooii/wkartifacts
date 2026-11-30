package com.zooi.wkartifacts.mixin;
import com.zooi.wkartifacts.event.TrinketEvents;
import com.zooi.wkartifacts.item.TrinketItem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(AnvilMenu.class)
public class AnvilMenuMixin {
    @Inject(
            method = "createResult",
            at = @At("TAIL")
    )
    private void wkArtifacts$modifyAnvilResult(CallbackInfo ci) {
        AnvilMenu menu = (AnvilMenu) (Object) this;
        Player player =
                ((ItemCombinerMenuAccessor) (Object) menu)
                        .wkArtifacts$getPlayer();
        if (player == null) {
            return;
        }
        if (!TrinketEvents.hasTrinket(
                player,
                TrinketItem.TrinketType.TRINKET_GOLD_NUGGET
        )) {
            return;
        }
        ItemStack output = menu.getSlot(2).getItem();
        if (output.isEmpty()) {
            return;
        }
        int vanillaCost = menu.getCost();
        if (vanillaCost > 0) {
            int reducedCost = Math.max(
                    1,
                    (int) Math.floor(vanillaCost * 0.75D)
            );
            ((AnvilMenuAccessor) menu).wkArtifacts$getCost().set(reducedCost);
        }
        if (output.hasTag()) {
            output.getTag().remove("RepairCost");
        }
    }
}