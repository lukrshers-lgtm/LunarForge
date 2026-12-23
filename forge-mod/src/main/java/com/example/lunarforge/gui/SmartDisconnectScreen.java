package com.example.lunarforge.gui;

import java.io.IOException;
import java.lang.reflect.Method;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.input.Mouse;

public final class SmartDisconnectScreen extends GuiScreen {
    private static final ResourceLocation ART = new ResourceLocation("lunarforge", "textures/gui/smart_disconnect.png");
    private static final int ART_WIDTH = 726, ART_HEIGHT = 326;
    private final GuiScreen pauseScreen;

    public SmartDisconnectScreen(GuiScreen pauseScreen) {
        this.pauseScreen = pauseScreen;
    }

    private int left() { return (width - ART_WIDTH) / 2; }
    private int top() { return (height - ART_HEIGHT) / 2; }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        mc.getTextureManager().bindTexture(ART);
        GlStateManager.color(1F, 1F, 1F, 1F);
        drawModalRectWithCustomSizedTexture(left(), top(), 0F, 0F, ART_WIDTH, ART_HEIGHT, ART_WIDTH, ART_HEIGHT);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        if (mouseButton != 0) return;
        int x = mouseX - left(), y = mouseY - top();
        // These hit areas align with the two buttons in SMart.png.
        if (x >= 65 && x <= 655 && y >= 184 && y <= 237) {
            continueDisconnect();
        } else if (x >= 65 && x <= 655 && y >= 248 && y <= 305) {
            mc.displayGuiScreen(pauseScreen);
        }
    }

    private void continueDisconnect() {
        try {
            Method action = pauseScreen.getClass().getDeclaredMethod("actionPerformed", GuiButton.class);
            action.setAccessible(true);
            action.invoke(pauseScreen, new GuiButton(1, 0, 0, 0, 0, ""));
            mc.displayGuiScreen(null);
        } catch (Exception e) {
            mc.displayGuiScreen(pauseScreen);
            throw new RuntimeException("Could not continue the vanilla disconnect action", e);
        }
    }

    @Override
    public void onGuiClosed() {
        super.onGuiClosed();
    }

    @Override
    public boolean doesGuiPauseGame() { return true; }
}
