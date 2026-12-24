package com.example.lunarforge.gui;

/** Rounded progress indicator matching the visual contract of Lunar's widget. */
public class ProgressBarWidget extends GuiWidget {
    private final LunarGfx gfx;
    private float progress;
    private float radius = 3.0F;
    private int background = 0x55333333;
    private int foreground = 0xFF35C9F4;

    public ProgressBarWidget(LunarGfx gfx, float x, float y, float width, float height) {
        super(x, y, width, height);
        this.gfx = gfx;
    }

    public void setProgress(float progress) {
        this.progress = Math.max(0.0F, Math.min(1.0F, progress));
    }
    public float getProgress() { return progress; }
    public void setRadius(float radius) { this.radius = Math.max(0, radius); }
    public void setColors(int background, int foreground) {
        this.background = background; this.foreground = foreground;
    }

    @Override
    public void draw(int mouseX, int mouseY, float partialTicks) {
        gfx.roundRect(x, y, width, height, radius, background);
        if (progress > 0.0F) gfx.roundRect(x, y, width * progress, height, radius, foreground);
    }
}
