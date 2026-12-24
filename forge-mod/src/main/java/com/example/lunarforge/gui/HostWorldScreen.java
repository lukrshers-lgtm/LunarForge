package com.example.lunarforge.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.server.integrated.IntegratedServer;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.GameType;
import org.lwjgl.input.Keyboard;

import java.io.IOException;

/**
 * Lunar-styled Host World screen for Forge 1.8.9.
 * Uses Minecraft's integrated-server LAN hosting API; Lunar's private hosting
 * and friends services are not available in this standalone Forge mod.
 */
public final class HostWorldScreen extends GuiScreen {
    private final GuiScreen parent;
    private final LunarGfx gfx = new LunarGfx("host-world");
    private GameType gameType = GameType.SURVIVAL;
    private EnumDifficulty difficulty = EnumDifficulty.NORMAL;
    private boolean allowCheats;
    private int maxPlayers = 8;
    private String status = "Only players on your local network can join.";

    private static final int TEXT = 0xFFF2F2F2;
    private static final int MUTED = 0xFF9B9B9B;
    private static final int PANEL = 0xE6101010;
    private static final int ROW = 0x302B2B2B;
    private static final int ROW_HOVER = 0x55444444;
    private static final int ACCENT = 0xFF35C9F4;

    public HostWorldScreen(GuiScreen parent) {
        this.parent = parent;
    }

    @Override
    public void initGui() {
        gfx.setScale(new ScaledResolution(mc).getScaleFactor());
    }

    private float panelX() { return width / 2.0f - 174.0f; }
    private float panelY() { return height / 2.0f - 137.0f; }
    private boolean inside(float x, float y, float w, float h, int mx, int my) {
        return mx >= x && my >= y && mx < x + w && my < y + h;
    }

    private void label(String value, float x, float y, int color) {
        gfx.text(value, LunarGfx.ROBOTO_MEDIUM, 14, x, y, color);
    }

    private void centered(String value, float cx, float y, String font, float size, int color) {
        gfx.text(value, font, size, cx - gfx.textWidth(value, font, size) / 2.0f, y, color);
    }

    private void option(float x, float y, float w, String value, boolean hover) {
        gfx.roundRect(x, y, w, 24, 4, hover ? ROW_HOVER : ROW);
        gfx.roundOutline(x, y, w, 24, 4, 1, 0x30252525);
        centered(value, x + w / 2.0f, y + 6, LunarGfx.ROBOTO_MEDIUM, 13, TEXT);
    }

