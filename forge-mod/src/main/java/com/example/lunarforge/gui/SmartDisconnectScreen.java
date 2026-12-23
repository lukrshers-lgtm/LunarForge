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

    private int left() { return (width - ART_WIDTH) / 2; }
    private int top() { return (height - ART_HEIGHT) / 2; }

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
            texture = mc.getTextureManager().getDynamicTextureLocation("lunarforge_smart_disconnect", new DynamicTexture(image));
        } catch (Exception e) {
            throw new RuntimeException("Unable to load bundled Smart Disconnect artwork", e);
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        mc.getTextureManager().bindTexture(texture);
        GL11.glColor4f(1F, 1F, 1F, 1F);
        drawModalRectWithCustomSizedTexture(left(), top(), 0F, 0F, ART_WIDTH, ART_HEIGHT, ART_WIDTH, ART_HEIGHT);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws java.io.IOException {
        if (mouseButton != 0) return;
        int x = mouseX - left(), y = mouseY - top();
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
