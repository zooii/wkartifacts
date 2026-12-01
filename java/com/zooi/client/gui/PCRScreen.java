package com.zooi.wkartifacts.client.gui;
import com.zooi.wkartifacts.WKArtifacts;
import com.zooi.wkartifacts.block.entity.PCRBlockEntity;
import com.zooi.wkartifacts.menu.PCRMenu;
import com.zooi.wkartifacts.network.ActivatePCRPacket;
import com.zooi.wkartifacts.network.NetworkHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;

import java.util.Locale;
import java.util.Random;
public class PCRScreen extends AbstractContainerScreen<PCRMenu> {
    private EditBox xField;
    private EditBox yField;
    private EditBox zField;
    private Button peripheryButton;
    private Button activateButton;
    private Button autoCoordButton;
    private Button exitButton;
    private String selectedPeriphery = "DELTA";
    private String currentSafetyStatus = "[SCANNING...]";
    private static final ResourceLocation QUIETOS_BELL = new ResourceLocation(WKArtifacts.MOD_ID, "textures/gui/quietos_bell.png");
    private static final ResourceLocation QUIETOS_FONT = new ResourceLocation(WKArtifacts.MOD_ID, "quietos");
    private int startupTicks = 5;
    private boolean isAutofilling = false;
    private static final String[] ASCII_QUIET = {
            "  ____  __  _______________",
            " / __ \\/ / / /  _/ __/_ __/",
            "/ /_/ / /_/ // // _/  /_/",
            "\\___\\_\\____/___/___/ /_/"
    };
    public PCRScreen(PCRMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 260;
        this.imageHeight = 240;
    }
    @Override
    protected void init() {
        super.init();
        if (this.minecraft != null && this.minecraft.player != null) {
            float pitch = 1.0F + this.minecraft.player.getRandom().nextFloat() * 0.4F;
            this.minecraft.player.playSound(WKArtifacts.COMP_STARTUP.get(), 0.3F, pitch);
        }
        startupTicks = 5;
        int startX = (this.width - this.imageWidth) / 2;
        int startY = (this.height - this.imageHeight) / 2;
        this.exitButton = new TerminalButton(
                startX + 8, startY + 6, 50, 16,
                Component.literal("⏻ Exit"),
                b -> {
                    if (this.minecraft != null && this.minecraft.player != null) {
                        this.minecraft.player.closeContainer();
                    }
                }
        );
        this.addRenderableWidget(this.exitButton);
        int fieldY = startY + 135;
        this.xField = new QuietEditBox(this.font, startX + 24, fieldY, 38, 18, Component.literal("X"));
        this.xField.setFilter(s -> s.isEmpty() || s.matches("-?\\d*"));
        this.xField.setResponder(s -> {if (!isAutofilling) playKeypressSound();updateSafetyScan();});
        this.addRenderableWidget(this.xField);
        this.yField = new QuietEditBox(this.font, startX + 85, fieldY, 38, 18, Component.literal("Y"));
        this.yField.setFilter(s -> s.isEmpty() || s.matches("-?\\d*"));
        this.yField.setResponder(s -> {if (!isAutofilling) playKeypressSound();updateSafetyScan();});
        this.addRenderableWidget(this.yField);
        this.zField = new QuietEditBox(this.font, startX + 146, fieldY, 38  , 18, Component.literal("Z"));
        this.zField.setFilter(s -> s.isEmpty() || s.matches("-?\\d*"));
        this.zField.setResponder(s -> {if (!isAutofilling) playKeypressSound();updateSafetyScan();});
        this.addRenderableWidget(this.zField);
        this.autoCoordButton = new TerminalButton(
                startX + 193, fieldY, 52, 18,
                Component.literal("AUTO"),
                b -> autoFillPlayerCoords()
        );
        this.addRenderableWidget(this.autoCoordButton);
        this.peripheryButton = new TerminalButton(
                startX + 18, startY + 182, 108, 20,
                Component.literal("Target: " + selectedPeriphery),
                b -> cyclePeriphery()
        );
        this.addRenderableWidget(this.peripheryButton);
        this.activateButton = new TerminalButton(
                startX + 134, startY + 182, 108, 20,
                Component.literal("ACTIVATE"),
                b -> onActivateClicked()
        );
        this.addRenderableWidget(this.activateButton);
        updateVisibility();
        updateSafetyScan();
    }
    private void playKeypressSound() {
        if (this.minecraft != null && this.minecraft.player != null) {
            float pitch = 1.0F + this.minecraft.player.getRandom().nextFloat() * 0.4F;
            this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(WKArtifacts.COMP_KEYPRESS.get(),pitch));
        }
    }
    private void drawQuietText(GuiGraphics guiGraphics, String text, int x, int y) {
        Component component = Component.literal(text).setStyle(Style.EMPTY.withFont(QUIETOS_FONT));
        guiGraphics.drawString(this.font,component,x,y,0xFFFFAA00,false);
    }
    private void drawCenteredQuietText(GuiGraphics guiGraphics, String text, int centerX, int y) {
        Component component = Component.literal(text).setStyle(Style.EMPTY.withFont(QUIETOS_FONT));
        guiGraphics.drawCenteredString(this.font,component,centerX,y,0xFFFFAA00);
    }
    @Override
    public void containerTick() {
        super.containerTick();
        if (startupTicks > 0) {
            startupTicks--;
        }
        updateVisibility();
        updateSafetyScan();
    }

    private void updateVisibility() {
        boolean showMainUI = (startupTicks <= 0);
        boolean isActive = this.menu.isPCRActive();
        boolean isCooldown = this.menu.isPCRCooldown();
        boolean isCharging = this.menu.isPCRCharging();
        boolean showInputs = showMainUI && !isActive && !isCooldown && !isCharging;
        this.exitButton.visible = showMainUI;
        this.xField.setVisible(showInputs);
        this.yField.setVisible(showInputs);
        this.zField.setVisible(showInputs);
        this.autoCoordButton.visible = showInputs;
        this.peripheryButton.visible = showInputs;
        this.activateButton.visible = showInputs;
    }
    private void autoFillPlayerCoords() {
        if (this.minecraft != null && this.minecraft.player != null) {
            BlockPos pos = this.minecraft.player.blockPosition();
            isAutofilling = true;
            this.xField.setValue(String.valueOf(pos.getX()));
            this.yField.setValue(String.valueOf(pos.getY()));
            this.zField.setValue(String.valueOf(pos.getZ()));
            isAutofilling = false;
        }
    }
    private void cyclePeriphery() {
        if ("DELTA".equals(selectedPeriphery)) {
            selectedPeriphery = "RHO";
        } else if ("RHO".equals(selectedPeriphery)) {
            selectedPeriphery = "THETA";
        } else if ("THETA".equals(selectedPeriphery)) {
            selectedPeriphery = "DELTA";
        }
        this.peripheryButton.setMessage(Component.literal("Target: " + selectedPeriphery));
        updateSafetyScan();
    }
    private void updateSafetyScan() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            this.currentSafetyStatus = "[SCANNING...]";
            return;
        }
        if (this.activateButton != null) {
            this.activateButton.active = true;
            this.activateButton.setMessage(Component.literal("ACTIVATE"));
        }
        try {
            int x = xField.getValue().isEmpty() ? this.menu.getPCRPos().getX() : Integer.parseInt(xField.getValue());
            int y = yField.getValue().isEmpty() ? this.menu.getPCRPos().getY() : Integer.parseInt(yField.getValue());
            int z = zField.getValue().isEmpty() ? this.menu.getPCRPos().getZ() : Integer.parseInt(zField.getValue());
            BlockPos targetPos = new BlockPos(x, y, z);
            this.currentSafetyStatus = ActivatePCRPacket.getTargetEnvironmentStatus(minecraft.level, targetPos);
        } catch (NumberFormatException e) {
            this.currentSafetyStatus = "[INVALID COORDS]";
        } catch (NullPointerException e) {
            this.currentSafetyStatus = "[UNKNOWN]";
        }
    }
    private float calculateAxisOffset(BlockPos target, String periphery) {
        long seed = target.asLong() ^ periphery.hashCode();
        Random random = new Random(seed);
        return 0.01F + random.nextFloat() * 0.98F;
    }
    private void onActivateClicked() {
        String x = xField.getValue().isEmpty() ? "AUTO" : xField.getValue();
        String y = yField.getValue().isEmpty() ? "AUTO" : yField.getValue();
        String z = zField.getValue().isEmpty() ? "AUTO" : zField.getValue();
        if (this.menu.getPCRPos() != null) {
            NetworkHandler.INSTANCE.sendToServer(new ActivatePCRPacket(this.menu.getPCRPos(), selectedPeriphery, x, y, z));
        }
    }
    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        int startX = (this.width - this.imageWidth) / 2;
        int startY = (this.height - this.imageHeight) / 2;
        guiGraphics.fill(startX, startY, startX + this.imageWidth, startY + this.imageHeight, 0xFF140D05);
        guiGraphics.renderOutline(startX, startY, this.imageWidth, this.imageHeight, 0xFFFFAA00);
        if (startupTicks > 0) {
            boolean initialized = startupTicks <= 4;
            boolean verified = startupTicks <= 2;
            drawCenteredQuietText(
                    guiGraphics,
                    initialized ? "INITIALIZING QUIET OS...OK" : "INITIALIZING QUIET OS...",
                    startX + this.imageWidth / 2,startY + 70
            );
            drawCenteredQuietText(
                    guiGraphics,
                    verified ? "VERIFYING FILE INTEGRITY...OK" : "VERIFYING FILE INTEGRITY...",
                    startX + this.imageWidth / 2,startY + 90
            );
            drawCenteredQuietText(
                    guiGraphics,
                    initialized ? "WELCOME" : "PLEASE STAND BY",
                    startX + this.imageWidth / 2,startY + 110
            );
            return;
        }
        guiGraphics.hLine(startX, startX + this.imageWidth, startY + 26, 0xFFFFAA00);
        if (this.minecraft != null && this.minecraft.level != null) {
            long time = this.minecraft.level.getDayTime();
            long hours = (time / 1000 + 6) % 24;
            long minutes = (time % 1000) * 60 / 1000;
            String timeStr = String.format(Locale.US, "%02d:%02d", hours, minutes);
            boolean isDay = (time % 24000) < 12000;
            String timeIcon = isDay ? "☀ " : "☾ ";
            drawQuietText(guiGraphics,timeIcon + timeStr, startX + 64, startY + 10);
        }
        drawQuietText(guiGraphics, "QuietOS ", startX + this.imageWidth - 85, startY + 10);
        guiGraphics.blit(QUIETOS_BELL,startX + this.imageWidth - 30, startY + 6,12, 16,0, 0,31, 41,31, 41);

        if (this.menu.isPCRCharging()) {
            drawChargingScreen(guiGraphics, startX, startY);
        } else if (this.menu.isPCRActive()) {
            BlockPos target = this.menu.getTargetDestination();
            float offset = calculateAxisOffset(target, selectedPeriphery);
            drawCenteredQuietText(guiGraphics, "TARGET LOCKED", startX + this.imageWidth / 2, startY + 80);
            String coordsLine = String.format("RCOORDS: [%d, %d, %d]", target.getX(), target.getY(), target.getZ());
            drawCenteredQuietText(guiGraphics, coordsLine, startX + this.imageWidth / 2, startY + 100);
            String offsetLine = String.format(Locale.US, "P-AXIS OFFSET: %.2f", offset);
            drawCenteredQuietText(guiGraphics, offsetLine, startX + this.imageWidth / 2, startY + 120);
        } else if (this.menu.isPCRCooldown()) {
            drawCenteredQuietText(guiGraphics, "REACTOR COOLING DOWN", startX + this.imageWidth / 2, startY + 90);
            String etaLine = "ETA: " + this.menu.getFormattedCooldown();
            drawCenteredQuietText(guiGraphics, etaLine, startX + this.imageWidth / 2, startY + 110);
        } else {
            int asciiY = startY + 50;
            for (String line : ASCII_QUIET) {
                drawQuietText(guiGraphics, line, startX + 44, asciiY);
                asciiY += 9;
            }
            drawQuietText(guiGraphics, "REBOUND COORDINATES:", startX + 15, startY + 123);
            drawQuietText(guiGraphics, "X", startX + 12, startY + 140);
            drawQuietText(guiGraphics, "Y", startX + 73, startY + 140);
            drawQuietText(guiGraphics, "Z", startX + 134, startY + 140);
            drawQuietText(guiGraphics, "Status:", startX + 12, startY + 162);
            drawCenteredQuietText(guiGraphics, currentSafetyStatus, startX + this.imageWidth / 2, startY + 172);
        }
    }
    private void drawChargingScreen(GuiGraphics guiGraphics, int startX, int startY) {
        int total = PCRBlockEntity.CHARGE_DURATION_TICKS;
        int remaining = this.menu.getChargeTicks();
        float progress = Mth.clamp(1.0f - (float) remaining / total, 0.0f, 1.0f);
        String[] phases = {
                "SPOOLING CATALYST BATTERY...",
                "FUNNELING ENERGY INTO SPIN AXIS...",
                "FRAME DRAGGING LOCAL SPACE...",
                "INTERSECTING PERIPHERY..."
        };
        int phase = Math.min(phases.length - 1, (int) (progress * phases.length));
        int centerX = startX + this.imageWidth / 2;
        drawCenteredQuietText(guiGraphics, "FRAME DRAGGING", centerX, startY + 55);
        drawCenteredQuietText(guiGraphics, "TARGET: " + selectedPeriphery, centerX, startY + 75);
        drawCenteredQuietText(guiGraphics, phases[phase], centerX, startY + 100);
        int barX = startX + 30;
        int barY = startY + 120;
        int barW = this.imageWidth - 60;
        int barH = 12;
        guiGraphics.renderOutline(barX, barY, barW, barH, 0xFFFFAA00);
        guiGraphics.fill(barX + 2, barY + 2, barX + 2 + (int) ((barW - 4) * progress), barY + barH - 2, 0xFFFFAA00);
        drawCenteredQuietText(guiGraphics, String.format(Locale.US, "%d%%", (int) (progress * 100)), centerX, startY + 140);
        drawCenteredQuietText(guiGraphics, "WARNING: STAY CLEAR OF REACTOR", centerX, startY + 170);
    }
    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(guiGraphics);
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        this.renderTooltip(guiGraphics, mouseX, mouseY);
    }
    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
    }
    private static class TerminalButton extends Button {
        public TerminalButton(int x, int y, int width, int height, Component message, OnPress onPress) {
            super(x, y, width, height, message, onPress, DEFAULT_NARRATION);
        }
        @Override
        public void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
            if (!this.visible) return;
            int bgColor = this.isHoveredOrFocused() ? 0xFF2A1C0B : 0xFF1C1308;
            int borderColor = this.isHoveredOrFocused() ? 0xFFFFAA00 : 0xFF7A5210;
            guiGraphics.fill(this.getX(), this.getY(), this.getX() + this.width, this.getY() + this.height, bgColor);
            guiGraphics.renderOutline(this.getX(), this.getY(), this.width, this.height, borderColor);
            int textColor = this.active ? 0xFFFFAA00 : 0xFF777777;
            guiGraphics.drawCenteredString(Minecraft.getInstance().font, this.getMessage().copy().setStyle(Style.EMPTY.withFont(QUIETOS_FONT)), this.getX() + this.width / 2, this.getY() + (this.height - 8) / 2, textColor);
        }
        @Override
        public void playDownSound(SoundManager soundManager) {
            Minecraft mc = Minecraft.getInstance();
            float pitch = mc.player != null ? 0.5F + mc.player.getRandom().nextFloat() * 0.2F : 1.0F;
            soundManager.play(SimpleSoundInstance.forUI(WKArtifacts.COMP_KEYPRESS.get(),pitch));
        }
    }
    private static class QuietEditBox extends EditBox {
        public QuietEditBox(net.minecraft.client.gui.Font font, int x, int y, int width, int height, Component message) {
            super(font, x, y, width, height, message);
            this.setBordered(false);
            this.setTextColor(0xFFFFAA00);
        }
        @Override
        public void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
            if (!this.visible) return;
            guiGraphics.fill(this.getX(), this.getY(), this.getX() + this.width, this.getY() + this.height, 0xFF100B05);
            int borderColor = this.isFocused() || this.isHovered() ? 0xFFFFAA00 : 0xFF7A5210;
            guiGraphics.renderOutline(this.getX(), this.getY(), this.width, this.height, borderColor);
            int oldX = this.getX();
            int oldY = this.getY();
            this.setX(oldX + 3);
            this.setY(oldY + 5);
            super.renderWidget(guiGraphics, mouseX, mouseY, partialTick);
            this.setX(oldX);
            this.setY(oldY);
        }
    }
}