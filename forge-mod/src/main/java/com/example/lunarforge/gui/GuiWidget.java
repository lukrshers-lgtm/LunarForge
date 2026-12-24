package com.example.lunarforge.gui;

import java.io.IOException;

/** Lightweight Forge-side equivalent of Lunar's GuiWidget base class. */
public abstract class GuiWidget {
    protected float x, y, width, height;
    private boolean visible = true;
    private boolean enabled = true;

    protected GuiWidget(float x, float y, float width, float height) {
        setBounds(x, y, width, height);
    }

    public final void setBounds(float x, float y, float width, float height) {
        this.x = x; this.y = y;
        this.width = Math.max(0, width); this.height = Math.max(0, height);
    }

    public final boolean contains(int mouseX, int mouseY) {
        return mouseX >= x && mouseY >= y && mouseX < x + width && mouseY < y + height;
    }

    public boolean isVisible() { return visible; }
    public void setVisible(boolean visible) { this.visible = visible; }
    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }

    public void update() { }
    public abstract void draw(int mouseX, int mouseY, float partialTicks);
    public boolean mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException { return false; }
    public void keyTyped(char typedChar, int keyCode) throws IOException { }
    public void close() { }
}
