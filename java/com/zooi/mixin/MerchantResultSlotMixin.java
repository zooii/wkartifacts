package com.zooi.wkartifacts.mixin;
import com.zooi.wkartifacts.WKArtifacts;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MerchantContainer;
import net.minecraft.world.inventory.MerchantResultSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(MerchantResultSlot.class)
public class MerchantResultSlotMixin {
    @Shadow @Final private MerchantContainer slots;
    @Unique
    private boolean wkArtifacts$wasEmployeeIdTrade = false;
    @Inject(method = "onTake", at = @At("HEAD"))
    private void wkArtifacts$captureTradeCost(Player player, ItemStack stack, CallbackInfo ci) {
        MerchantOffer activeOffer = this.slots.getActiveOffer();
        ItemStack inputSlot = this.slots.getItem(0);
        this.wkArtifacts$wasEmployeeIdTrade = (activeOffer != null && activeOffer.getCostA().is(WKArtifacts.EMPLOYEE_ID.get()))
                || inputSlot.is(WKArtifacts.EMPLOYEE_ID.get());
    }
    @Inject(method = "onTake", at = @At("TAIL"))
    private void wkArtifacts$restoreEmployeeId(Player player, ItemStack stack, CallbackInfo ci) {
        if (!this.wkArtifacts$wasEmployeeIdTrade) {
            return;
        }
        this.wkArtifacts$wasEmployeeIdTrade = false;
        ItemStack currentInputSlot = this.slots.getItem(0);
        if (currentInputSlot.isEmpty()) {
            this.slots.setItem(0, new ItemStack(WKArtifacts.EMPLOYEE_ID.get(), 1));
        } else if (!currentInputSlot.is(WKArtifacts.EMPLOYEE_ID.get())) {
            if (!player.getInventory().add(new ItemStack(WKArtifacts.EMPLOYEE_ID.get(), 1))) {
                player.drop(new ItemStack(WKArtifacts.EMPLOYEE_ID.get(), 1), false);
            }
        }
    }
}