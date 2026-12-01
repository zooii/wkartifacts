package com.zooi.wkartifacts.client.gui;
import com.mojang.blaze3d.systems.RenderSystem;
import com.zooi.wkartifacts.WKArtifacts;
import com.zooi.wkartifacts.network.NetworkHandler;
import com.zooi.wkartifacts.network.UpdateNotePacket;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
public class NoteScreen extends Screen {
    private static final ResourceLocation NOTE_TEXTURE = new ResourceLocation(WKArtifacts.MOD_ID, "textures/gui/note_background.png");
    private static final ResourceLocation CUSTOM_FONT_ID = new ResourceLocation(WKArtifacts.MOD_ID, "m5x7");
    private static final TextColor TEXT_COLOR = TextColor.fromRgb(0x383838);
    private static final Style FONT_STYLE = Style.EMPTY.withFont(CUSTOM_FONT_ID).withColor(TEXT_COLOR);
    private final ItemStack noteStack;
    private final int imageWidth = 148;
    private final int imageHeight = 180;
    private final int maxLineWidth = 112;
    private final int lineHeight = 12;
    private StringBuilder textBuffer = new StringBuilder();
    private int cursorPos = 0;
    private int frameCounter = 0;
    private EditBox titleBox;
    public NoteScreen(ItemStack stack, InteractionHand hand) {
        super(Component.literal("Note"));
        this.noteStack = stack;
    }
    @Override
    protected void init() {
        CompoundTag tag = this.noteStack.getOrCreateTag();
        this.textBuffer = new StringBuilder(tag.getString("NoteText"));
        this.cursorPos = this.textBuffer.length();
        int leftPos = (this.width - this.imageWidth) / 2;
        int topPos = ((this.height - this.imageHeight) / 2) - 18;
        String savedTitle = tag.getString("NoteTitle");
        this.titleBox = new EditBox(
                this.font,
                leftPos + (imageWidth - 120) / 2,
                topPos + imageHeight + 6,
                120,
                16,
                Component.literal("Title")
        );
        this.titleBox.setMaxLength(32);
        this.titleBox.setValue(savedTitle);
        this.titleBox.setHint(Component.literal("Note Title..."));
        Button doneButton = Button.builder(Component.literal("Done"), btn -> {
                    Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0F)
                    );
                    this.onClose();
                })
                .bounds(leftPos + (imageWidth - 60) / 2, topPos + imageHeight + 26, 60, 16)
                .build();
        this.addRenderableWidget(this.titleBox);
        this.addRenderableWidget(doneButton);
    }
    @Override
    public void tick() {
        super.tick();
        this.frameCounter++;
    }
    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (this.titleBox != null && this.titleBox.isFocused()) {
            return this.titleBox.charTyped(codePoint, modifiers);
        }

        if (SharedConstants.isAllowedChatCharacter(codePoint)) {
            String testText = new StringBuilder(this.textBuffer).insert(this.cursorPos, codePoint).toString();
            if (isWithinLineLimit(testText)) {
                this.textBuffer.insert(this.cursorPos, codePoint);
                this.cursorPos++;
            }
            return true;
        }
        return super.charTyped(codePoint, modifiers);
    }
    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.titleBox != null && this.titleBox.isFocused()) {
            if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
                this.titleBox.setFocused(false);
                this.setFocused(null);
                return true;
            }
            return this.titleBox.keyPressed(keyCode, scanCode, modifiers);
        }
        if (Screen.isPaste(keyCode)) {
            return handlePaste();
        }
        // Backspace
        if (keyCode == GLFW.GLFW_KEY_BACKSPACE && this.cursorPos > 0) {
            this.textBuffer.deleteCharAt(this.cursorPos - 1);
            this.cursorPos--;
            return true;
        }
        // Delete
        if (keyCode == GLFW.GLFW_KEY_DELETE && this.cursorPos < this.textBuffer.length()) {
            this.textBuffer.deleteCharAt(this.cursorPos);
            return true;
        }
        // Enter Key
        if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
            String testText = new StringBuilder(this.textBuffer).insert(this.cursorPos, "\n").toString();
            if (isWithinLineLimit(testText)) {
                this.textBuffer.insert(this.cursorPos, "\n");
                this.cursorPos++;
            }
            return true;
        }
        // Horizontal Arrows
        if (keyCode == GLFW.GLFW_KEY_LEFT && this.cursorPos > 0) {
            this.cursorPos--;
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_RIGHT && this.cursorPos < this.textBuffer.length()) {
            this.cursorPos++;
            return true;
        }
        // Vertical Arrow Navigation (Up / Down)
        if (keyCode == GLFW.GLFW_KEY_UP || keyCode == GLFW.GLFW_KEY_DOWN) {
            moveCursorVertically(keyCode == GLFW.GLFW_KEY_UP);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
    private void moveCursorVertically(boolean moveUp) {
        List<LineInfo> lineInfos = getLineInfos();
        if (lineInfos.isEmpty()) return;
        int currentLineIdx = 0;
        for (int i = 0; i < lineInfos.size(); i++) {
            LineInfo info = lineInfos.get(i);
            if (this.cursorPos >= info.startPos && this.cursorPos <= info.contentEndPos) {
                currentLineIdx = i;
                break;
            }
        }
        int targetLineIdx = moveUp ? currentLineIdx - 1 : currentLineIdx + 1;
        if (targetLineIdx < 0 || targetLineIdx >= lineInfos.size()) return;
        LineInfo currentLine = lineInfos.get(currentLineIdx);
        LineInfo targetLine = lineInfos.get(targetLineIdx);
        String currentSub = this.textBuffer.substring(currentLine.startPos, Math.min(this.cursorPos, currentLine.contentEndPos));
        int currentX = this.font.width(Component.literal(currentSub).setStyle(FONT_STYLE));
        int bestPos = targetLine.startPos;
        int bestDiff = Integer.MAX_VALUE;
        for (int p = targetLine.startPos; p <= targetLine.contentEndPos; p++) {
            String targetSub = this.textBuffer.substring(targetLine.startPos, p);
            int targetX = this.font.width(Component.literal(targetSub).setStyle(FONT_STYLE));
            int diff = Math.abs(targetX - currentX);
            if (diff < bestDiff) {
                bestDiff = diff;
                bestPos = p;
            }
        }
        this.cursorPos = bestPos;
    }
    private boolean isWithinLineLimit(String testText) {
        List<FormattedCharSequence> splitLines = this.font.split(
                Component.literal(testText).setStyle(FONT_STYLE),
                this.maxLineWidth
        );
        int maxLines = 13;
        return splitLines.size() <= maxLines;
    }
    @Override
    public void render(@NotNull GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(guiGraphics);
        int leftPos = (this.width - this.imageWidth) / 2;
        int topPos = ((this.height - this.imageHeight) / 2) - 18;
        RenderSystem.setShaderTexture(0, NOTE_TEXTURE);
        guiGraphics.blit(NOTE_TEXTURE, leftPos, topPos, 0, 0, this.imageWidth, this.imageHeight, this.imageWidth, this.imageHeight);
        int xOffset = 20;
        int textX = leftPos + xOffset;
        int yOffset = 15;
        int textY = topPos + yOffset;
        List<FormattedCharSequence> lines = this.font.split(
                Component.literal(this.textBuffer.toString()).setStyle(FONT_STYLE),
                this.maxLineWidth
        );
        for (int i = 0; i < lines.size(); i++) {
            guiGraphics.drawString(this.font, lines.get(i), textX, textY + (i * lineHeight), 0x000000, false);
        }
        if ((this.titleBox == null || !this.titleBox.isFocused()) && (this.frameCounter / 6) % 2 == 0) {
            renderCursor(guiGraphics, textX, textY, lines);
        }
        super.render(guiGraphics, mouseX, mouseY, partialTick);
    }
    private void renderCursor(GuiGraphics guiGraphics, int textX, int textY, List<FormattedCharSequence> lines) {
        List<LineInfo> lineInfos = getLineInfos();
        if (lineInfos.isEmpty()) return;
        int curLineIdx = 0;
        LineInfo currentLine = lineInfos.get(0);
        for (int i = 0; i < lineInfos.size(); i++) {
            LineInfo info = lineInfos.get(i);
            if (this.cursorPos >= info.startPos && this.cursorPos <= info.nextStartPos) {
                curLineIdx = i;
                currentLine = info;
                break;
            }
        }
        if (this.cursorPos > currentLine.nextStartPos && curLineIdx < lineInfos.size() - 1) {
            curLineIdx++;
            currentLine = lineInfos.get(curLineIdx);
        }
        int cursorY = textY + (curLineIdx * lineHeight);
        int relativePos = Math.min(this.cursorPos, currentLine.contentEndPos) - currentLine.startPos;
        if (relativePos < 0) relativePos = 0;
        String lineSubstring = currentLine.text.substring(0, Math.min(relativePos, currentLine.text.length()));
        if (lineSubstring.endsWith("\n")) {
            lineSubstring = lineSubstring.substring(0, lineSubstring.length() - 1);
        }
        int cursorX = textX + this.font.width(Component.literal(lineSubstring).setStyle(FONT_STYLE));
        guiGraphics.drawString(this.font, Component.literal("|").setStyle(FONT_STYLE), cursorX, cursorY, 0x000000, false);
    }
    private List<LineInfo> getLineInfos() {
        List<LineInfo> infos = new ArrayList<>();
        List<FormattedCharSequence> splitLines = this.font.split(
                Component.literal(this.textBuffer.toString()).setStyle(FONT_STYLE),
                this.maxLineWidth
        );
        int bufferIdx = 0;
        String fullText = this.textBuffer.toString();
        for (FormattedCharSequence sequence : splitLines) {
            StringBuilder lineStr = new StringBuilder();
            sequence.accept((index, style, codePoint) -> {
                lineStr.appendCodePoint(codePoint);
                return true;
            });
            String parsedLine = lineStr.toString();
            int lineLength = parsedLine.length();
            int startPos = bufferIdx;
            int contentEndPos = startPos + lineLength;
            int nextStartPos = contentEndPos;
            if (nextStartPos < fullText.length() && fullText.charAt(nextStartPos) == '\n') {
                nextStartPos++;
            }
            infos.add(new LineInfo(startPos, contentEndPos, nextStartPos, parsedLine));
            bufferIdx = nextStartPos;
        }
        if (infos.isEmpty()) {
            infos.add(new LineInfo(0, 0, 0, ""));
        }
        return infos;
    }
    private boolean handlePaste() {
        String clipboard = net.minecraft.client.Minecraft.getInstance().keyboardHandler.getClipboard();
        if (clipboard.isEmpty()) {
            return false;
        }

        clipboard = clipboard.replace("\r\n", "\n").replace('\r', '\n');
        StringBuilder sanitized = new StringBuilder();
        for (char c : clipboard.toCharArray()) {
            if (c == '\n' || SharedConstants.isAllowedChatCharacter(c)) {
                sanitized.append(c);
            }
        }

        String testText = new StringBuilder(this.textBuffer)
                .insert(this.cursorPos, sanitized)
                .toString();

        if (isWithinLineLimit(testText)) {
            this.textBuffer.insert(this.cursorPos, sanitized);
            this.cursorPos += sanitized.length();
            return true;
        }

        return false;
    }
    @Override
    public void onClose() {
        String title = this.titleBox != null ? this.titleBox.getValue() : "";
        NetworkHandler.INSTANCE.sendToServer(new UpdateNotePacket(this.textBuffer.toString(), title));
        super.onClose();
    }
    @Override
    public boolean isPauseScreen() {
        return false;
    }
    private record LineInfo(int startPos, int contentEndPos, int nextStartPos, String text) {}
}