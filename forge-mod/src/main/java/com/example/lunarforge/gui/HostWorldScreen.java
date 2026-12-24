package com.example.lunarforge.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.server.integrated.IntegratedServer;
import net.minecraft.server.management.ServerConfigurationManager;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.WorldSettings;
import org.lwjgl.input.Keyboard;

import java.io.IOException;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

/**
 * Forge 1.8.9 implementation of Lunar's HostWorldScreen layout.
 *
 * Layout follows the reference screen: 256x272 popup, 30px side inset,
 * two-column option rows, section labels, header close control, footer
 * actions, and the original host-world option ordering. The hosting backend
 * is Minecraft's integrated-server LAN API rather than Lunar's private
 * online hosting service.
 */
public final class HostWorldScreen extends LcuiPopupScreen {
    private final LunarGfx gfx = new LunarGfx("host-world");
    private WorldSettings.GameType gameType = WorldSettings.GameType.SURVIVAL;
    private EnumDifficulty difficulty = EnumDifficulty.NORMAL;
    private boolean allowCheats;
    private int maxPlayers = 12;
    private String status = "Only players on your local network can join.";
    private TextLabelWidget statusWidget;

    private static final float W = 256.0F;
    private static final float H = 272.0F;
    private static final float SIDE_INSET = 30.0F;

    private static final int WHITE = 0xFFF5F5F5;
    private static final int MUTED = 0xFF999999;
    private static final int PANEL = 0xF20D0D0D;
    private static final int OPTION = 0x30202020;
    private static final int OPTION_HOVER = 0x55444444;
    private static final int ACCENT = 0xFF35C9F4;
    private static final int RED = 0xFFE14D4D;

    public HostWorldScreen(GuiScreen parent) {
        super(parent, W, H);
        this.popupContentTop = 27.0F;
    }

    @Override
    public void initGui() {
        super.initGui();
        gfx.setScale(new ScaledResolution(mc).getScaleFactor());
        clearWidgets();
        addWidget(new TextLabelWidget(gfx, "HOST WORLD", popupX, popupY + 7.0F, W, 18.0F,
            LunarGfx.RALEWAY_EXTRABOLD, 13.0F, WHITE, TextLabelWidget.Alignment.CENTER));
        addWidget(new TextLabelWidget(gfx, "WORLD OPTIONS", popupX + SIDE_INSET, popupY + 31.0F,
            W - SIDE_INSET * 2.0F, 12.0F, LunarGfx.ROBOTO_MEDIUM, 10.0F, MUTED,
            TextLabelWidget.Alignment.LEFT));
        addWidget(new TextLabelWidget(gfx, "PRIVACY SETTINGS", popupX + SIDE_INSET, popupY + 126.0F,
            W - SIDE_INSET * 2.0F, 12.0F, LunarGfx.ROBOTO_MEDIUM, 10.0F, MUTED,
            TextLabelWidget.Alignment.LEFT));
        statusWidget = new TextLabelWidget(gfx, status, popupX + 8.0F, popupY + 198.0F,
            W - 16.0F, 12.0F, LunarGfx.ROBOTO_LIGHT, 8.5F, MUTED,
            TextLabelWidget.Alignment.CENTER);
        addWidget(statusWidget);
    }

    private float x() { return popupX; }
    private float y() { return popupY; }

    private boolean hit(float rx, float ry, float rw, float rh, int mx, int my) {
        return isInsidePopup(rx, ry, rw, rh, mx, my);
    }

    private void text(String value, float px, float py, float size, int color) {
        gfx.text(value, LunarGfx.ROBOTO_MEDIUM, size, px, py, color);
    }

    private void centered(String value, float cx, float py, String font, float size, int color) {
        gfx.text(value, font, size, cx - gfx.textWidth(value, font, size) / 2.0F, py, color);
    }

    private void section(String value, float py) {
        LunarGfx.rect(x() + SIDE_INSET, py + 12.0F, x() + W - SIDE_INSET, py + 12.5F, 0x30FFFFFF);
    }

    private void option(String name, String value, float px, float py, float pw, int mx, int my) {
        text(name, px, py + 1.0F, 10.0F, MUTED);
        boolean hover = hit(px, py + 13.0F, pw, 19.0F, mx, my);
        gfx.roundRect(px, py + 13.0F, pw, 19.0F, 3.0F, hover ? OPTION_HOVER : OPTION);
        centered(value, px + pw / 2.0F, py + 18.0F, LunarGfx.ROBOTO_MEDIUM, 10.5F, WHITE);
    }

