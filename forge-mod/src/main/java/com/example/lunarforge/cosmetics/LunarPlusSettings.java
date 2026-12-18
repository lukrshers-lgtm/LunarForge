package com.example.lunarforge.cosmetics;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.Properties;
import net.minecraft.client.Minecraft;

/** Local presentation settings for the Lunar+ nametag preview. */
public final class LunarPlusSettings {
    private static final int[] COLORS = {
        0xFF48D17A, 0xFF36C5E8, 0xFF5578F5, 0xFFB16BEB,
        0xFFFF79B7, 0xFFFFA34D, 0xFFFFD34D, 0xFFE9EDF5
    };
    private static int colorIndex;
    private static int logoColorIndex = 4;
    private static int textColorIndex = 7;
    private static boolean showNametagIcon;
    private static boolean loaded;

    private LunarPlusSettings() {}

    private static File file() {
        return new File(Minecraft.getMinecraft().mcDataDir, "config/lunarforge/lunarplus.properties");
    }

    private static synchronized void load() {
        if (loaded) return;
        loaded = true;
        File f = file();
        if (!f.isFile()) return;
        Properties p = new Properties();
        try (FileInputStream in = new FileInputStream(f)) {
            p.load(in);
            colorIndex = Math.max(0, Math.min(COLORS.length - 1, Integer.parseInt(p.getProperty("nametagColor", "0"))));
            showNametagIcon = Boolean.parseBoolean(p.getProperty("showNametagIcon", "false"));
            logoColorIndex = Math.max(0, Math.min(COLORS.length - 1, Integer.parseInt(p.getProperty("logoColor", "4"))));
            textColorIndex = Math.max(0, Math.min(COLORS.length - 1, Integer.parseInt(p.getProperty("textColor", "7"))));
        } catch (Exception ignored) { colorIndex = 0; }
    }

    public static synchronized int colorIndex() { load(); return colorIndex; }
    public static synchronized int color() { load(); return COLORS[colorIndex]; }
    public static synchronized int logoColorIndex() { load(); return logoColorIndex; }
    public static synchronized int logoColor() { load(); return COLORS[logoColorIndex]; }
    public static synchronized int textColorIndex() { load(); return textColorIndex; }
    public static synchronized int textColor() { load(); return COLORS[textColorIndex]; }
    public static synchronized boolean showNametagIcon() { load(); return showNametagIcon; }

    public static synchronized void setColorIndex(int index) {
        load();
        colorIndex = Math.max(0, Math.min(COLORS.length - 1, index));
        save();
    }

    public static synchronized void setLogoColorIndex(int index) {
        load();
        logoColorIndex = Math.max(0, Math.min(COLORS.length - 1, index));
        save();
    }

    public static synchronized void setTextColorIndex(int index) {
        load();
        textColorIndex = Math.max(0, Math.min(COLORS.length - 1, index));
        save();
    }

    public static synchronized void setShowNametagIcon(boolean enabled) {
        load();
        showNametagIcon = enabled;
        save();
    }

    private static void save() {
        File f = file();
        File parent = f.getParentFile();
        if (parent != null) parent.mkdirs();
        Properties p = new Properties();
        p.setProperty("nametagColor", Integer.toString(colorIndex));
        p.setProperty("logoColor", Integer.toString(logoColorIndex));
        p.setProperty("textColor", Integer.toString(textColorIndex));
        p.setProperty("showNametagIcon", Boolean.toString(showNametagIcon));
        try (FileOutputStream out = new FileOutputStream(f)) {
            p.store(out, "Lunar Forge local Lunar+ display settings");
        } catch (Exception ignored) {}
    }
}
