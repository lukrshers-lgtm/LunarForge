package com.example.lunarforge.gui;

import java.lang.reflect.Method;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import org.lwjgl.opengl.GL11;

/**
 * Clean Smart Disconnect dialog based on the layout and wording in the
 * user's supplied reference photo. The blurred photo background is not
 * rendered, so the Minecraft world remains visible around the dialog.
 */
public final class SmartDisconnectScreen extends GuiScreen {
    private static final int PANEL_WIDTH = 560;
    private static final int PANEL_HEIGHT = 250;
    private final GuiScreen pauseScreen;

    public SmartDisconnectScreen(GuiScreen pauseScreen) {
        this.pauseScreen = pauseScreen;
    }

    private int panelWidth() {
        return Math.min(PANEL_WIDTH, Math.max(280, width - 32));
    }

    private int panelHeight() {
        return Math.min(PANEL_HEIGHT, Math.max(180, height - 32));
    }

    private int left() { return (width - panelWidth()) / 2; }
    private int top() { return (height - panelHeight()) / 2; }
    private int buttonLeft() { return left() + 38; }
    private int buttonWidth() { return panelWidth() - 76; }
    private int continueTop() { return top() + panelHeight() - 104; }
    private int cancelTop() { return top() + panelHeight() - 52; }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        // No full-screen photo or opaque backdrop: only draw the dialog.
        int x = left();
        int y = top();
        int w = panelWidth();
        int h = panelHeight();

        // Subtle layered border and dark glass-like panel.
        drawRect(x - 2, y - 2, x + w + 2, y + h + 2, 0x553E4858);
        drawRect(x, y, x + w, y + h, 0xE611151D);
        drawRect(x, y, x + w, y + 3, 0xFF8B72D8);
        drawRect(x + 1, y + 54, x + w - 1, y + 55, 0x553F4A5A);

        // Crisp native Minecraft text, matching the supplied photo's copy.
        drawCenteredString(fontRendererObj, "Smart Disconnect Warning",
                width / 2, y + 23, 0xFFF4F1FF);
        drawCenteredString(fontRendererObj, "Are you sure you want to disconnect?",
                width / 2, y + 91, 0xFFE5E8EF);

        drawActionButton(mouseX, mouseY, buttonLeft(), continueTop(),
                buttonWidth(), 40, "I UNDERSTAND, CONTINUE", true);
        drawActionButton(mouseX, mouseY, buttonLeft(), cancelTop(),
                buttonWidth(), 36, "CANCEL", false);

        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    private void drawActionButton(int mouseX, int mouseY, int x, int y,
                                  int w, int h, String label, boolean primary) {
        boolean hovered = mouseX >= x && mouseX < x + w
                && mouseY >= y && mouseY < y + h;
        int fill;
        int border;
        int text;
        if (primary) {
            fill = hovered ? 0xFF6651A8 : 0xFF40366C;
            border = hovered ? 0xFFD0C1FF : 0xFF8271C4;
            text = 0xFFFFFFFF;
        } else {
            fill = hovered ? 0xFF343B49 : 0xFF252B36;
            border = hovered ? 0xFF9AA6B8 : 0xFF596474;
            text = 0xFFE4E8F0;
        }
        drawRect(x, y, x + w, y + h, border);
        drawRect(x + 1, y + 1, x + w - 1, y + h - 1, fill);
        drawCenteredString(fontRendererObj, label, x + w / 2,
                y + (h - fontRendererObj.FONT_HEIGHT) / 2, text);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton)
            throws java.io.IOException {
        if (mouseButton != 0) return;

        int x = buttonLeft();
        int w = buttonWidth();
        if (mouseX >= x && mouseX < x + w
                && mouseY >= continueTop() && mouseY < continueTop() + 40) {
            continueDisconnect();
        } else if (mouseX >= x && mouseX < x + w
                && mouseY >= cancelTop() && mouseY < cancelTop() + 36) {
            mc.displayGuiScreen(pauseScreen);
        }
    }

    private void continueDisconnect() {
        try {
            Method action = pauseScreen.getClass().getDeclaredMethod(
                    "actionPerformed", GuiButton.class);
            action.setAccessible(true);
            action.invoke(pauseScreen, new GuiButton(1, 0, 0, 0, 0, ""));
        } catch (Exception e) {
            mc.displayGuiScreen(pauseScreen);
            throw new RuntimeException(
                    "Could not continue the vanilla disconnect action", e);
        }
    }

    @Override
    public boolean doesGuiPauseGame() {
        return true;
    }
}