    private void actionButton(float x, float y, float w, String value, boolean primary, boolean hover) {
        int fill = primary ? (hover ? 0xFF54D8FA : ACCENT) : (hover ? 0x55444444 : 0x302B2B2B);
        gfx.roundRect(x, y, w, 25, 4, fill);
        gfx.roundOutline(x, y, w, 25, 4, 1, primary ? 0x8055D9F7 : 0x40252525);
        centered(value, x + w / 2.0f, y + 7, LunarGfx.ROBOTO_MEDIUM, 13, primary ? 0xFF101010 : TEXT);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        float x = panelX(), y = panelY(), w = 348, h = 274;
        gfx.roundRect(x - 3, y - 3, w + 6, h + 6, 7, 0x30000000);
        gfx.roundOutline(x, y, w, h, 6, 1, 0x50383838);
        gfx.roundRect(x, y, w, h, 6, PANEL);

        // Lunar-style title bar and separator.
        gfx.roundRect(x + 1, y + 1, w - 2, 34, 5, 0x251FFFFFFF);
        centered("HOST WORLD", width / 2.0f, y + 12, LunarGfx.RALEWAY_EXTRABOLD, 19, TEXT);
        LunarGfx.rect(x + 14, y + 39, x + w - 14, y + 39.5f, 0x30FFFFFF);

        float left = x + 18, right = x + 176, rowW = 154;
        String[] names = {"Game Mode", "Difficulty", "Allow Cheats", "Max Players"};
        String[] values = {gameType.getName(), difficultyName(), allowCheats ? "Enabled" : "Disabled", String.valueOf(maxPlayers)};
        for (int i = 0; i < names.length; i++) {
            float ry = y + 52 + i * 34;
            label(names[i], left, ry + 6, MUTED);
            if (i < 3) {
                option(right, ry, rowW, values[i], inside(right, ry, rowW, 24, mouseX, mouseY));
            } else {
                option(right, ry, 94, values[i] + " players", false);
                actionButton(right + 98, ry, 26, "-", false, inside(right + 98, ry, 26, 24, mouseX, mouseY));
                actionButton(right + 128, ry, 26, "+", false, inside(right + 128, ry, 26, 24, mouseX, mouseY));
            }
        }

        centered(status, width / 2.0f, y + 194, LunarGfx.ROBOTO_LIGHT, 11, status.startsWith("Could") || status.startsWith("Minecraft") ? 0xFFFF7777 : MUTED);
        LunarGfx.rect(x + 14, y + 214, x + w - 14, y + 214.5f, 0x30FFFFFF);
        actionButton(x + 18, y + 232, 146, "BACK", false, inside(x + 18, y + 232, 146, 25, mouseX, mouseY));
        actionButton(x + 184, y + 232, 146, "START LAN WORLD", true, inside(x + 184, y + 232, 146, 25, mouseX, mouseY));

        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    private String difficultyName() {
        switch (difficulty) {
            case PEACEFUL: return "Peaceful";
            case EASY: return "Easy";
            case HARD: return "Hard";
            default: return "Normal";
        }
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        super.mouseClicked(mouseX, mouseY, mouseButton);
        if (mouseButton != 0) return;
        float x = panelX(), y = panelY(), right = x + 176;
        if (inside(x + 18, y + 232, 146, 25, mouseX, mouseY)) {
            mc.displayGuiScreen(parent);
        } else if (inside(x + 184, y + 232, 146, 25, mouseX, mouseY)) {
            startHosting();
        } else if (inside(right, y + 52, 154, 24, mouseX, mouseY)) {
            GameType[] modes = {GameType.SURVIVAL, GameType.CREATIVE, GameType.ADVENTURE, GameType.SPECTATOR};
            gameType = modes[(indexOf(modes, gameType) + 1) % modes.length];
        } else if (inside(right, y + 86, 154, 24, mouseX, mouseY)) {
            EnumDifficulty[] values = {EnumDifficulty.PEACEFUL, EnumDifficulty.EASY, EnumDifficulty.NORMAL, EnumDifficulty.HARD};
            difficulty = values[(indexOf(values, difficulty) + 1) % values.length];
        } else if (inside(right, y + 120, 154, 24, mouseX, mouseY)) {
            allowCheats = !allowCheats;
        } else if (inside(right + 98, y + 154, 26, 24, mouseX, mouseY)) {
            maxPlayers = Math.max(2, maxPlayers - 1);
        } else if (inside(right + 128, y + 154, 26, 24, mouseX, mouseY)) {
            maxPlayers = Math.min(20, maxPlayers + 1);
        }
    }

    private static int indexOf(GameType[] values, GameType value) {
        for (int i = 0; i < values.length; i++) if (values[i] == value) return i;
        return 0;
    }

    private static int indexOf(EnumDifficulty[] values, EnumDifficulty value) {
        for (int i = 0; i < values.length; i++) if (values[i] == value) return i;
        return 0;
    }

    private void startHosting() {
        IntegratedServer server = Minecraft.getMinecraft().getIntegratedServer();
        if (server == null) {
            status = "Host World is only available in singleplayer.";
            return;
        }
        try {
            server.getConfigurationManager().setMaxPlayers(maxPlayers);
            server.setDifficultyForAllWorlds(difficulty);
            String port = server.shareToLAN(gameType, allowCheats);
            if (port != null) {
                mc.displayGuiScreen(null);
            } else {
                status = "Minecraft could not open this world to LAN.";
            }
        } catch (Exception exception) {
            status = "Could not start LAN hosting: " + exception.getClass().getSimpleName();
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (keyCode == Keyboard.KEY_ESCAPE) mc.displayGuiScreen(parent);
        else super.keyTyped(typedChar, keyCode);
    }

    @Override
    public void onGuiClosed() {
        gfx.release();
        super.onGuiClosed();
    }

    @Override
    public boolean doesGuiPauseGame() {
        return true;
    }
}
