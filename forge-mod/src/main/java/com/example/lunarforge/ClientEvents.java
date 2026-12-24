package com.example.lunarforge;

import com.example.lunarforge.feature.FeatureManager;
import com.example.lunarforge.cosmetics.emote.Emotes;
import com.example.lunarforge.gui.LunarMovementScreen;
import com.example.lunarforge.splash.LunarSplash;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import org.lwjgl.input.Keyboard;

public final class ClientEvents {
    private static final String KEY_CATEGORY = "key.categories.lunarforge";

    private final FeatureManager features;
    private boolean networkStarted;
    private final KeyBinding openMenu = new KeyBinding(
        "key.lunarforge.open_menu",
        Keyboard.KEY_RSHIFT,
        KEY_CATEGORY
    );

    private final KeyBinding emoteWheel = new KeyBinding("key.lunarforge.emote_wheel", Keyboard.KEY_B, KEY_CATEGORY);
    private final KeyBinding stopEmote = new KeyBinding("key.lunarforge.stop_emote", Keyboard.KEY_X, KEY_CATEGORY);
    private final KeyBinding addWaypoint = new KeyBinding("key.lunarforge.add_waypoint", Keyboard.KEY_N, KEY_CATEGORY);
    private final KeyBinding waypointNavigator = new KeyBinding("key.lunarforge.waypoint_navigator", Keyboard.KEY_M, KEY_CATEGORY);

    public ClientEvents(FeatureManager features) {
        this.features = features;
    }

    public void registerKeyBindings() {
        try {
            int saved = Integer.parseInt(features.get("menuKey", "" + Keyboard.KEY_RSHIFT));
            if (saved > Keyboard.KEY_NONE && saved < Keyboard.KEYBOARD_SIZE) openMenu.setKeyCode(saved);
        } catch (NumberFormatException ignored) {  }
        ClientRegistry.registerKeyBinding(openMenu);
        ClientRegistry.registerKeyBinding(emoteWheel);
        ClientRegistry.registerKeyBinding(stopEmote);
        ClientRegistry.registerKeyBinding(addWaypoint);
        ClientRegistry.registerKeyBinding(waypointNavigator);
        KeyBinding.resetKeyBindingArrayAndHash();
    }

    @SubscribeEvent
    public void onPauseMenuInit(GuiScreenEvent.InitGuiEvent.Post event) {
        if (!(event.gui instanceof net.minecraft.client.gui.GuiIngameMenu)) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (!mc.isSingleplayer() || mc.getIntegratedServer() == null) return;

        event.buttonList.add(new net.minecraft.client.gui.GuiButton(
            112,
            event.gui.width / 2 - 100,
            event.gui.height / 4 + 144,
            200,
            20,
            "Host World"
        ));
    }

    @SubscribeEvent
    public void onHostWorldButton(GuiScreenEvent.ActionPerformedEvent.Pre event) {
        if (!(event.gui instanceof net.minecraft.client.gui.GuiIngameMenu)
            || event.button == null || event.button.id != 112) return;

        event.setCanceled(true);
        Minecraft.getMinecraft().displayGuiScreen(
            new com.example.lunarforge.gui.HostWorldScreen((net.minecraft.client.gui.GuiScreen) event.gui)
        );
    }

    @SubscribeEvent
    public void onActionPerformed(GuiScreenEvent.ActionPerformedEvent.Pre event) {
        if (!features.get("general.smartDisconnect", "true").equalsIgnoreCase("true")) return;
        if (!(event.gui instanceof net.minecraft.client.gui.GuiIngameMenu) || event.button == null || event.button.id != 1) return;
        final net.minecraft.client.gui.GuiScreen pauseMenu = (net.minecraft.client.gui.GuiScreen) event.gui;
        event.setCanceled(true);
        final Minecraft mc = Minecraft.getMinecraft();
        mc.displayGuiScreen(new com.example.lunarforge.gui.LunarConfirmScreen("smartDisconnect", accepted -> {
            if (!accepted) {
                mc.displayGuiScreen(pauseMenu);
                return;
            }
            // Confirmation is already complete; disconnect directly.
            // Reflection into GuiIngameMenu is unsafe with obfuscated runtime names.
            if (mc.theWorld != null) {
                mc.theWorld.sendQuittingDisconnectingPacket();
            }
            mc.loadWorld(null);
            mc.displayGuiScreen(new net.minecraft.client.gui.GuiMainMenu());
        }));
    }

