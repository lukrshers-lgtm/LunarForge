package com.example.lunarforge.fabric;

import net.fabricmc.api.ClientModInitializer;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Legacy Fabric entry point.
 *
 * Forge event-bus registrations and coremod transformers must be ported
 * explicitly; Forge classes are intentionally not imported into this source set.
 */
public final class LunarForgeFabricClient implements ClientModInitializer {
    public static final String MOD_ID = "lunarforge_fabric";
    public static final Logger LOGGER = LogManager.getLogger("LunarForge Fabric");

    @Override
    public void onInitializeClient() {
        LOGGER.info("LunarForge Legacy Fabric 1.8.9 bootstrap initialized.");
        // Port feature registration, key bindings, HUD rendering, screens,
        // waypoints, cosmetics and networking here in Fabric-compatible layers.
    }
}
