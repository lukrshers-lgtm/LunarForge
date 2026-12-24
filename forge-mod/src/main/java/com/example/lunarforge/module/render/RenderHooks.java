package com.example.lunarforge.module.render;

import com.example.lunarforge.module.modules.visual.ModuleColorSaturation;
import com.example.lunarforge.module.modules.visual.ModuleMenuBlur;
import com.example.lunarforge.module.modules.visual.ModuleMotionBlur;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.shader.Framebuffer;

public final class RenderHooks {
    private RenderHooks() {}

    public static void postProcess(float partialTicks) {
        Minecraft mc = Minecraft.getMinecraft();

        // EntityRenderer also runs while Minecraft is transitioning out of a world.
        // Do not touch post-processing framebuffers during disconnect/world teardown.
        if (mc.theWorld == null || mc.thePlayer == null || !OpenGlHelper.isFramebufferEnabled()) return;

        Framebuffer main = mc.getFramebuffer();
        if (main == null || main.framebufferTexture <= 0 || main.framebufferWidth <= 0 || main.framebufferHeight <= 0) return;

        ModuleColorSaturation.postProcess(main);
        ModuleMotionBlur.postProcess(main);
        ModuleMenuBlur.postProcess(main);

        // A module may have skipped its pass; restore the main target only while it is valid.
        main.bindFramebuffer(true);
    }
}
