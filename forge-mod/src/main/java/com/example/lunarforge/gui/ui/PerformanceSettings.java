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
    private static boolean capturedVideoSettings;
    private static boolean originalFancyGraphics, originalAmbientOcclusion, originalVsync, originalVbo, originalViewBobbing;
    private static int originalClouds, originalParticles, originalMipmaps, originalRenderDistance;
    private static float originalEntityDistance;

    private PerformanceSettings() {}

    public static boolean turboNametags() {
        UiModel model = com.example.lunarforge.module.ModuleManager.model();
        return model != null && model.flag("performance", "turboNametags", false);
    }
    public static boolean renderRegions() {
        UiModel model = com.example.lunarforge.module.ModuleManager.model();
        return model != null && model.flag("performance", "renderRegions", false);
    }
    public static boolean hudCaching() {
        UiModel model = com.example.lunarforge.module.ModuleManager.model();
        return model != null && model.flag("performance", "hudCaching", false);
    }
    public static boolean hidePlacedSkulls() {
        UiModel model = com.example.lunarforge.module.ModuleManager.model();
        return model != null && model.flag("performance", "hidePlacedSkulls", false);
    }

    public static boolean hideEndPortals() {
        UiModel model = com.example.lunarforge.module.ModuleManager.model();
        return model != null && "All".equalsIgnoreCase(model.value("performance", "hideEndPortals", "Never"));
    }

    public static long chunkUpdateDeadline(long deadline) {
        UiModel model = com.example.lunarforge.module.ModuleManager.model();
        if (model == null) return deadline;
        String level = model.value("performance", "lazyChunkLoading", "High");
        double fraction = ("Lowest".equalsIgnoreCase(level) || "Low".equalsIgnoreCase(level)) ? 0.75D : "High".equalsIgnoreCase(level) ? 0.50D : 1.0D;
        if (fraction >= 1.0D) return deadline;
        long now = System.nanoTime();
        long remaining = deadline - now;
        return remaining <= 0L ? deadline : now + (long)(remaining * fraction);
    }
    public static boolean allowNametagRegion(net.minecraft.entity.Entity entity) {
        if (!renderRegions() || entity == null) return true;
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getMinecraft();
        if (mc.thePlayer == null) return true;
        int dx = Math.abs((entity.chunkCoordX >> 4) - (mc.thePlayer.chunkCoordX >> 4));
        int dz = Math.abs((entity.chunkCoordZ >> 4) - (mc.thePlayer.chunkCoordZ >> 4));
        UiModel model = com.example.lunarforge.module.ModuleManager.model();
        String level = model == null ? "Medium" : model.value("performance", "entities", "Medium");
        int radius = "High".equalsIgnoreCase(level) ? 8 : ("Medium".equalsIgnoreCase(level) ? 4 : 2);
        return dx <= radius && dz <= radius;
    }

    public static boolean allowEntityRender(net.minecraft.entity.Entity entity) {
        UiModel model = com.example.lunarforge.module.ModuleManager.model();
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getMinecraft();
        if (model == null || mc.thePlayer == null || entity == null || entity instanceof net.minecraft.entity.player.EntityPlayer) return true;
        String level = model.value("performance", "entities", "Medium");
        double limit = ("Lowest".equalsIgnoreCase(level) || "Low".equalsIgnoreCase(level)) ? 32.0D : "High".equalsIgnoreCase(level) ? 128.0D : 64.0D;
        if (entity.getDistanceSqToEntity(mc.thePlayer) > limit * limit) return false;
        if (renderRegions()) {
            int dx = Math.abs((entity.chunkCoordX >> 4) - (mc.thePlayer.chunkCoordX >> 4));
            int dz = Math.abs((entity.chunkCoordZ >> 4) - (mc.thePlayer.chunkCoordZ >> 4));
            int regionRadius = "High".equalsIgnoreCase(level) ? 8 : ("Medium".equalsIgnoreCase(level) ? 4 : 2);
            if (dx > regionRadius || dz > regionRadius) return false;
        }
        return true;
    }

    public static boolean allowTileEntityRender(net.minecraft.tileentity.TileEntity tile) {
        UiModel model = com.example.lunarforge.module.ModuleManager.model();
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getMinecraft();
        if (model == null || mc.thePlayer == null || tile == null) return true;
        String level = model.value("performance", "tileEntities", "Medium");
        double limit = ("Lowest".equalsIgnoreCase(level) || "Low".equalsIgnoreCase(level)) ? 16.0D : "High".equalsIgnoreCase(level) ? 64.0D : 32.0D;
        return tile.getDistanceSq(mc.thePlayer.posX, mc.thePlayer.posY, mc.thePlayer.posZ) <= limit * limit;
    }
    public static boolean hideFoliage(net.minecraft.block.state.IBlockState state) {
        UiModel model = com.example.lunarforge.module.ModuleManager.model();
        if (model == null || !model.flag("performance", "hideFoliage", false) || state == null) return false;
        net.minecraft.block.Block block = state.getBlock();
        // Hide ground vegetation only. Tree leaves, saplings, and vines stay visible.
        return block == net.minecraft.init.Blocks.tallgrass
            || block == net.minecraft.init.Blocks.double_plant
            || block == net.minecraft.init.Blocks.yellow_flower
            || block == net.minecraft.init.Blocks.red_flower
            || block == net.minecraft.init.Blocks.deadbush
            || block == net.minecraft.init.Blocks.reeds
            || block == net.minecraft.init.Blocks.waterlily;
    }
    public static boolean hideEnchantmentGlint() {
        UiModel model = com.example.lunarforge.module.ModuleManager.model();
        return model != null && "Off".equalsIgnoreCase(model.value("performance", "enchantmentGlint", "All"));
    }

    public static void apply() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc == null || mc.gameSettings == null) return;
        UiModel model = com.example.lunarforge.module.ModuleManager.model();
        if (model == null) return;

        if (!capturedVideoSettings) {
            originalFancyGraphics = mc.gameSettings.fancyGraphics;
            originalAmbientOcclusion = mc.gameSettings.ambientOcclusion;
            originalVsync = mc.gameSettings.enableVsync;
            originalVbo = mc.gameSettings.useVbo;
            originalViewBobbing = mc.gameSettings.viewBobbing;
            originalClouds = mc.gameSettings.clouds;
            originalParticles = mc.gameSettings.particleSetting;
            originalMipmaps = mc.gameSettings.mipmapLevels;
            originalRenderDistance = mc.gameSettings.renderDistanceChunks;
            originalEntityDistance = mc.gameSettings.entityDistanceScaling;
            capturedVideoSettings = true;
        }

        mc.gameSettings.fancyGraphics = model.flag("performance", "fastGraphics", false) ? false : originalFancyGraphics;
        mc.gameSettings.clouds = model.flag("performance", "disableClouds", false) ? 0 : originalClouds;
        mc.gameSettings.particleSetting = model.flag("performance", "minimalParticles", false) ? 2 : originalParticles;
        mc.gameSettings.ambientOcclusion = model.flag("performance", "disableSmoothLighting", false) ? false : originalAmbientOcclusion;
        mc.gameSettings.mipmapLevels = model.flag("performance", "disableMipmaps", false) ? 0 : originalMipmaps;
        mc.gameSettings.enableVsync = model.flag("performance", "disableVsync", false) ? false : originalVsync;
        mc.gameSettings.useVbo = model.flag("performance", "forceVbo", false) ? true : originalVbo;
        mc.gameSettings.entityDistanceScaling = model.flag("performance", "reduceEntityDistance", false) ? 0.5F : originalEntityDistance;
        mc.gameSettings.viewBobbing = model.flag("performance", "disableViewBobbing", false) ? false : originalViewBobbing;
        mc.gameSettings.renderDistanceChunks = model.flag("performance", "capRenderDistance", false)
            ? Math.min(8, originalRenderDistance) : originalRenderDistance;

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
        if (model.flag("performance", "limitUnfocusedFps", true) && !org.lwjgl.opengl.Display.isActive()) {
            target = Math.round(model.number("performance", "maxUnfocusedFps", 30));
        } else if (mc.currentScreen instanceof GuiMainMenu
                || mc.currentScreen instanceof com.example.lunarforge.gui.home.LunarHomeScreen) {
            target = Math.round(model.number("performance", "maxMainMenuFps", 120));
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
