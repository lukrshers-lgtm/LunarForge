package com.example.lunarforge.waypoint;

import com.google.gson.*;
import java.io.*;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

/**
 * Forge 1.8.9 waypoint implementation.
 *
 * The Navigator and editor are a native Forge port of the layout and workflow
 * used by Lunar's /navigator and /configure_waypoint screens. The original
 * screens run inside Lunar's React UI runtime, so their components cannot be
 * instantiated as ordinary Forge GuiScreens.
 */
public final class WaypointManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final List<Waypoint> WAYPOINTS = new ArrayList<Waypoint>();
    private static final int[] COLORS = {
        0x55AFFF, 0x8C72FF, 0x4ED6A0, 0xF2B84B, 0xF07878, 0xFFFFFF
    };
    private static File storage;

    public WaypointManager() {}

    public static void register(File configDirectory) {
        File directory = new File(configDirectory, "lunarforge");
        if (!directory.exists() && !directory.mkdirs()) return;
        storage = new File(directory, "waypoints.json");
        load();
    }

    public static void openCreateScreen() { openCreateScreen(null); }

    public static void openCreateScreen(net.minecraft.client.gui.GuiScreen returnScreen) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null || mc.theWorld == null) return;
        mc.displayGuiScreen(new EditScreen(null, returnScreen));
    }

    public static int currentServerCount() {
        int count = 0;
        String server = serverKey();
        for (Waypoint point : WAYPOINTS) if (point.server.equals(server)) count++;
        return count;
    }

    private static Waypoint currentServerWaypoint(int index) {
        if (index < 0) return null;
        int current = 0;
        String server = serverKey();
        for (Waypoint point : WAYPOINTS) {
            if (!point.server.equals(server)) continue;
            if (current++ == index) return point;
        }
        return null;
    }

    public static String currentServerName(int index) {
        Waypoint point = currentServerWaypoint(index);
        return point == null ? "" : point.name;
    }

    public static String currentServerPosition(int index) {
        Waypoint point = currentServerWaypoint(index);
        return point == null ? "" : "X " + format(point.x) + "   Y " + format(point.y) + "   Z " + format(point.z);
    }

    public static int currentServerColor(int index) {
        Waypoint point = currentServerWaypoint(index);
        return point == null ? 0xFF55AFFF : 0xFF000000 | point.color;
    }

    public static boolean currentServerVisible(int index) {
        Waypoint point = currentServerWaypoint(index);
        return point != null && point.visible;
    }

    public static void openEditScreen(int index, net.minecraft.client.gui.GuiScreen returnScreen) {
        Waypoint point = currentServerWaypoint(index);
        if (point == null) return;
        Minecraft.getMinecraft().displayGuiScreen(new EditScreen(point, returnScreen));
    }

    public static void deleteCurrentServerWaypoint(int index) {
        Waypoint point = currentServerWaypoint(index);
        if (point != null) { WAYPOINTS.remove(point); save(); }
    }

    public static void toggleCurrentServerWaypoint(int index) {
        Waypoint point = currentServerWaypoint(index);
        if (point != null) { point.visible = !point.visible; save(); }
    }

    public static void openNavigatorScreen() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null || mc.theWorld == null) return;
        mc.displayGuiScreen(new NavigatorScreen());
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
                Waypoint point = new Waypoint(
                    o.get("name").getAsString(), o.get("x").getAsDouble(),
                    o.get("y").getAsDouble(), o.get("z").getAsDouble(),
                    o.get("dimension").getAsInt(), o.get("server").getAsString()
                );
                if (o.has("visible")) point.visible = o.get("visible").getAsBoolean();
                if (o.has("showBeam")) point.showBeam = o.get("showBeam").getAsBoolean();
                if (o.has("showText")) point.showText = o.get("showText").getAsBoolean();
                if (o.has("showDistance")) point.showDistance = o.get("showDistance").getAsBoolean();
                if (o.has("color")) point.color = o.get("color").getAsInt();
                WAYPOINTS.add(point);
            }
        } catch (Exception e) {
            System.err.println("[LunarForge] Could not load waypoints: " + e.getMessage());
        }
    }

    private static void save() {
        if (storage == null) return;
        JsonArray array = new JsonArray();
        for (Waypoint point : WAYPOINTS) {
            JsonObject o = new JsonObject();
            o.addProperty("name", point.name);
            o.addProperty("x", point.x);
            o.addProperty("y", point.y);
            o.addProperty("z", point.z);
            o.addProperty("dimension", point.dimension);
            o.addProperty("server", point.server);
            o.addProperty("visible", point.visible);
            o.addProperty("showBeam", point.showBeam);
            o.addProperty("showText", point.showText);
            o.addProperty("showDistance", point.showDistance);
            o.addProperty("color", point.color);
            array.add(o);
        }
        try (Writer writer = new OutputStreamWriter(new FileOutputStream(storage), "UTF-8")) {
            GSON.toJson(array, writer);
        } catch (Exception e) {
            System.err.println("[LunarForge] Could not save waypoints: " + e.getMessage());
        }
    }

    private static void addOrUpdate(Waypoint point, String name, double x, double y, double z,
                                    boolean visible, boolean beam, boolean text, boolean distance, int color) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null || mc.theWorld == null) return;
        String cleanName = name == null ? "" : name.trim();
        if (cleanName.isEmpty()) cleanName = "Waypoint";
        if (point == null) {
            point = new Waypoint(cleanName, x, y, z, mc.thePlayer.dimension, serverKey());
            WAYPOINTS.add(point);
        } else {
            point.name = cleanName;
            point.x = x;
            point.y = y;
            point.z = z;
        }
        point.visible = visible;
        point.showBeam = beam;
        point.showText = text;
        point.showDistance = distance;
        point.color = color;
        save();
    }

    @SubscribeEvent
    public void onRenderWorld(RenderWorldLastEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null || mc.thePlayer == null || WAYPOINTS.isEmpty()) return;
        RenderManager rm = mc.getRenderManager();
        String server = serverKey();
        GlStateManager.pushMatrix();
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);

        Tessellator tess = Tessellator.getInstance();
        WorldRenderer buffer = tess.getWorldRenderer();
        buffer.begin(GL11.GL_LINES, DefaultVertexFormats.POSITION_COLOR);
        for (Waypoint point : WAYPOINTS) {
            if (!matchesWorld(point, mc, server) || !point.visible || !point.showBeam) continue;
            double x = point.x - rm.viewerPosX + 0.5;
            double y = point.y - rm.viewerPosY;
            double z = point.z - rm.viewerPosZ + 0.5;
            float red = ((point.color >> 16) & 255) / 255.0F;
            float green = ((point.color >> 8) & 255) / 255.0F;
            float blue = (point.color & 255) / 255.0F;
            buffer.pos(x, y, z).color(red, green, blue, 0.95F).endVertex();
            buffer.pos(x, y + 32.0, z).color(red, green, blue, 0.12F).endVertex();
        }
        tess.draw();
        GlStateManager.enableTexture2D();
        GlStateManager.disableBlend();

        for (Waypoint point : WAYPOINTS) {
            if (!matchesWorld(point, mc, server) || !point.visible || !point.showText) continue;
            double x = point.x + 0.5 - rm.viewerPosX;
            double y = point.y + 1.2 - rm.viewerPosY;
            double z = point.z + 0.5 - rm.viewerPosZ;
            GlStateManager.pushMatrix();
            GlStateManager.translate(x, y, z);
            GlStateManager.rotate(-rm.playerViewY, 0, 1, 0);
            GlStateManager.rotate(rm.playerViewX, 1, 0, 0);
            float scale = 0.02666667F;
            GlStateManager.scale(-scale, -scale, scale);
            int distance = (int)Math.round(mc.thePlayer.getDistance(point.x, point.y, point.z));
            String label = point.showDistance ? point.name + " [" + distance + "m]" : point.name;
            int width = mc.fontRendererObj.getStringWidth(label);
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
            Gui.drawRect(left, top, left + boxWidth, top + boxHeight, background);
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

    private static boolean matchesWorld(Waypoint point, Minecraft mc, String server) {
        return point.dimension == mc.thePlayer.dimension && point.server.equals(server);
    }

    private static final class Waypoint {
        String name;
        double x, y, z;
        int dimension;
        String server;
        boolean visible = true;
        boolean showBeam = true;
        boolean showText = true;
        boolean showDistance = true;
        int color = 0x55AFFF;

        Waypoint(String name, double x, double y, double z, int dimension, String server) {
            this.name = name;
            this.x = x;
            this.y = y;
            this.z = z;
            this.dimension = dimension;
            this.server = server;
        }
    }

    /** Lunar-style waypoint Navigator: searchable list, details, and actions. */
    private static final class NavigatorScreen extends GuiScreen {
        private GuiTextField search;
        private int scroll;
        private Waypoint selected;
        private List<Waypoint> filtered = new ArrayList<Waypoint>();
        private static final int PANEL_W = 620, PANEL_H = 360;

        @Override public void initGui() {
            Keyboard.enableRepeatEvents(true);
            int left = width / 2 - PANEL_W / 2;
            int top = height / 2 - PANEL_H / 2;
            search = new GuiTextField(0, fontRendererObj, left + 205, top + 47, 397, 22);
            search.setMaxStringLength(64);
            search.setFocused(false);
            buttonList.clear();
            buttonList.add(new NavButton(1, left + 205, top + PANEL_H - 43, 94, 25, "ADD WAYPOINT"));
            buttonList.add(new NavButton(2, left + 307, top + PANEL_H - 43, 76, 25, "EDIT"));
            buttonList.add(new NavButton(3, left + 389, top + PANEL_H - 43, 82, 25, "DELETE"));
            buttonList.add(new NavButton(4, left + PANEL_W - 91, top + PANEL_H - 43, 76, 25, "CLOSE"));
            refreshFiltered();
        }

        private void refreshFiltered() {
            filtered.clear();
            String query = search == null ? "" : search.getText().toLowerCase(Locale.ROOT);
            String server = serverKey();
            for (Waypoint point : WAYPOINTS) {
                if (!point.server.equals(server)) continue;
                if (query.isEmpty() || point.name.toLowerCase(Locale.ROOT).contains(query)) filtered.add(point);
            }
            if (selected != null && !filtered.contains(selected)) selected = null;
            if (selected == null && !filtered.isEmpty()) selected = filtered.get(0);
            int max = Math.max(0, filtered.size() - 7);
            scroll = Math.max(0, Math.min(scroll, max));
            for (GuiButton button : buttonList) {
                if (button.id == 2 || button.id == 3) button.enabled = selected != null;
            }
        }

        @Override public void drawScreen(int mouseX, int mouseY, float partialTicks) {
            drawDefaultBackground();
            int left = width / 2 - PANEL_W / 2;
            int top = height / 2 - PANEL_H / 2;
            drawRect(left, top, left + PANEL_W, top + PANEL_H, 0xF214151C);
            drawRect(left, top, left + PANEL_W, top + 36, 0xFF1C1F29);
            drawRect(left + 184, top + 36, left + 185, top + PANEL_H - 1, 0xFF30333D);
            drawString(fontRendererObj, "NAVIGATOR", left + 18, top + 14, 0xFFFFFFFF);
            drawString(fontRendererObj, "WAYPOINTS", left + 18, top + 49, 0xFFB7BBC7);
            drawString(fontRendererObj, "Search and manage your saved locations", left + 205, top + 29, 0xFF858B99);
            search.drawTextBox();

            int listTop = top + 80;
            drawString(fontRendererObj, "SAVED WAYPOINTS", left + 18, top + 72, 0xFF858B99);
            for (int i = scroll; i < filtered.size() && i < scroll + 7; i++) {
                Waypoint point = filtered.get(i);
                int rowY = listTop + (i - scroll) * 34;
                boolean active = point == selected;
                int rowColor = active ? 0xFF283443 : 0xFF1A1D25;
                drawRect(left + 12, rowY, left + 172, rowY + 29, rowColor);
                drawRect(left + 12, rowY, left + 15, rowY + 29, active ? 0xFF55AFFF : 0xFF30343E);
                drawRect(left + 23, rowY + 9, left + 31, rowY + 17, 0xFF000000 | point.color);
                String name = point.name.length() > 19 ? point.name.substring(0, 18) + "…" : point.name;
                drawString(fontRendererObj, name, left + 38, rowY + 6, active ? 0xFFFFFFFF : 0xFFD5D8E0);
                String state = point.visible ? "Visible" : "Hidden";
                drawString(fontRendererObj, state, left + 38, rowY + 18, 0xFF858B99);
            }

            drawString(fontRendererObj, "WAYPOINT DETAILS", left + 205, top + 83, 0xFF858B99);
            if (selected == null) {
                drawCenteredString(fontRendererObj, "No waypoints saved for this server", left + 402, top + 170, 0xFF858B99);
            } else {
                drawRect(left + 205, top + 101, left + 602, top + 205, 0xFF1B1E27);
                drawRect(left + 205, top + 101, left + 209, top + 205, 0xFF000000 | selected.color);
                drawString(fontRendererObj, selected.name, left + 222, top + 116, 0xFFFFFFFF);
                drawString(fontRendererObj, "X  " + format(selected.x) + "     Y  " + format(selected.y) + "     Z  " + format(selected.z),
                    left + 222, top + 139, 0xFFB7BBC7);
                drawString(fontRendererObj, "Dimension: " + dimensionName(selected.dimension), left + 222, top + 158, 0xFF858B99);
                drawString(fontRendererObj, "Server: " + selected.server, left + 222, top + 177, 0xFF858B99);
                drawString(fontRendererObj, "Beam " + onOff(selected.showBeam) + "   Text " + onOff(selected.showText)
                    + "   Distance " + onOff(selected.showDistance), left + 222, top + 193, 0xFF858B99);
            }
            drawString(fontRendererObj, filtered.size() + " waypoint(s)", left + 205, top + PANEL_H - 61, 0xFF858B99);
            super.drawScreen(mouseX, mouseY, partialTicks);
        }

        @Override protected void actionPerformed(GuiButton button) {
            if (button.id == 1) mc.displayGuiScreen(new EditScreen(null));
            if (button.id == 2 && selected != null) mc.displayGuiScreen(new EditScreen(selected));
            if (button.id == 3 && selected != null) {
                WAYPOINTS.remove(selected);
                selected = null;
                save();
                refreshFiltered();
            }
            if (button.id == 4) mc.displayGuiScreen(null);
        }

        @Override protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
            super.mouseClicked(mouseX, mouseY, mouseButton);
            search.mouseClicked(mouseX, mouseY, mouseButton);
            int left = width / 2 - PANEL_W / 2;
            int top = height / 2 - PANEL_H / 2;
            int listTop = top + 80;
            if (mouseX >= left + 12 && mouseX <= left + 172 && mouseY >= listTop && mouseY < listTop + 7 * 34) {
                int index = scroll + (mouseY - listTop) / 34;
                if (index >= 0 && index < filtered.size()) {
                    selected = filtered.get(index);
                    refreshFiltered();
                }
            }
        }

        @Override protected void keyTyped(char typedChar, int keyCode) throws IOException {
            if (keyCode == Keyboard.KEY_ESCAPE) { mc.displayGuiScreen(null); return; }
            if (search.isFocused()) {
                search.textboxKeyTyped(typedChar, keyCode);
                scroll = 0;
                refreshFiltered();
            } else {
                super.keyTyped(typedChar, keyCode);
            }
        }

        @Override public void handleMouseInput() throws IOException {
            super.handleMouseInput();
            int wheel = Mouse.getEventDWheel();
            if (wheel != 0) {
                scroll += wheel > 0 ? -1 : 1;
                refreshFiltered();
            }
        }

        @Override public void onGuiClosed() { Keyboard.enableRepeatEvents(false); }
        @Override public boolean doesGuiPauseGame() { return false; }
    }

    /** Lunar-style create/edit form with per-waypoint render options. */
    private static final class EditScreen extends GuiScreen {
        private final Waypoint editing;
        private GuiTextField name, xField, yField, zField;
        private boolean visible, beam, text, distance;
        private int color;
        private static final int PANEL_W = 520, PANEL_H = 300;

        private final GuiScreen returnScreen;

        EditScreen(Waypoint editing) { this(editing, null); }

        EditScreen(Waypoint editing, GuiScreen returnScreen) {
            this.editing = editing;
            this.returnScreen = returnScreen;
            this.visible = editing == null || editing.visible;
            this.beam = editing == null || editing.showBeam;
            this.text = editing == null || editing.showText;
            this.distance = editing == null || editing.showDistance;
            this.color = editing == null ? COLORS[0] : editing.color;
        }

        @Override public void initGui() {
            Keyboard.enableRepeatEvents(true);
            int left = width / 2 - PANEL_W / 2;
            int top = height / 2 - PANEL_H / 2;
            name = new GuiTextField(0, fontRendererObj, left + 22, top + 72, PANEL_W - 44, 22);
            xField = new GuiTextField(1, fontRendererObj, left + 22, top + 132, 140, 20);
            yField = new GuiTextField(2, fontRendererObj, left + 190, top + 132, 140, 20);
            zField = new GuiTextField(3, fontRendererObj, left + 358, top + 132, 140, 20);
            name.setMaxStringLength(48);
            xField.setMaxStringLength(16); yField.setMaxStringLength(16); zField.setMaxStringLength(16);
            if (editing == null) {
                name.setText("Waypoint");
                xField.setText(format(mc.thePlayer.posX));
                yField.setText(format(mc.thePlayer.getEntityBoundingBox().minY));
                zField.setText(format(mc.thePlayer.posZ));
            } else {
                name.setText(editing.name);
                xField.setText(format(editing.x));
                yField.setText(format(editing.y));
                zField.setText(format(editing.z));
            }
            name.setFocused(true);
            buttonList.clear();
            buttonList.add(new NavButton(10, left + 22, top + 183, 112, 23, "VISIBLE: " + onOff(visible)));
            buttonList.add(new NavButton(11, left + 142, top + 183, 112, 23, "BEAM: " + onOff(beam)));
            buttonList.add(new NavButton(12, left + 262, top + 183, 112, 23, "TEXT: " + onOff(text)));
            buttonList.add(new NavButton(13, left + 382, top + 183, 116, 23, "DISTANCE: " + onOff(distance)));
            buttonList.add(new NavButton(14, left + 22, top + 218, 145, 23, "COLOR: " + colorName(color)));
            buttonList.add(new NavButton(15, left + PANEL_W - 246, top + PANEL_H - 42, 108, 24, "CANCEL"));
            buttonList.add(new NavButton(16, left + PANEL_W - 128, top + PANEL_H - 42, 106, 24, "SAVE"));
            buttonList.add(new NavButton(17, left + 22, top + PANEL_H - 42, 112, 24, "NAVIGATOR"));
        }

        @Override public void drawScreen(int mouseX, int mouseY, float partialTicks) {
            drawDefaultBackground();
            int left = width / 2 - PANEL_W / 2;
            int top = height / 2 - PANEL_H / 2;
            drawRect(left, top, left + PANEL_W, top + PANEL_H, 0xF214151C);
            drawRect(left, top, left + PANEL_W, top + 36, 0xFF1C1F29);
            drawString(fontRendererObj, editing == null ? "CREATE WAYPOINT" : "EDIT WAYPOINT", left + 18, top + 14, 0xFFFFFFFF);
            drawString(fontRendererObj, "Waypoint Name", left + 22, top + 57, 0xFFB7BBC7);
            name.drawTextBox();
            drawString(fontRendererObj, "X", left + 22, top + 119, 0xFF858B99);
            drawString(fontRendererObj, "Y", left + 190, top + 119, 0xFF858B99);
            drawString(fontRendererObj, "Z", left + 358, top + 119, 0xFF858B99);
            xField.drawTextBox(); yField.drawTextBox(); zField.drawTextBox();
            drawString(fontRendererObj, "DISPLAY OPTIONS", left + 22, top + 166, 0xFF858B99);
            drawRect(left + 22, top + 255, left + 498, top + 256, 0xFF30333D);
            drawString(fontRendererObj, "Color: " + colorName(color), left + 185, top + 225, 0xFFB7BBC7);
            super.drawScreen(mouseX, mouseY, partialTicks);
        }

        @Override protected void actionPerformed(GuiButton button) {
            if (button.id == 10) visible = !visible;
            if (button.id == 11) beam = !beam;
            if (button.id == 12) text = !text;
            if (button.id == 13) distance = !distance;
            if (button.id == 14) {
                int index = 0;
                for (int i = 0; i < COLORS.length; i++) if (COLORS[i] == color) index = i;
                color = COLORS[(index + 1) % COLORS.length];
            }
            if (button.id >= 10 && button.id <= 14) {
                for (GuiButton item : buttonList) {
                    if (item.id == 10) item.displayString = "VISIBLE: " + onOff(visible);
                    if (item.id == 11) item.displayString = "BEAM: " + onOff(beam);
                    if (item.id == 12) item.displayString = "TEXT: " + onOff(text);
                    if (item.id == 13) item.displayString = "DISTANCE: " + onOff(distance);
                    if (item.id == 14) item.displayString = "COLOR: " + colorName(color);
                }
                return;
            }
            if (button.id == 15) returnFromEditor();
            if (button.id == 16) {
                try {
                    addOrUpdate(editing, name.getText(), Double.parseDouble(xField.getText()),
                        Double.parseDouble(yField.getText()), Double.parseDouble(zField.getText()),
                        visible, beam, text, distance, color);
                    returnFromEditor();
                } catch (NumberFormatException ignored) {
                    // Keep the editor open so the invalid coordinate can be corrected.
                }
            }
            if (button.id == 17) mc.displayGuiScreen(new NavigatorScreen());
        }

        @Override protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
            super.mouseClicked(mouseX, mouseY, mouseButton);
            name.mouseClicked(mouseX, mouseY, mouseButton);
            xField.mouseClicked(mouseX, mouseY, mouseButton);
            yField.mouseClicked(mouseX, mouseY, mouseButton);
            zField.mouseClicked(mouseX, mouseY, mouseButton);
        }

        @Override protected void keyTyped(char typedChar, int keyCode) throws IOException {
            if (keyCode == Keyboard.KEY_ESCAPE) { returnFromEditor(); return; }
            name.textboxKeyTyped(typedChar, keyCode);
            xField.textboxKeyTyped(typedChar, keyCode);
            yField.textboxKeyTyped(typedChar, keyCode);
            zField.textboxKeyTyped(typedChar, keyCode);
            if (keyCode == Keyboard.KEY_RETURN || keyCode == Keyboard.KEY_NUMPADENTER) {
                for (GuiButton button : buttonList) if (button.id == 16) actionPerformed(button);
            }
        }

        private void returnFromEditor() {
            if (returnScreen != null) mc.displayGuiScreen(returnScreen);
            else mc.displayGuiScreen(new NavigatorScreen());
        }

        @Override public void onGuiClosed() { Keyboard.enableRepeatEvents(false); }
        @Override public boolean doesGuiPauseGame() { return false; }
    }

    private static final class NavButton extends GuiButton {
        NavButton(int id, int x, int y, int width, int height, String text) {
            super(id, x, y, width, height, text);
        }
        @Override public void drawButton(Minecraft mc, int mouseX, int mouseY) {
            if (!visible) return;
            hovered = mouseX >= xPosition && mouseY >= yPosition && mouseX < xPosition + width && mouseY < yPosition + height;
            int border = hovered ? 0xFF75BFFF : 0xFF39424F;
            int fill = hovered ? 0xFF29445E : 0xFF202630;
            drawRect(xPosition, yPosition, xPosition + width, yPosition + height, border);
            drawRect(xPosition + 1, yPosition + 1, xPosition + width - 1, yPosition + height - 1, fill);
            drawCenteredString(mc.fontRendererObj, displayString, xPosition + width / 2,
                yPosition + (height - 8) / 2, enabled ? 0xFFEAF4FF : 0xFF686E79);
        }
    }

    private static String format(double value) {
        if (value == Math.floor(value)) return String.valueOf((long)value);
        return String.format(Locale.US, "%.2f", value);
    }
    private static String onOff(boolean value) { return value ? "ON" : "OFF"; }
    private static String dimensionName(int dimension) {
        return dimension == -1 ? "Nether" : dimension == 1 ? "The End" : dimension == 0 ? "Overworld" : "Dimension " + dimension;
    }
    private static String colorName(int color) {
        for (int i = 0; i < COLORS.length; i++) if (COLORS[i] == color) {
            return new String[]{"Blue", "Purple", "Green", "Gold", "Red", "White"}[i];
        }
        return "Custom";
    }
}
