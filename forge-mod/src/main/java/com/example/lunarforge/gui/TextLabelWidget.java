package com.example.lunarforge.gui;

/** Text widget rendered with the actual bundled Lunar typefaces via LunarGfx. */
public class TextLabelWidget extends GuiWidget {
    public enum Alignment { LEFT, CENTER, RIGHT }

    private final LunarGfx gfx;
    private String text;
    private final String font;
    private final float size;
    private int color;
    private Alignment alignment;

    public TextLabelWidget(LunarGfx gfx, String text, float x, float y, float width,
                           float height, String font, float size, int color,
                           Alignment alignment) {
        super(x, y, width, height);
        this.gfx = gfx;
        this.text = text == null ? "" : text;
        this.font = font;
        this.size = size;
        this.color = color;
        this.alignment = alignment == null ? Alignment.LEFT : alignment;
    }

    public void setText(String text) { this.text = text == null ? "" : text; }
    public String getText() { return text; }
    public void setColor(int color) { this.color = color; }
    public void setAlignment(Alignment alignment) { this.alignment = alignment; }

    @Override
    public void draw(int mouseX, int mouseY, float partialTicks) {
        if (text.length() == 0) return;
        float drawX = x;
        float textWidth = gfx.textWidth(text, font, size);
        if (alignment == Alignment.CENTER) drawX += (width - textWidth) / 2.0F;
        else if (alignment == Alignment.RIGHT) drawX += width - textWidth;
        gfx.text(text, font, size, drawX, y, color);
    }
}