    private void footerButton(String value, float px, float py, float pw, boolean primary, boolean hover) {
        int fill = primary ? (hover ? 0xFF5AD9F7 : ACCENT) : (hover ? 0x55444444 : 0x30202020);
        gfx.roundRect(px, py, pw, 18.0F, 3.0F, fill);
        gfx.roundOutline(px, py, pw, 18.0F, 3.0F, 0.7F, primary ? 0x8055D9F7 : 0x40555555);
        centered(value, px + pw / 2.0F, py + 5.0F, LunarGfx.ROBOTO_MEDIUM, 10.0F, primary ? 0xFF111111 : WHITE);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();

        float px = x(), py = y();
        gfx.roundRect(px - 1.0F, py, W + 2.0F, H, 4.0F, 0x50000000);
        gfx.roundRect(px, py, W, H, 4.0F, PANEL);
        gfx.roundOutline(px, py, W, H, 4.0F, 0.8F, 0x50383838);

        // Header proportions and separators follow LcuiPopupScreen.
        gfx.roundRect(px + 1.0F, py + 1.0F, W - 2.0F, 23.0F, 3.0F, 0x18000000);
        centered("HOST WORLD", px + W / 2.0F, py + 7.0F,
            LunarGfx.RALEWAY_EXTRABOLD, 13.0F, WHITE);
        centered("×", px + W - 13.0F, py + 5.0F,
            LunarGfx.ROBOTO_MEDIUM, 16.0F,
            hit(px + W - 23.0F, py + 2.0F, 21.0F, 20.0F, mouseX, mouseY) ? WHITE : MUTED);

        float colW = (W - SIDE_INSET * 2.0F - 8.0F) / 2.0F;
        float left = px + SIDE_INSET;
        float right = left + colW + 8.0F;

        section("World Options", py + 31.0F);
        option("Allow Cheats", allowCheats ? "On" : "Off", left, py + 48.0F, colW, mouseX, mouseY);
        option("Game Mode", gameModeName(), right, py + 48.0F, colW, mouseX, mouseY);
        option("Difficulty", difficultyName(), left, py + 85.0F, colW, mouseX, mouseY);
        option("Max Players", String.valueOf(maxPlayers), right, py + 85.0F, colW, mouseX, mouseY);

        section("Privacy Settings", py + 126.0F);
        // Standalone Forge hosting uses Minecraft LAN sharing. Lunar's
        // Friends/Invite-only visibility options require Lunar's online service.
        option("World Privacy", "LAN Only", left, py + 143.0F, colW, mouseX, mouseY);
        option("Network", "Local Network", right, py + 143.0F, colW, mouseX, mouseY);

        centered(status, px + W / 2.0F, py + 198.0F, LunarGfx.ROBOTO_LIGHT, 8.5F,
            status.startsWith("Could") || status.startsWith("Minecraft") ? RED : MUTED);

        LunarGfx.rect(px + SIDE_INSET, py + 221.0F, px + W - SIDE_INSET, py + 221.5F, 0x30FFFFFF);
        float buttonY = py + H - 22.0F;
        float buttonW = colW + 3.0F;
        footerButton("CLOSE", left, buttonY,
            buttonW, false, hit(left, buttonY, buttonW, 18.0F, mouseX, mouseY));
        footerButton("HOST WORLD", right, buttonY,
            buttonW, true, hit(right, buttonY, buttonW, 18.0F, mouseX, mouseY));

        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    private String gameModeName() {
        switch (gameType) {
            case CREATIVE: return "Creative";
            case ADVENTURE: return "Adventure";
            case SPECTATOR: return "Spectator";
            default: return "Survival";
        }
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

        float px = x(), py = y();
        float colW = (W - SIDE_INSET * 2.0F - 8.0F) / 2.0F;
        float left = px + SIDE_INSET;
        float right = left + colW + 8.0F;
        float buttonY = py + H - 22.0F;
        float buttonW = colW + 3.0F;

        if (hit(px + W - 23.0F, py + 2.0F, 21.0F, 20.0F, mouseX, mouseY)
            || hit(left, buttonY, buttonW, 18.0F, mouseX, mouseY)) {
            returnToParent();
        } else if (hit(right, buttonY, buttonW, 18.0F, mouseX, mouseY)) {
            startHosting();
        } else if (hit(left, py + 61.0F, colW, 19.0F, mouseX, mouseY)) {
            allowCheats = !allowCheats;
        } else if (hit(right, py + 61.0F, colW, 19.0F, mouseX, mouseY)) {
            WorldSettings.GameType[] modes = {WorldSettings.GameType.SURVIVAL, WorldSettings.GameType.CREATIVE, WorldSettings.GameType.ADVENTURE, WorldSettings.GameType.SPECTATOR};
            gameType = modes[(indexOf(modes, gameType) + 1) % modes.length];
        } else if (hit(left, py + 98.0F, colW, 19.0F, mouseX, mouseY)) {
            EnumDifficulty[] values = {EnumDifficulty.PEACEFUL, EnumDifficulty.EASY, EnumDifficulty.NORMAL, EnumDifficulty.HARD};
            difficulty = values[(indexOf(values, difficulty) + 1) % values.length];
        } else if (hit(right, py + 98.0F, colW, 19.0F, mouseX, mouseY)) {
            maxPlayers = maxPlayers >= 20 ? 2 : maxPlayers + 1;
        }
    }

    private static int indexOf(WorldSettings.GameType[] values, WorldSettings.GameType value) {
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
            ReflectionHelper.setPrivateValue(ServerConfigurationManager.class, server.getConfigurationManager(), Integer.valueOf(maxPlayers), "maxPlayers", "field_72405_c");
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
        if (keyCode == Keyboard.KEY_ESCAPE) returnToParent();
        else super.keyTyped(typedChar, keyCode);
    }

    @Override
    public void onGuiClosed() {
        gfx.release();
        super.onGuiClosed();
    }
}
