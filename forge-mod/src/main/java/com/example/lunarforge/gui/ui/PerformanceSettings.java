package com.example.lunarforge.gui.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;

/**
 * Applies the performance settings that map directly to Minecraft 1.8.9
 * GameSettings. Options requiring renderer hooks are handled by their
 * respective render hooks rather than by changing unrelated vanilla settings.
 */
public final class PerformanceSettings {
    private static int originalLimit = -1;
    private static int lastAppliedLimit = -1;

    private PerformanceSettings() {}

    public static boolean hideEnchantmentGlint() {
        UiModel model = com.example.lunarforge.module.ModuleManager.model();
        return model != null && "Off".equalsIgnoreCase(model.value("performance", "enchantmentGlint", "All"));
    }

    public static void apply() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc == null || mc.gameSettings == null) return;
        UiModel model = com.example.lunarforge.module.ModuleManager.model();
        if (model == null) return;

        boolean shadows = model.flag("performance", "shadow", true);
        mc.gameSettings.entityShadows = shadows;

        int current = mc.gameSettings.limitFramerate;
        if (lastAppliedLimit == -1) {
            originalLimit = current;
        } else if (current != lastAppliedLimit) {
            // Preserve changes made through Minecraft's own video settings.
            originalLimit = current;
        }

        int target = -1;
        if (mc.currentScreen instanceof GuiMainMenu
                || mc.currentScreen instanceof com.example.lunarforge.gui.home.LunarHomeScreen) {
            target = Math.round(model.number("performance", "maxMainMenuFps", 120));
        } else if (model.flag("performance", "limitUnfocusedFps", true) && !org.lwjgl.opengl.Display.isActive()) {
            target = Math.round(model.number("performance", "maxUnfocusedFps", 30));
        }

        if (target > 0) {
            target = Math.max(10, Math.min(240, target));
            mc.gameSettings.limitFramerate = target;
            lastAppliedLimit = target;
        } else {
            if (lastAppliedLimit != -1) mc.gameSettings.limitFramerate = originalLimit;
            lastAppliedLimit = -1;
        }
    }
}
