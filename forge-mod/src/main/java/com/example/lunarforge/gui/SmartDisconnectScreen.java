package com.example.lunarforge.gui;

import java.io.IOException;
import java.lang.reflect.Field;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiYesNo;
import net.minecraft.client.gui.GuiYesNoCallback;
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
        this.callback = findCallback(original);
        this.callbackId = findCallbackId(original);
    }

    private static GuiYesNoCallback findCallback(GuiYesNo screen) {
        for (Field field : GuiYesNo.class.getDeclaredFields()) {
            if (!GuiYesNoCallback.class.isAssignableFrom(field.getType())) continue;
            try {
                field.setAccessible(true);
                Object value = field.get(screen);
                if (value instanceof GuiYesNoCallback) return (GuiYesNoCallback) value;
            } catch (ReflectiveOperationException | RuntimeException ignored) { }
        }
        return null;
    }

    private static int findCallbackId(GuiYesNo screen) {
        for (Field field : GuiYesNo.class.getDeclaredFields()) {
            if (field.getType() != Integer.TYPE) continue;
            try {
                field.setAccessible(true);
                return field.getInt(screen);
            } catch (ReflectiveOperationException | RuntimeException ignored) { }
        }
        return 0;
    }

    public static boolean isDisconnectConfirmation(GuiYesNo screen) {
        StringBuilder text = new StringBuilder();
        for (Field field : GuiYesNo.class.getDeclaredFields()) {
            if (field.getType() != String.class) continue;
            try {
                field.setAccessible(true);
                Object value = field.get(screen);
                if (value != null) text.append(' ').append(value);
            } catch (ReflectiveOperationException | RuntimeException ignored) { }
        }
        return text.toString().toLowerCase(java.util.Locale.ROOT).contains("disconnect");
    }


