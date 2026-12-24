package com.example.lunarforge.gui;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;

/**
 * Forge 1.8.9 port of Lunar's LcuiPopupScreen foundation.
 *
 * The original Lunar class is coupled to Lunar's private LcuiScreen,
 * GuiWidget, option, input and render-bridge systems. This class provides
 * the popup sizing/centering contract in native Forge terms so screens can
 * be ported without importing those unavailable runtime dependencies.
 *
 * Source reference:
 * com.moonsworth.lunar.client.ui.LcuiPopupScreen
 */
public abstract class LcuiPopupScreen extends LcuiScreen {
    protected final GuiScreen parentScreen;
    protected final float popupWidth;
    protected final float popupHeight;
    protected float popupX;
    protected float popupY;
    protected float popupContentTop = 27.0F;

    protected LcuiPopupScreen(GuiScreen parentScreen) {
        this(parentScreen, 256.0F, 272.0F);
    }

    protected LcuiPopupScreen(GuiScreen parentScreen, float popupWidth, float popupHeight) {
        this.parentScreen = parentScreen;
        this.popupWidth = popupWidth;
        this.popupHeight = popupHeight;
    }

    @Override
    public void initGui() {
        super.initGui();
        updatePopupBounds();
    }

    protected final void updatePopupBounds() {
        ScaledResolution resolution = new ScaledResolution(mc);
        this.popupX = (resolution.getScaledWidth() - popupWidth) / 2.0F;
        this.popupY = (resolution.getScaledHeight() - popupHeight) / 2.0F;
    }

    protected final boolean isInsidePopup(float x, float y, float width, float height, int mouseX, int mouseY) {
        return mouseX >= x && mouseY >= y && mouseX < x + width && mouseY < y + height;
    }

    protected void returnToParent() {
        mc.displayGuiScreen(parentScreen);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return true;
    }
}