    @SubscribeEvent
    public void onGuiOpen(GuiOpenEvent event) {
        LunarSplash.finish();
        if (event.gui instanceof net.minecraft.client.gui.GuiMainMenu)
            event.gui = new com.example.lunarforge.gui.home.LunarHomeScreen(features, openMenu);
    }

    @SubscribeEvent
    public void onKeyInput(InputEvent.KeyInputEvent event) {
        if (Keyboard.getEventKeyState()) {
            com.example.lunarforge.gui.ui.UiModel ui = com.example.lunarforge.module.ModuleManager.model();
            if (ui != null) {
                try {
                    int cycleKey = Integer.parseInt(ui.store.get("generalKey.cycleProfiles", "0"));
                    if (cycleKey > 0 && Keyboard.getEventKey() == cycleKey) ui.cycleProfile();
                } catch (NumberFormatException ignored) { }
            }
        }
        if (openMenu.isPressed()) {
            Minecraft mc = Minecraft.getMinecraft();
            if (mc.theWorld != null && mc.currentScreen == null) mc.displayGuiScreen(new LunarMovementScreen(features, openMenu));
        }
        if (addWaypoint.isPressed()) {
            com.example.lunarforge.waypoint.WaypointManager.openCreateScreen();
        }
        if (waypointNavigator.isPressed()) {
            com.example.lunarforge.waypoint.WaypointManager.openNavigatorScreen();
        }
        if (stopEmote.isPressed()) {
            Minecraft mc = Minecraft.getMinecraft();
            if (mc.thePlayer != null && mc.currentScreen == null) Emotes.stop(mc.thePlayer);
        }
        if (emoteWheel.isPressed()) {
            Minecraft mc = Minecraft.getMinecraft();
            if (mc.theWorld != null && mc.currentScreen == null) mc.displayGuiScreen(new com.example.lunarforge.gui.locker.EmoteWheelScreen(emoteWheel));
        }
    }

    @SubscribeEvent
    public void onClientTick(net.minecraftforge.fml.common.gameevent.TickEvent.ClientTickEvent event) {
        if (event.phase != net.minecraftforge.fml.common.gameevent.TickEvent.Phase.END || networkStarted) return;
        Minecraft mc = Minecraft.getMinecraft();
        // Start optional network integrations only after a world is active. This
        // keeps background authentication and build-fetch threads out of the
        // fragile Forge/Minecraft startup and sound-engine initialization phase.
        if (mc.thePlayer == null || mc.theWorld == null) return;
        networkStarted = true;
        com.example.lunarforge.net.LunarNetwork.init();
    }

    @SubscribeEvent
    public void onWorldRenderLast(RenderWorldLastEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null || mc.thePlayer == null) return;
        com.example.lunarforge.module.modules.visual.ModuleColorSaturation.postProcess(mc.getFramebuffer());
    }

    @SubscribeEvent
    public void onRenderTick(net.minecraftforge.fml.common.gameevent.TickEvent.RenderTickEvent event) {
        if (event.phase == net.minecraftforge.fml.common.gameevent.TickEvent.Phase.END) { com.example.lunarforge.gui.ui.PerformanceSettings.apply(); com.example.lunarforge.gui.LunarNotifications.render(); }
    }

    @SubscribeEvent
    public void onRenderText(RenderGameOverlayEvent.Text event) {
        if (Minecraft.getMinecraft().currentScreen instanceof LunarMovementScreen) return;
        if (features.isHudVisible()) {
            features.renderHud(event.resolution);
        }
    }
}
