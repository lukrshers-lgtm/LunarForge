package com.example.lunarforge.gui;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.util.Base64;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

public final class SmartDisconnectScreen extends GuiScreen {
    private static final ResourceLocation ART_DATA = new ResourceLocation("lunarforge", "ui/smart_disconnect.png.b64");
    private static final int ART_WIDTH = 726, ART_HEIGHT = 326;
    private final GuiScreen pauseScreen;
    private ResourceLocation texture;

    public SmartDisconnectScreen(GuiScreen pauseScreen) {
        this.pauseScreen = pauseScreen;
    }

    // The supplied PNG is 726x333. Scale it proportionally to fit smaller
    // GUI resolutions without stretching or cropping the artwork.
    private float scale() {
        return Math.min(1.0F, Math.min((width * 0.86F) / ART_WIDTH, (height * 0.82F) / ART_HEIGHT));
    }
    private int drawWidth() { return Math.round(ART_WIDTH * scale()); }
    private int drawHeight() { return Math.round(ART_HEIGHT * scale()); }
    private int left() { return (width - drawWidth()) / 2; }
    private int top() { return (height - drawHeight()) / 2; }

    @Override
    public void initGui() {
        if (texture != null) return;
        try {
            InputStream in = mc.getResourceManager().getResource(ART_DATA).getInputStream();
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) != -1) bytes.write(buffer, 0, read);
            in.close();
            byte[] png = Base64.getMimeDecoder().decode(new String(bytes.toByteArray(), "UTF-8").trim());
            BufferedImage image = ImageIO.read(new java.io.ByteArrayInputStream(png));
            if (image == null) throw new IllegalStateException("Smart Disconnect artwork is not a valid PNG");
            if (image.getWidth() != ART_WIDTH || image.getHeight() != ART_HEIGHT)
                throw new IllegalStateException("Unexpected Smart Disconnect artwork size: " + image.getWidth() + "x" + image.getHeight());
            texture = mc.getTextureManager().getDynamicTextureLocation("lunarforge_smart_disconnect", new DynamicTexture(image));
        } catch (Exception e) {
            throw new RuntimeException("Unable to load bundled Smart Disconnect artwork", e);
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        // Do not draw the vanilla dimmed full-screen backdrop. The user's
        // artwork is the only visual layer added by this screen.
        mc.getTextureManager().bindTexture(texture);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GL11.glColor4f(1F, 1F, 1F, 1F);
        drawModalRectWithCustomSizedTexture(left(), top(), 0F, 0F, drawWidth(), drawHeight(), ART_WIDTH, ART_HEIGHT);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws java.io.IOException {
        if (mouseButton != 0) return;
        float s = scale();
        int x = Math.round((mouseX - left()) / s), y = Math.round((mouseY - top()) / s);
        if (x >= 65 && x <= 655 && y >= 184 && y <= 237) {
            continueDisconnect();
        } else if (x >= 65 && x <= 655 && y >= 248 && y <= 305) {
            mc.displayGuiScreen(pauseScreen);
        }
    }

    private void continueDisconnect() {
        try {
            Method action = pauseScreen.getClass().getDeclaredMethod("actionPerformed", GuiButton.class);
            action.setAccessible(true);
            action.invoke(pauseScreen, new GuiButton(1, 0, 0, 0, 0, ""));
        } catch (Exception e) {
            mc.displayGuiScreen(pauseScreen);
            throw new RuntimeException("Could not continue the vanilla disconnect action", e);
        }
    }

    @Override
    public boolean doesGuiPauseGame() { return true; }
}
