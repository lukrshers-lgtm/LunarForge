package com.example.lunarforge.gui;

import java.io.IOException;
import java.lang.reflect.Field;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiYesNo;
import net.minecraft.client.gui.GuiYesNoCallback;
import net.minecraft.util.EnumChatFormatting;
import org.lwjgl.input.Keyboard;

/**
 * Lunar-style confirmation shown before leaving a multiplayer server.
 * The original GuiYesNo callback is retained so the vanilla disconnect flow
 * (including returning to the multiplayer menu) still runs unchanged.
 */
public final class SmartDisconnectScreen extends GuiScreen {
    private final GuiYesNoCallback callback;
    private final int callbackId;
    private GuiButton continueButton;
    private GuiButton cancelButton;
    private boolean answered;

    public SmartDisconnectScreen(GuiYesNo original) {
        this.callback = (GuiYesNoCallback) readField(original, "parentScreen");
        Object id = readField(original, "parentButtonClickedId");
        this.callbackId = id instanceof Number ? ((Number) id).intValue() : 0;
    }

    private static Object readField(Object target, String name) {
        try {
            Field field = GuiYesNo.class.getDeclaredField(name);
            field.setAccessible(true);
            return field.get(target);
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            return null;
        }
    }

    public static boolean isDisconnectConfirmation(GuiYesNo screen) {
        String first = String.valueOf(readField(screen, "messageLine1"));
        String second = String.valueOf(readField(screen, "messageLine2"));
        String text = (first + " " + second).toLowerCase(java.util.Locale.ROOT);
        return text.contains("disconnect");
    }

    @Override
    public void initGui() {
        Keyboard.enableRepeatEvents(true);
        int center = width / 2;
        int top = height / 2 - 12;
        continueButton = new GuiButton(0, center - 145, top + 36, 290, 28, "I N D E E D,   C O N T I N U E");
        cancelButton = new GuiButton(1, center - 145, top + 72, 290, 28, "C A N C E L");
        buttonList.add(continueButton);
        buttonList.add(cancelButton);
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        drawRect(0, 0, width, height, 0x55000000);

        int panelWidth = 330;
        int panelHeight = 142;
        int left = width / 2 - panelWidth / 2;
        int top = height / 2 - panelHeight / 2;

        drawRect(left - 1, top - 1, left + panelWidth + 1, top + panelHeight + 1, 0x55303030);
        drawRect(left, top, left + panelWidth, top + panelHeight, 0xD916171B);
        drawRect(left, top, left + panelWidth, top + 27, 0xE5222329);
        drawRect(left, top + 27, left + panelWidth, top + 28, 0x35FFFFFF);

        drawCenteredString(fontRendererObj, "Smart Disconnect Warning", width / 2, top + 8, 0xFFE6E6E6);
        drawCenteredString(fontRendererObj, "Are you sure you want to disconnect?", width / 2, top + 44, 0xFFFFFFFF);

        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (answered || !button.enabled) return;
        answered = true;
        boolean confirmed = button.id == 0;
        if (callback != null) callback.confirmClicked(confirmed, callbackId);
        mc.displayGuiScreen(callback instanceof GuiScreen ? (GuiScreen) callback : null);
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (keyCode == Keyboard.KEY_ESCAPE) {
            actionPerformed(cancelButton);
            return;
        }
        super.keyTyped(typedChar, keyCode);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
