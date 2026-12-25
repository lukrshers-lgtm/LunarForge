package com.example.lunarforge.cosmetics;

import com.google.gson.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.apache.logging.log4j.LogManager;

/** Persistent named cosmetic loadout presets shown in the Fits tab. */
public final class FitManager {
    public static final class Fit {
        public String id;
        public String name;
        public List<Integer> cosmetics = new ArrayList<Integer>();
    }
    private static final List<Fit> FITS = new ArrayList<Fit>();
    private static boolean loaded;
    private FitManager() {}

    public static synchronized List<Fit> all() { load(); return new ArrayList<Fit>(FITS); }

    public static synchronized boolean saveCurrent(String name) {
        load();
        String clean = name == null ? "" : name.trim();
        if (clean.isEmpty() || clean.length() > 24) return false;
        List<Cosmetic> worn = Loadout.equipped();
        if (worn.isEmpty()) return false;
        Fit fit = new Fit();
        fit.id = UUID.randomUUID().toString();
        fit.name = clean;
        for (Cosmetic cosmetic : worn) fit.cosmetics.add(cosmetic.id);
        FITS.add(fit);
        save();
        return true;
    }

    public static synchronized boolean isEquipped(Fit fit) {
        if (fit == null) return false;
        Set<Integer> current = new HashSet<Integer>();
        for (Cosmetic cosmetic : Loadout.equipped()) current.add(cosmetic.id);
        return current.equals(new HashSet<Integer>(fit.cosmetics));
    }

    public static synchronized void equip(String id) {
        load();
        for (Fit fit : FITS) if (fit.id.equals(id)) {
            Loadout.unequipAll();
            for (Integer cosmeticId : fit.cosmetics) {
                Cosmetic cosmetic = CosmeticCatalog.get(cosmeticId);
                if (cosmetic != null) Loadout.toggle(cosmetic);
            }
            return;
        }
    }

    public static synchronized void delete(String id) {
        load();
        for (Iterator<Fit> it=FITS.iterator(); it.hasNext();) if (it.next().id.equals(id)) { it.remove(); break; }
        save();
    }

    private static File file() { return CosmeticFolder.config("fits.json"); }
    private static synchronized void load() {
        if (loaded) return;
        loaded = true;
        File f=file();
        if (!f.isFile()) return;
        try (Reader in=new InputStreamReader(new FileInputStream(f), StandardCharsets.UTF_8)) {
            JsonObject root=new JsonParser().parse(in).getAsJsonObject();
            JsonArray array=root.getAsJsonArray("fits");
            if (array != null) for (JsonElement e : array) {
                Fit fit=new Gson().fromJson(e, Fit.class);
                if (fit != null && fit.id != null && fit.name != null) FITS.add(fit);
            }
        } catch (Exception ex) { LogManager.getLogger("LunarForge/Fits").warn("Could not load saved fits", ex); }
    }
    private static synchronized void save() {
        JsonObject root=new JsonObject();
        root.add("fits", new Gson().toJsonTree(FITS));
        File f=file(); f.getParentFile().mkdirs();
        try (Writer out=new OutputStreamWriter(new FileOutputStream(f), StandardCharsets.UTF_8)) {
            new GsonBuilder().setPrettyPrinting().create().toJson(root, out);
        } catch (IOException ex) { LogManager.getLogger("LunarForge/Fits").warn("Could not save fits", ex); }
    }
}
