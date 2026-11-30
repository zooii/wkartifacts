package com.zooi.wkartifacts.menu;
import com.zooi.wkartifacts.WKArtifacts;
import com.zooi.wkartifacts.block.entity.PCRBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
public class PCRMenu extends AbstractContainerMenu {
    private final BlockPos pcrPos;
    private final Level level;
    private final ContainerData data;
    public PCRMenu(int containerId, Inventory playerInv, PCRBlockEntity blockEntity, ContainerData data) {
        super(WKArtifacts.PCR_MENU.get(), containerId);
        this.pcrPos = blockEntity.getBlockPos();
        this.level = playerInv.player.level();
        this.data = data;
        this.addDataSlots(data);
    }
    public PCRMenu(int containerId, Inventory playerInv, FriendlyByteBuf extraData) {
        this(
                containerId,
                playerInv,
                (PCRBlockEntity) playerInv.player.level().getBlockEntity(extraData.readBlockPos()),
                new SimpleContainerData(6) //slots: 0=active, 1=cooldownTicks, 2=targetX, 3=targetY, 4=targetZ, 5=chargeTicks
        );
    }
    public int getChargeTicks() {
        return this.data.get(5);
    }
    public boolean isPCRCharging() {
        return getChargeTicks() > 0;
    }
    public PCRBlockEntity getBlockEntity() {
        if (this.level != null && this.pcrPos != null) {
            if (this.level.getBlockEntity(this.pcrPos) instanceof PCRBlockEntity pcr) {
                return pcr;
            }
        }
        return null;
    }
    public boolean isPCRActive() {
        return this.data.get(0) == 1;
    }
    public boolean isPCRCooldown() {
        return this.data.get(1) > 0;
    }
    public int getCooldownTicks() {
        return this.data.get(1);
    }
    public String getFormattedCooldown() {
        int ticks = getCooldownTicks();
        int totalSeconds = ticks / 20;
        int hours = totalSeconds / 3600;
        int minutes = (totalSeconds / 60) % 60;
        int seconds = totalSeconds % 60;
        return String.format(java.util.Locale.US, "%02d:%02d:%02d", hours, minutes, seconds);
    }
    public BlockPos getTargetDestination() {
        return new BlockPos(this.data.get(2), this.data.get(3), this.data.get(4));
    }
    public BlockPos getPCRPos() {
        return pcrPos;
    }
    @Override
    public @NotNull ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }
    @Override
    public boolean stillValid(Player player) {
        return true;
    }
}
