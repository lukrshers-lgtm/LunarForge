package com.example.lunarforge.module;

import com.example.lunarforge.module.modules.hud.ModuleCombo;
import com.example.lunarforge.module.modules.hud.ModuleReachDisplay;
import net.minecraft.entity.Entity;
import net.minecraft.network.play.server.S19PacketEntityStatus;
import net.minecraft.client.Minecraft;

public final class CombatHooks {
    private CombatHooks() {}

    public static void status(S19PacketEntityStatus packet) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null) return;
        Entity entity = packet.getEntity(mc.theWorld);
        if (entity == null) return;
        Module combo = ModuleManager.get("combo");
        Module reach = ModuleManager.get("reach_display");
        if (combo instanceof ModuleCombo) ((ModuleCombo) combo).status(entity, packet.getOpCode());
        if (reach instanceof ModuleReachDisplay) ((ModuleReachDisplay) reach).status(entity, packet.getOpCode());
    }
}
