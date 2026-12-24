package com.example.lunarforge.gui;

import net.minecraft.client.gui.GuiScreen;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Forge 1.8.9 rendering/lifecycle port of Lunar's LcuiScreen contract.
 * Uses the mod's LunarGfx renderer instead of Lunar's private render bridges.
 */
public abstract class LcuiScreen extends GuiScreen {
    private final List<GuiWidget> widgets = new ArrayList<GuiWidget>();

    protected final void addWidget(GuiWidget widget) {
        if (widget != null) widgets.add(widget);
    }

    protected final void clearWidgets() {
        for (GuiWidget widget : widgets) widget.close();
        widgets.clear();
    }

    protected final List<GuiWidget> getWidgets() {
        return Collections.unmodifiableList(widgets);
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        updateLcui();
        for (GuiWidget widget : widgets) widget.update();
    }

    /** Screen-specific animation/update hook corresponding to Lunar's update(). */
    protected void updateLcui() { }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawLcui(mouseX, mouseY, partialTicks);
        for (GuiWidget widget : widgets) {
            if (widget.isVisible()) widget.draw(mouseX, mouseY, partialTicks);
        }
    }

    /** Draw the screen background and frame before child widgets. */
    protected void drawLcui(int mouseX, int mouseY, float partialTicks) { }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        super.mouseClicked(mouseX, mouseY, mouseButton);
        for (int i = widgets.size() - 1; i >= 0; i--) {
            GuiWidget widget = widgets.get(i);
            if (widget.isVisible() && widget.mouseClicked(mouseX, mouseY, mouseButton)) break;
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        super.keyTyped(typedChar, keyCode);
        for (GuiWidget widget : widgets) widget.keyTyped(typedChar, keyCode);
    }

    @Override
    public void onGuiClosed() {
        clearWidgets();
        super.onGuiClosed();
    }
}
