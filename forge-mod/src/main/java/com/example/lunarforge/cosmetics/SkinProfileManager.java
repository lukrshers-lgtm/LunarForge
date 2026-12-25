package com.example.lunarforge.cosmetics;

import com.google.gson.*;
import com.mojang.authlib.GameProfile;
import java.io.*;
import java.lang.reflect.Field;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.util.ResourceLocation;
import org.apache.logging.log4j.LogManager;

/** Client-side Minecraft username skin lookup, collection and local preview/apply. */
public final class SkinProfileManager {
    public static final class Skin {
        public String username;
        public String uuid;
        public String textureUrl;
        public String model = "default";
        public Skin() {}
        Skin(String username, String uuid, String textureUrl, String model) {
            this.username=username; this.uuid=uuid; this.textureUrl=textureUrl; this.model=model;
        }
    }

    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "LunarForge skin lookup"); t.setDaemon(true); return t;
    });
    private static final List<Skin> SAVED = new ArrayList<Skin>();
    private static boolean loaded;
    private static volatile Skin result;
    private static volatile String status = "Enter a Minecraft username to find its skin.";
    private static volatile ResourceLocation previewTexture;
    private static volatile String previewModel = "default";
    private static volatile ResourceLocation appliedTexture;

    private SkinProfileManager() {}

    public static String status() { return status; }
    public static Skin result() { return result; }
    public static ResourceLocation previewTexture() { return previewTexture; }
    public static void preview(final Skin skin) {
        if (skin == null) return;
        status = "Loading " + skin.username + " preview...";
        WORKER.submit(() -> {
            try {
                BufferedImage image = ImageIO.read(new URL(skin.textureUrl));
                if (image == null) throw new IOException("Could not decode the skin image.");
                Minecraft.getMinecraft().addScheduledTask(() -> {
                    try {
                        previewTexture = Minecraft.getMinecraft().getTextureManager().getDynamicTextureLocation("lunarforge_skin_preview", new DynamicTexture(image));
                        previewModel = skin.model;
                        result = skin;
                        status = "Previewing " + skin.username + ".";
                    } catch (Exception ex) { status = "Skin preview failed: " + ex.getMessage(); }
                });
            } catch (Exception ex) { status = "Could not load skin preview: " + ex.getMessage(); }
        });
    }
    public static void setPreviewModel(String model) { previewModel = "slim".equalsIgnoreCase(model) ? "slim" : "default"; }
    public static String previewModel() { return previewModel; }
    public static ResourceLocation renderedSkin(ResourceLocation vanilla, net.minecraft.client.entity.AbstractClientPlayer player) {
        Minecraft mc = Minecraft.getMinecraft();
        return player != null && player == mc.thePlayer && appliedTexture != null ? appliedTexture : vanilla;
    }

    public static String renderedSkinModel(String vanilla, net.minecraft.client.entity.AbstractClientPlayer player) {
        Minecraft mc = Minecraft.getMinecraft();
        return player != null && player == mc.thePlayer && appliedTexture != null ? previewModel : vanilla;
    }

    public static synchronized List<Skin> saved() {
        load();
        return new ArrayList<Skin>(SAVED);
    }

    public static void lookup(final String name) {
        final String username = name == null ? "" : name.trim();
        if (!username.matches("[A-Za-z0-9_]{1,16}")) {
            status = "Enter a valid Minecraft username (1–16 letters, numbers or _).";
            result = null;
            return;
        }
        result = null;
        status = "Looking up " + username + "...";
        WORKER.submit(() -> {
            try {
                JsonObject profile = getJson("https://api.mojang.com/users/profiles/minecraft/" + username);
                if (profile == null || !profile.has("id")) throw new IOException("No Minecraft profile was found.");
                String uuid = profile.get("id").getAsString();
                JsonObject session = getJson("https://sessionserver.mojang.com/session/minecraft/profile/" + uuid + "?unsigned=false");
                if (session == null || !session.has("properties")) throw new IOException("The skin profile could not be read.");
                String encoded = null;
                for (JsonElement e : session.getAsJsonArray("properties")) {
                    JsonObject p=e.getAsJsonObject();
                    if (p.has("name") && "textures".equals(p.get("name").getAsString())) { encoded=p.get("value").getAsString(); break; }
                }
                if (encoded == null) throw new IOException("This player has no published skin.");
                JsonObject textureData = new JsonParser().parse(new String(Base64.getDecoder().decode(encoded), StandardCharsets.UTF_8)).getAsJsonObject();
                JsonObject skinData = textureData.getAsJsonObject("textures").getAsJsonObject("SKIN");
                String skinUrl = skinData.get("url").getAsString();
                String model = "default";
                if (skinData.has("metadata") && skinData.getAsJsonObject("metadata").has("model"))
                    model = skinData.getAsJsonObject("metadata").get("model").getAsString();
                Skin found = new Skin(profile.has("name") ? profile.get("name").getAsString() : username, uuid, skinUrl, model);
                result = found;
                BufferedImage image = ImageIO.read(new URL(skinUrl));
                if (image == null) throw new IOException("The skin image could not be decoded.");
                final BufferedImage skinImage = image;
                Minecraft.getMinecraft().addScheduledTask(() -> {
                    try {
                        previewTexture = Minecraft.getMinecraft().getTextureManager().getDynamicTextureLocation(
                            "lunarforge_skin_preview", new DynamicTexture(skinImage));
                        previewModel = found.model;
                        status = "Found " + found.username + ". Preview it, then save or apply.";
                    } catch (Exception ex) { status = "Skin preview failed: " + ex.getMessage(); }
                });
            } catch (Exception ex) {
                result = null;
                status = ex.getMessage() == null ? "Skin lookup failed." : ex.getMessage();
            }
        });
    }

    public static synchronized boolean saveResult() {
        Skin skin = result;
        if (skin == null) { status = "Search for a skin before saving it."; return false; }
        load();
        for (Skin old : SAVED) if (old.uuid.equalsIgnoreCase(skin.uuid)) {
            status = skin.username + " is already in your saved skins.";
            return false;
        }
        SAVED.add(skin);
        save();
        status = "Saved " + skin.username + " to your skin collection.";
        return true;
    }

    public static synchronized void delete(Skin skin) {
        if (skin == null) return;
        load();
        for (Iterator<Skin> it=SAVED.iterator(); it.hasNext();) {
            if (it.next().uuid.equalsIgnoreCase(skin.uuid)) { it.remove(); break; }
        }
        save();
        status = "Removed " + skin.username + " from your collection.";
    }

    public static void apply(Skin skin) {
        if (skin == null) return;
        status = "Applying " + skin.username + "'s skin locally...";
        WORKER.submit(() -> {
            try {
                BufferedImage image = ImageIO.read(new URL(skin.textureUrl));
                if (image == null) throw new IOException("Could not decode the skin image.");
                Minecraft.getMinecraft().addScheduledTask(() -> {
                    try {
                        Minecraft mc = Minecraft.getMinecraft();
                        appliedTexture = mc.getTextureManager().getDynamicTextureLocation(
                            "lunarforge_applied_skin", new DynamicTexture(image));
                        if (mc.thePlayer == null || mc.theWorld == null) {
                            status = "Skin downloaded. Join a world, then press Apply again.";
                            return;
                        }
                        previewTexture = appliedTexture;
                        previewModel = skin.model;
                        status = "Applied " + skin.username + "'s skin to your character on this client. Other players will still see your account skin.";
                    } catch (Exception ex) { status = "Could not apply skin: " + ex.getMessage(); }
                });
            } catch (Exception ex) { status = "Could not download skin: " + ex.getMessage(); }
        });
    }

    private static boolean applyToLocalPlayer(Minecraft mc, ResourceLocation texture, String model) {
        try {
            if (mc.getNetHandler() == null || mc.getSession() == null || mc.thePlayer == null) return false;
            UUID playerId = mc.thePlayer.getUniqueID();
            NetworkPlayerInfo info = mc.getNetHandler().getPlayerInfo(playerId);
            if (info == null) {
                // Some servers omit the local player from the tab-list cache. Add a
                // local-only entry so AbstractClientPlayer can resolve our override.
                info = new NetworkPlayerInfo(mc.thePlayer.getGameProfile());
                Map<UUID, NetworkPlayerInfo> playerInfoMap = findPlayerInfoMap(mc.getNetHandler());
                if (playerInfoMap == null) {
                    LogManager.getLogger("LunarForge/Skins").warn("Could not locate the player-info map in " + mc.getNetHandler().getClass().getName());
                    return false;
                }
                playerInfoMap.put(playerId, info);
            }
            setTypedField(info, ResourceLocation.class, "locationSkin", texture, true);
            setSkinModelField(info, "slim".equalsIgnoreCase(model) ? "slim" : "default");
            return true;
        } catch (Exception ex) {
            LogManager.getLogger("LunarForge/Skins").warn("Could not override local player skin", ex);
            return false;
        }
    }

    @SuppressWarnings("unchecked")
    private static Map<UUID, NetworkPlayerInfo> findPlayerInfoMap(Object handler) throws Exception {
        Class<?> type = handler.getClass();
        while (type != null) {
            for (Field field : type.getDeclaredFields()) {
                if (!Map.class.isAssignableFrom(field.getType())) continue;
                field.setAccessible(true);
                Object value = field.get(handler);
                if (value instanceof Map) return (Map<UUID, NetworkPlayerInfo>) value;
            }
            type = type.getSuperclass();
        }
        return null;
    }

    private static void setTypedField(Object target, Class<?> fieldType, String preferredName, Object value, boolean allowFallback) throws Exception {
        Class<?> type = target.getClass();
        while (type != null) {
            Field fallback = null;
            for (Field field : type.getDeclaredFields()) {
                if (!fieldType.isAssignableFrom(field.getType())) continue;
                if (preferredName.equals(field.getName())) {
                    field.setAccessible(true);
                    field.set(target, value);
                    return;
                }
                if (fallback == null) fallback = field;
            }
            if (allowFallback && fallback != null) {
                fallback.setAccessible(true);
                fallback.set(target, value);
                return;
            }
            type = type.getSuperclass();
        }
        throw new NoSuchFieldException("No " + fieldType.getSimpleName() + " field for " + preferredName);
    }

    private static void setSkinModelField(Object target, String model) throws Exception {
        Class<?> type = target.getClass();
        while (type != null) {
            Field fallback = null;
            for (Field field : type.getDeclaredFields()) {
                if (field.getType() != String.class) continue;
                if ("skinType".equals(field.getName())) {
                    field.setAccessible(true);
                    field.set(target, model);
                    return;
                }
                field.setAccessible(true);
                Object current = field.get(target);
                if (fallback == null && ("default".equals(current) || "slim".equals(current))) fallback = field;
            }
            if (fallback != null) { fallback.set(target, model); return; }
            type = type.getSuperclass();
        }
        throw new NoSuchFieldException("No skin model field in NetworkPlayerInfo");
    }

    private static JsonObject getJson(String address) throws IOException {
        HttpURLConnection connection = (HttpURLConnection)new URL(address).openConnection();
        connection.setConnectTimeout(8000);
        connection.setReadTimeout(10000);
        connection.setRequestProperty("User-Agent", "LunarForge/1.0");
        try {
            int code=connection.getResponseCode();
            if (code == 204 || code == 404) return null;
            if (code != 200) throw new IOException("Minecraft skin service returned HTTP " + code + ".");
            try (InputStream in=connection.getInputStream(); Reader reader=new InputStreamReader(in, StandardCharsets.UTF_8)) {
                return new JsonParser().parse(reader).getAsJsonObject();
            }
        } finally { connection.disconnect(); }
    }

    private static File file() { return CosmeticFolder.config("skins.json"); }
    private static synchronized void load() {
        if (loaded) return;
        loaded=true;
        File f=file();
        if (!f.isFile()) return;
        try (Reader in=new InputStreamReader(new FileInputStream(f), StandardCharsets.UTF_8)) {
            JsonObject root=new JsonParser().parse(in).getAsJsonObject();
            JsonArray array=root.getAsJsonArray("skins");
            if (array != null) for (JsonElement e : array) {
                Skin skin=new Gson().fromJson(e, Skin.class);
                if (skin != null && skin.uuid != null && skin.textureUrl != null) SAVED.add(skin);
            }
        } catch (Exception ex) { LogManager.getLogger("LunarForge/Skins").warn("Could not load saved skins", ex); }
    }
    private static synchronized void save() {
        JsonObject root=new JsonObject();
        root.add("skins", new Gson().toJsonTree(SAVED));
        File f=file(); f.getParentFile().mkdirs();
        try (Writer out=new OutputStreamWriter(new FileOutputStream(f), StandardCharsets.UTF_8)) {
            new GsonBuilder().setPrettyPrinting().create().toJson(root, out);
        } catch (IOException ex) { LogManager.getLogger("LunarForge/Skins").warn("Could not save skin collection", ex); }
    }
}
