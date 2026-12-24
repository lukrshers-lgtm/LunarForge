package com.example.lunarforge.waypoint;

import com.google.gson.*;
import java.io.*;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.util.EnumChatFormatting;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;

/**
 * Forge 1.8.9 port of Lunar's waypoint creation flow.
 * Creation is opened with the addWaypoint key (N by default); entries persist
 * in the LunarForge config directory and render in the matching dimension.
 */
public final class WaypointManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final List<Waypoint> WAYPOINTS = new ArrayList<Waypoint>();
    private static File storage;

    public WaypointManager() {}

    public static void register(File configDirectory) {
        File directory = new File(configDirectory, "lunarforge");
        if (!directory.exists() && !directory.mkdirs()) return;
        storage = new File(directory, "waypoints.json");
        load();
    }

    public static void openCreateScreen() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null || mc.theWorld == null) return;
        mc.displayGuiScreen(new CreateScreen());
    }

    private static String serverKey() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.getCurrentServerData() == null) return "singleplayer";
        String ip = mc.getCurrentServerData().serverIP;
        return ip == null ? "multiplayer" : ip.toLowerCase(Locale.ROOT);
    }

    private static void load() {
        WAYPOINTS.clear();
        if (storage == null || !storage.isFile()) return;
        try (Reader reader = new InputStreamReader(new FileInputStream(storage), "UTF-8")) {
            JsonElement root = new JsonParser().parse(reader);
            if (!root.isJsonArray()) return;
            for (JsonElement element : root.getAsJsonArray()) {
                if (!element.isJsonObject()) continue;
                JsonObject o = element.getAsJsonObject();
                WAYPOINTS.add(new Waypoint(
                    o.get("name").getAsString(), o.get("x").getAsDouble(),
                    o.get("y").getAsDouble(), o.get("z").getAsDouble(),
                    o.get("dimension").getAsInt(), o.get("server").getAsString()
                ));
            }
        } catch (Exception e) {
            System.err.println("[LunarForge] Could not load waypoints: " + e.getMessage());
        }
    }

    private static void save() {
        if (storage == null) return;
        JsonArray array = new JsonArray();
        for (Waypoint waypoint : WAYPOINTS) {
            JsonObject o = new JsonObject();
            o.addProperty("name", waypoint.name);
            o.addProperty("x", waypoint.x);
            o.addProperty("y", waypoint.y);
            o.addProperty("z", waypoint.z);
            o.addProperty("dimension", waypoint.dimension);
            o.addProperty("server", waypoint.server);
            array.add(o);
        }
        try (Writer writer = new OutputStreamWriter(new FileOutputStream(storage), "UTF-8")) {
            GSON.toJson(array, writer);
        } catch (Exception e) {
            System.err.println("[LunarForge] Could not save waypoints: " + e.getMessage());
        }
    }

    private static void add(String name) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null || mc.theWorld == null) return;
        String cleanName = name == null ? "" : name.trim();
        if (cleanName.isEmpty()) cleanName = "Waypoint";
        WAYPOINTS.add(new Waypoint(cleanName,
            mc.thePlayer.posX, mc.thePlayer.getEntityBoundingBox().minY, mc.thePlayer.posZ,
            mc.thePlayer.dimension, serverKey()));
        save();
    }

    @SubscribeEvent
    public void onRenderWorld(RenderWorldLastEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null || mc.thePlayer == null || WAYPOINTS.isEmpty()) return;
        RenderManager renderManager = mc.getRenderManager();
        GlStateManager.pushMatrix();
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GL11.glLineWidth(2.0F);
        Tessellator tessellator = Tessellator.getInstance();
        WorldRenderer buffer = tessellator.getWorldRenderer();
        buffer.begin(GL11.GL_LINES, DefaultVertexFormats.POSITION_COLOR);
        String server = serverKey();
        for (Waypoint point : WAYPOINTS) {
            if (point.dimension != mc.thePlayer.dimension || !point.server.equals(server)) continue;
            double x = point.x - renderManager.viewerPosX + 0.5;
            double y = point.y - renderManager.viewerPosY;
            double z = point.z - renderManager.viewerPosZ + 0.5;
            buffer.pos(x, y, z).color(0.35F, 0.75F, 1.0F, 0.95F).endVertex();
            buffer.pos(x, y + 32.0, z).color(0.35F, 0.75F, 1.0F, 0.12F).endVertex();
        }
        tessellator.draw();
        GlStateManager.enableTexture2D();
        GlStateManager.disableBlend();
        for (Waypoint point : WAYPOINTS) {
            if (point.dimension != mc.thePlayer.dimension || !point.server.equals(server)) continue;
            double x = point.x + 0.5 - renderManager.viewerPosX;
            double y = point.y + 1.2 - renderManager.viewerPosY;
            double z = point.z + 0.5 - renderManager.viewerPosZ;
            GlStateManager.pushMatrix();
            GlStateManager.translate(x, y, z);
            GlStateManager.rotate(-renderManager.playerViewY, 0, 1, 0);
            GlStateManager.rotate(renderManager.playerViewX, 1, 0, 0);
            float scale = 0.02666667F;
            GlStateManager.scale(-scale, -scale, scale);
            int distance = (int)Math.round(mc.thePlayer.getDistance(point.x, point.y, point.z));
            String label = point.name + " [" + distance + "m]";
            int width = mc.fontRendererObj.getStringWidth(label);
            GlStateManager.disableLighting();
            GlStateManager.depthMask(false);
            GlStateManager.disableDepth();
            // Port of Lunar's waypoint HUD label: a soft, distance-faded
            // translucent box with optional half-pixel outline, not a custom blue panel.
            float fade = Math.max(0.0F, Math.min(1.0F, distance / 10.0F - 0.4F));
            int backgroundAlpha = (int)(0.4F * fade * 255.0F);
            int textAlpha = (int)Math.max(4.0F, fade * 255.0F);
            int background = (backgroundAlpha << 24);
            int textColor = (textAlpha << 24) | 0x00FFFFFF;
            int padding = 4;
            int left = -width / 2 - padding;
            int top = -padding;
            int boxWidth = width + padding * 2;
            int boxHeight = 8 + padding * 2;
            net.minecraft.client.gui.Gui.drawRect(left, top, left + boxWidth, top + boxHeight, background);
            mc.fontRendererObj.drawString(label, -width / 2, 0, textColor, false);
            GlStateManager.enableDepth();
            GlStateManager.depthMask(true);
            GlStateManager.enableLighting();
            GlStateManager.popMatrix();
        }
        GlStateManager.enableLighting();
        GlStateManager.color(1, 1, 1, 1);
        GlStateManager.popMatrix();
    }

    private static final class Waypoint {
        final String name, server;
        final double x, y, z;
        final int dimension;
        Waypoint(String name, double x, double y, double z, int dimension, String server) {
            this.name = name; this.x = x; this.y = y; this.z = z;
            this.dimension = dimension; this.server = server;
        }
    }

    private static final class CreateScreen extends GuiScreen {
        private GuiTextField nameField;
        private static final int PANEL_WIDTH = 310;
        private static final int PANEL_HEIGHT = 154;

        @Override public void initGui() {
            Keyboard.enableRepeatEvents(true);
            int top = height / 2 - PANEL_HEIGHT / 2;
            nameField = new GuiTextField(0, fontRendererObj, width / 2 - 124, top + 68, 248, 22);
            nameField.setMaxStringLength(48);
            nameField.setFocused(true);
            nameField.setText("Waypoint");
            buttonList.clear();
            buttonList.add(new StyledButton(1, width / 2 - 124, top + 103, 120, 22, "CREATE"));
            buttonList.add(new StyledButton(2, width / 2 + 4, top + 103, 120, 22, "CANCEL"));
        }

        @Override public void drawScreen(int mouseX, int mouseY, float partialTicks) {
            drawGradientRect(0, 0, width, height, 0x99050810, 0xCC050810);
            int left = width / 2 - PANEL_WIDTH / 2;
            int top = height / 2 - PANEL_HEIGHT / 2;
            int right = left + PANEL_WIDTH;
            int bottom = top + PANEL_HEIGHT;
            drawRect(left - 1, top - 1, right + 1, bottom + 1, 0xFF55AFFF);
            drawRect(left, top, right, bottom, 0xF20D111A);
            drawRect(left, top, right, top + 2, 0xFF55AFFF);
            drawRect(left + 1, top + 3, right - 1, top + 34, 0xFF121A27);
            drawString(fontRendererObj, "WAYPOINTS", left + 16, top + 13, 0xFF65B9FF);
            drawString(fontRendererObj, "Create a waypoint", left + 16, top + 43, 0xFFFFFFFF);
            drawString(fontRendererObj, "NAME", left + 19, top + 57, 0xFF9AA9BC);
            drawRect(nameField.xPosition - 2, nameField.yPosition - 2, nameField.xPosition + nameField.width + 2, nameField.yPosition + nameField.height + 2, 0xFF26384D);
            nameField.drawTextBox();
            super.drawScreen(mouseX, mouseY, partialTicks);
            drawCenteredString(fontRendererObj, "Saved to this server and dimension", width / 2, bottom - 15, 0xFF7E8B9D);
        }

        @Override protected void actionPerformed(GuiButton button) {
            if (button.id == 1) { add(nameField.getText()); mc.displayGuiScreen(null); }
            else if (button.id == 2) mc.displayGuiScreen(null);
        }

        @Override protected void keyTyped(char typedChar, int keyCode) throws IOException {
            if (keyCode == Keyboard.KEY_ESCAPE) { mc.displayGuiScreen(null); return; }
            if (keyCode == Keyboard.KEY_RETURN || keyCode == Keyboard.KEY_NUMPADENTER) { add(nameField.getText()); mc.displayGuiScreen(null); return; }
            nameField.textboxKeyTyped(typedChar, keyCode);
            super.keyTyped(typedChar, keyCode);
        }

        @Override protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
            super.mouseClicked(mouseX, mouseY, mouseButton);
            nameField.mouseClicked(mouseX, mouseY, mouseButton);
        }

        @Override public void onGuiClosed() { Keyboard.enableRepeatEvents(false); }
        @Override public boolean doesGuiPauseGame() { return false; }

        private static final class StyledButton extends GuiButton {
            StyledButton(int id, int x, int y, int width, int height, String text) { super(id, x, y, width, height, text); }
            @Override public void drawButton(Minecraft mc, int mouseX, int mouseY) {
                if (!visible) return;
                hovered = mouseX >= xPosition && mouseY >= yPosition && mouseX < xPosition + width && mouseY < yPosition + height;
                int fill = hovered ? 0xFF254B70 : 0xFF172536;
                int border = hovered ? 0xFF8BCBFF : 0xFF426486;
                drawRect(xPosition, yPosition, xPosition + width, yPosition + height, border);
                drawRect(xPosition + 1, yPosition + 1, xPosition + width - 1, yPosition + height - 1, fill);
                drawCenteredString(mc.fontRendererObj, displayString, xPosition + width / 2, yPosition + (height - 8) / 2, hovered ? 0xFFFFFFFF : 0xFFDCEBFA);
            }
        }
    }
}
