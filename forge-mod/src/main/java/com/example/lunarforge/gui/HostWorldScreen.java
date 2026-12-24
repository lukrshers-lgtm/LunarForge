package com.example.lunarforge.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.GameType;
import net.minecraft.server.integrated.IntegratedServer;

import java.io.IOException;

/**
 * Forge-native Host World screen.
 *
 * This is an independent 1.8.9 implementation of the host-world workflow.
 * Lunar's original screen depends on its private hosting service; this screen
 * uses Minecraft's supported integrated-server LAN hosting API instead.
 */
public final class HostWorldScreen extends GuiScreen {
    private final GuiScreen parent;
    private GameType gameType = GameType.SURVIVAL;
    private EnumDifficulty difficulty = EnumDifficulty.NORMAL;
    private boolean allowCheats;
    private int maxPlayers = 8;
    private String status = "LAN hosting is visible to players on your local network.";

    public HostWorldScreen(GuiScreen parent) {
        this.parent = parent;
    }

    @Override
    public void initGui() {
        this.buttonList.clear();
        int center = this.width / 2;
        int top = this.height / 4;

        this.buttonList.add(new GuiButton(0, center - 100, top + 132, 200, 20, "Back"));
        this.buttonList.add(new GuiButton(1, center - 100, top + 156, 200, 20, "Start LAN World"));
        this.buttonList.add(new GuiButton(2, center - 100, top + 12, 200, 20, "Game Mode: " + gameType.getName()));
        this.buttonList.add(new GuiButton(3, center - 100, top + 36, 200, 20, "Difficulty: " + difficulty.getDifficultyResourceKey()));
        this.buttonList.add(new GuiButton(4, center - 100, top + 60, 200, 20, "Allow Cheats: " + (allowCheats ? "ON" : "OFF")));
        this.buttonList.add(new GuiButton(5, center - 100, top + 84, 98, 20, "Slots: -"));
        this.buttonList.add(new GuiButton(6, center + 2, top + 84, 98, 20, "Slots: +"));
    }

    @Override
    protected void actionPerformed(GuiButton button) throws IOException {
        if (!button.enabled) return;

        switch (button.id) {
            case 0:
                this.mc.displayGuiScreen(parent);
                return;
            case 1:
                startHosting();
                return;
            case 2:
                GameType[] modes = {GameType.SURVIVAL, GameType.CREATIVE, GameType.ADVENTURE, GameType.SPECTATOR};
                gameType = modes[(indexOf(modes, gameType) + 1) % modes.length];
                break;
            case 3:
                EnumDifficulty[] difficulties = {EnumDifficulty.PEACEFUL, EnumDifficulty.EASY, EnumDifficulty.NORMAL, EnumDifficulty.HARD};
                difficulty = difficulties[(indexOf(difficulties, difficulty) + 1) % difficulties.length];
                break;
            case 4:
                allowCheats = !allowCheats;
                break;
            case 5:
                maxPlayers = Math.max(2, maxPlayers - 1);
                break;
            case 6:
                maxPlayers = Math.min(20, maxPlayers + 1);
                break;
            default:
                return;
        }
        initGui();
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
            status = "Host World is only available while playing a single-player world.";
            return;
        }

        try {
            server.getConfigurationManager().setMaxPlayers(maxPlayers);
            server.setDifficultyForAllWorlds(difficulty);
            String port = server.shareToLAN(gameType, allowCheats);
            if (port != null) {
                Minecraft.getMinecraft().displayGuiScreen(null);
            } else {
                status = "Minecraft could not open this world to LAN.";
            }
        } catch (Exception exception) {
            status = "Could not start LAN hosting: " + exception.getClass().getSimpleName();
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        this.drawDefaultBackground();
        drawCenteredString(this.fontRendererObj, "Host World", this.width / 2, this.height / 4 - 8, 0xFFFFFF);
        drawCenteredString(this.fontRendererObj, "Choose the settings for your local LAN world.", this.width / 2, this.height / 4 - 24, 0xAAAAAA);
        drawCenteredString(this.fontRendererObj, status, this.width / 2, this.height / 4 + 112, 0xBBBBBB);

        for (GuiButton button : this.buttonList) {
            if (button.id == 2) button.displayString = "Game Mode: " + gameType.getName();
            if (button.id == 3) button.displayString = "Difficulty: " + difficulty.getDifficultyResourceKey();
            if (button.id == 4) button.displayString = "Allow Cheats: " + (allowCheats ? "ON" : "OFF");
            if (button.id == 5) button.displayString = "Slots: " + maxPlayers + " (-)";
            if (button.id == 6) button.displayString = "Slots: " + maxPlayers + " (+)";
        }
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @Override
    public void onGuiClosed() {
        super.onGuiClosed();
    }

    @Override
    public boolean doesGuiPauseGame() {
        return true;
    }
}
