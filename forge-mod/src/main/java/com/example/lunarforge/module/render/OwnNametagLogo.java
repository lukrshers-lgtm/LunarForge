package com.example.lunarforge.module.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.client.renderer.texture.DynamicTexture;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import javax.imageio.ImageIO;
import com.example.lunarforge.module.modules.visual.ModuleNameTags;
import com.example.lunarforge.cosmetics.LunarPlusSettings;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.opengl.GL11;

/** Draws the local player's name and Lunar mark together beside the rendered nametag. */
public final class OwnNametagLogo {
    private static final ResourceLocation LOGO =
        new ResourceLocation("lunarforge", "textures/logo/logo-100x100.png");
    private static final java.util.Map<Integer, ResourceLocation> COLORED_LOGOS =
        new java.util.HashMap<Integer, ResourceLocation>();

    /**
     * Bake the selected colour into a dynamic texture. This avoids relying on
     * inherited OpenGL colour state, which could otherwise make the picker
     * appear to have no effect on the in-world nametag.
     */
    private static ResourceLocation coloredLogo(Minecraft mc, int argb) {
        ResourceLocation cached = COLORED_LOGOS.get(argb);
        if (cached != null) return cached;
        try (InputStream in = mc.getResourceManager().getResource(LOGO).getInputStream()) {
            BufferedImage source = ImageIO.read(in);
            BufferedImage tinted = new BufferedImage(source.getWidth(), source.getHeight(), BufferedImage.TYPE_INT_ARGB);
            int rgb = argb & 0x00FFFFFF;
            int tintAlpha = (argb >>> 24) & 255;
            for (int x = 0; x < source.getWidth(); x++) {
                for (int y = 0; y < source.getHeight(); y++) {
                    int alpha = ((source.getRGB(x, y) >>> 24) * tintAlpha) / 255;
                    tinted.setRGB(x, y, (alpha << 24) | rgb);
                }
            }
            ResourceLocation location = new ResourceLocation("lunarforge", "dynamic/nametag_logo_" + Integer.toHexString(argb));
            mc.getTextureManager().loadTexture(location, new DynamicTexture(tinted));
            COLORED_LOGOS.put(argb, location);
            return location;
        } catch (Exception ignored) {
            return LOGO;
        }
    }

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

        // The current screenshot shows the logo after the name. Move the
        // logo to the opposite side so the visible order is logo, then name.
        float size = 10.0F;
        float top = -1.0F;
        // Keep the icon virtually touching the nameplate text.
        float left = -halfWidth - size - 0.5F;
        // Place the green plus over the logo's upper-right corner.
        float plusX = left + size - mc.fontRendererObj.getStringWidth("+") + 1.0F;

        // One compact translucent plate covers the logo, name, and optional plus.
        float plateLeft = left - 2.0F;
        float plateRight = halfWidth + 2.0F;
        // Keep the plate close to the glyph bounds with minimal vertical padding.
        drawBackground(plateLeft, -1.0F, plateRight,
                mc.fontRendererObj.FONT_HEIGHT);

        // Draw the name explicitly because the vanilla local nameplate may be suppressed.
        mc.fontRendererObj.drawStringWithShadow(label, -halfWidth, 0.0F, LunarPlusSettings.textColor());

        int logoTint = LunarPlusSettings.logoColor();
        mc.getTextureManager().bindTexture(coloredLogo(mc, logoTint));
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        Tessellator tess = Tessellator.getInstance();
        WorldRenderer wr = tess.getWorldRenderer();
        wr.begin(7, DefaultVertexFormats.POSITION_TEX);
        wr.pos(left, top + size, 0.0D).tex(0.0D, 1.0D).endVertex();
        wr.pos(left + size, top + size, 0.0D).tex(1.0D, 1.0D).endVertex();
        wr.pos(left + size, top, 0.0D).tex(1.0D, 0.0D).endVertex();
        wr.pos(left, top, 0.0D).tex(0.0D, 0.0D).endVertex();
        tess.draw();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);

        if (LunarPlusSettings.showNametagIcon()) {
            // Lunar+ uses the recognizable green plus beside the Lunar mark.
            mc.fontRendererObj.drawStringWithShadow("+", plusX, -3.0F, 0xFF48D17A);
        }

        GlStateManager.enableLighting();
        GlStateManager.depthMask(true);
        GlStateManager.disableBlend();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.popMatrix();
    }

    /** Draws a translucent black rectangle in the current nametag coordinate space. */
    private static void drawBackground(float left, float top, float right, float bottom) {
        GlStateManager.disableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.color(0.0F, 0.0F, 0.0F, 0.38F);
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glVertex3f(left, bottom, 0.0F);
        GL11.glVertex3f(right, bottom, 0.0F);
        GL11.glVertex3f(right, top, 0.0F);
        GL11.glVertex3f(left, top, 0.0F);
        GL11.glEnd();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.enableTexture2D();
    }
}
