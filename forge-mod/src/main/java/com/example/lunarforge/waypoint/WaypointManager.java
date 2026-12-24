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

    private WaypointManager() {}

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
            String label = point.name + " " + EnumChatFormatting.GRAY
                + (int)Math.round(mc.thePlayer.getDistance(point.x, point.y, point.z)) + "m";
            int width = mc.fontRendererObj.getStringWidth(label);
            GlStateManager.disableLighting();
            GlStateManager.depthMask(false);
            GlStateManager.disableDepth();
            mc.fontRendererObj.drawString(label, -width / 2, 0, 0xFFFFFFFF, true);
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

        @Override public void initGui() {
            Keyboard.enableRepeatEvents(true);
            nameField = new GuiTextField(0, fontRendererObj, width / 2 - 100, height / 2 - 12, 200, 20);
            nameField.setMaxStringLength(48);
            nameField.setFocused(true);
            nameField.setText("Waypoint");
            buttonList.clear();
            buttonList.add(new GuiButton(1, width / 2 - 100, height / 2 + 18, 98, 20, "Create"));
            buttonList.add(new GuiButton(2, width / 2 + 2, height / 2 + 18, 98, 20, "Cancel"));
        }

        @Override public void drawScreen(int mouseX, int mouseY, float partialTicks) {
            drawDefaultBackground();
            drawCenteredString(fontRendererObj, "Create Waypoint", width / 2, height / 2 - 48, 0xFFFFFFFF);
            drawCenteredString(fontRendererObj, "Name", width / 2, height / 2 - 27, 0xFFBBBBBB);
            nameField.drawTextBox();
            drawCenteredString(fontRendererObj, "Saved for this server and dimension", width / 2, height / 2 + 48, 0xFF999999);
            super.drawScreen(mouseX, mouseY, partialTicks);
        }

        @Override protected void actionPerformed(GuiButton button) {
            if (button.id == 1) {
                add(nameField.getText());
                mc.displayGuiScreen(null);
            } else if (button.id == 2) mc.displayGuiScreen(null);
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
    }
}
