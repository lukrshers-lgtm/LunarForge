package com.example.lunarforge.module.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.opengl.GL11;

/** Draws the Lunar mark beside the local player's rendered nametag. */
public final class OwnNametagLogo {
    private static final ResourceLocation LOGO =
        new ResourceLocation("lunarforge", "textures/logo/logo-16x16.png");

    @SubscribeEvent
    public void onNametag(RenderLivingEvent.Specials.Post event) {
        if (!(event.entity instanceof EntityPlayer)) return;

        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayer player = (EntityPlayer) event.entity;
        if (mc.thePlayer == null ||
            !player.getUniqueID().equals(mc.thePlayer.getUniqueID())) return;
        if (!Minecraft.isGuiEnabled() || player.isInvisibleToPlayer(mc.thePlayer)) return;

        RenderManager rm = mc.getRenderManager();
        String label = player.getDisplayName().getFormattedText();
        float halfWidth = mc.fontRendererObj.getStringWidth(label) / 2.0F;
        float y = (float) event.y + player.height + 0.5F
            - (player.isChild() ? player.height / 2.0F : 0.0F);

        GlStateManager.pushMatrix();
        GlStateManager.translate((float) event.x, y, (float) event.z);
        GL11.glNormal3f(0.0F, 1.0F, 0.0F);
        GlStateManager.rotate(-rm.playerViewY, 0.0F, 1.0F, 0.0F);
        GlStateManager.rotate(rm.playerViewX, 1.0F, 0.0F, 0.0F);
        GlStateManager.scale(-0.02666667F, -0.02666667F, 0.02666667F);
        GlStateManager.disableLighting();
        GlStateManager.depthMask(false);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        mc.getTextureManager().bindTexture(LOGO);

        float left = halfWidth + 2.0F;
        float top = -1.0F;
        float size = 8.0F;
        Tessellator tess = Tessellator.getInstance();
        WorldRenderer wr = tess.getWorldRenderer();
        wr.begin(7, DefaultVertexFormats.POSITION_TEX);
        wr.pos(left, top + size, 0.0D).tex(0.0D, 1.0D).endVertex();
        wr.pos(left + size, top + size, 0.0D).tex(1.0D, 1.0D).endVertex();
        wr.pos(left + size, top, 0.0D).tex(1.0D, 0.0D).endVertex();
        wr.pos(left, top, 0.0D).tex(0.0D, 0.0D).endVertex();
        tess.draw();

        GlStateManager.enableLighting();
        GlStateManager.depthMask(true);
        GlStateManager.disableBlend();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.popMatrix();
    }
}
