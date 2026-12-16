package com.example.lunarforge.cosmetics.emote;

import com.example.lunarforge.cosmetics.CosmeticTextures;
import com.example.lunarforge.cosmetics.LunarCdn;
import com.google.gson.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.Future;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

/**
 * Lightweight Bedrock/Lunar particle-scheme reader.
 *
 * It reads Lunar's morph configuration and individual particle scheme JSON
 * files from the CDN. The simulation is derived from the emote timeline, so
 * remote players see the same effect without spawning client-only entities.
 */
final class EmoteParticles {
    private static final Map<String, List<Entry>> ENTRIES = new HashMap<String, List<Entry>>();
    private static final Map<String, Scheme> SCHEMES = new HashMap<String, Scheme>();
    private static Future<byte[]> CONFIG;
    private static boolean configRequested;
    private static final Random RANDOM = new Random();

    private EmoteParticles() {}

    static boolean render(Emotes.Emote emote, Bobj body, Bobj.Action action, double x, double y, double z, float frame) {
        if (emote == null || body == null || frame < 0) return false;
        List<Entry> entries = entries(emote);
        if (entries == null || entries.isEmpty()) return false;
        Minecraft mc = Minecraft.getMinecraft();
        boolean rendered = false;
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, z);
        GlStateManager.rotate(-mc.getRenderManager().playerViewY, 0, 1, 0);
        GlStateManager.rotate(mc.getRenderManager().playerViewX, 1, 0, 0);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.disableLighting();
        GlStateManager.depthMask(false);
        for (Entry entry : entries) {
            if (frame < entry.start || frame >= entry.end) continue;
            Scheme scheme = scheme(entry.scheme);
            if (scheme != null) rendered |= draw(scheme, entry, frame - entry.start, body, action, frame);
        }
        GlStateManager.depthMask(true);
        GlStateManager.enableLighting();
        GlStateManager.disableBlend();
        GlStateManager.color(1, 1, 1, 1);
        GlStateManager.popMatrix();
        return rendered;
    }

    private static synchronized List<Entry> entries(Emotes.Emote emote) {
        List<Entry> cached = ENTRIES.get(emote.key);
        if (cached != null) return cached;
        List<Entry> result = new ArrayList<Entry>();
        if (emote.morph != null && !emote.morph.isEmpty()) {
            if (!configRequested) {
                configRequested = true;
                CONFIG = LunarCdn.fetch("particles/configuration.json");
            }
            if (CONFIG == null || !CONFIG.isDone()) return null;
            try {
                byte[] bytes = CONFIG.get();
                if (bytes != null) {
                    JsonObject root = new JsonParser().parse(new String(bytes, StandardCharsets.UTF_8)).getAsJsonObject();
                    if (root.has(emote.morph)) {
                        JsonObject morph = root.getAsJsonObject(emote.morph);
                        JsonArray arr = morph.has("morphs") ? morph.getAsJsonArray("morphs") : new JsonArray();
                        for (JsonElement el : arr) {
                            JsonObject m = el.getAsJsonObject();
                            String scheme = extractScheme(string(m, "morph", ""));
                            if (scheme == null) continue;
                            float start = number(m, "start", 0);
                            float end = start + number(m, "length", emote.duration);
                            result.add(new Entry(scheme, start, end, vector(m, "translate", 0), vector(m, "scale", 1)));
                        }
                    }
                }
            } catch (Exception ignored) {}
        }
        // particleEffect schemes (including Make It Rain) do not depend on morph configuration.
        if (emote.particleEffect != null && !emote.particleEffect.isEmpty())
            result.add(new Entry(emote.particleEffect, 0, emote.duration, new float[]{0,0,0}, new float[]{1,1,1}));
        ENTRIES.put(emote.key, result);
        return result;
    }

    private static String extractScheme(String morph) {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("Scheme:\\s*\"([^\"]+)\"").matcher(morph);
        return m.find() ? m.group(1) : null;
    }

    private static synchronized Scheme scheme(String name) {
        if (SCHEMES.containsKey(name)) return SCHEMES.get(name);
        Future<byte[]> f = LunarCdn.fetch("particles/schemes/" + name + ".particle.json");
        if (f == null || !f.isDone()) return null;
        try {
            byte[] bytes = f.get();
            if (bytes == null) { SCHEMES.put(name, null); return null; }
            JsonObject root = new JsonParser().parse(new String(bytes, StandardCharsets.UTF_8)).getAsJsonObject();
            JsonObject effect = root.getAsJsonObject("particle_effect");
            JsonObject desc = effect.getAsJsonObject("description");
            JsonObject render = desc.getAsJsonObject("basic_render_parameters");
            JsonObject c = effect.getAsJsonObject("components");
            Scheme s = new Scheme();
            s.texture = string(render, "texture", "");
            s.bone = string(render, "bone", "anchor");
            if (s.texture.startsWith("lunar:")) s.texture = s.texture.substring(6);
            if (s.texture.startsWith("lunar:")) s.texture = s.texture.substring(6);
            if ("textures/particle/particles".equals(s.texture)) s.texture = "particles/textures/default_particles.webp";
            JsonObject localSpace = object(c, "minecraft:emitter_local_space");
            s.localPosition = localSpace.has("position") && localSpace.get("position").getAsBoolean();
            JsonObject steady = object(c, "minecraft:emitter_rate_steady");
            JsonObject instant = object(c, "minecraft:emitter_rate_instant");
            s.rate = number(steady, "spawn_rate", 0);
            s.max = Math.min(160, Math.max(1, (int)number(steady, "max_particles", 80)));
            s.instant = (int)number(instant, "num_particles", 0);
            JsonObject once = object(c, "minecraft:emitter_lifetime_once");
            JsonObject looping = object(c, "minecraft:emitter_lifetime_looping");
            s.active = number(once, "active_time", number(looping, "active_time", 9999));
            JsonObject life = object(c, "minecraft:particle_lifetime_expression");
            s.life = Math.max(.05f, number(life, "max_lifetime", 1));
            s.speed = number(c, "minecraft:particle_initial_speed", .2f);
            JsonObject dynamic = object(c, "minecraft:particle_motion_dynamic");
            s.ax = number(dynamic, "linear_acceleration", 0);
            JsonElement accel = dynamic.get("linear_acceleration");
            if (accel != null && accel.isJsonArray()) {
                if (accel.getAsJsonArray().size() > 1) s.ay = accel.getAsJsonArray().get(1).getAsFloat();
                if (accel.getAsJsonArray().size() > 2) s.az = accel.getAsJsonArray().get(2).getAsFloat();
            }
            s.drag = number(dynamic, "linear_drag_coefficient", 0);
            JsonObject shape = firstObject(c, "minecraft:emitter_shape_point", "minecraft:emitter_shape_disc", "minecraft:emitter_shape_sphere", "minecraft:emitter_shape_box");
            s.shape = shape == null ? "point" : c.has("minecraft:emitter_shape_disc") ? "disc" : c.has("minecraft:emitter_shape_sphere") ? "sphere" : c.has("minecraft:emitter_shape_box") ? "box" : "point";
            s.radius = number(shape, "radius", .5f);
            s.hx = component(shape, "half_dimensions", 0, .5f);
            s.hy = component(shape, "half_dimensions", 1, .5f);
            s.hz = component(shape, "half_dimensions", 2, .5f);
            JsonObject billboard = object(c, "minecraft:particle_appearance_billboard");
            s.width = component(billboard, "size", 0, .12f);
            s.height = component(billboard, "size", 1, s.width);
            JsonObject uv = object(billboard, "uv");
            s.texW = number(uv, "texture_width", 16);
            s.texH = number(uv, "texture_height", 16);
            s.u = component(uv, "uv", 0, 0);
            s.v = component(uv, "uv", 1, 0);
            s.uw = component(uv, "uv_size", 0, s.texW);
            s.uh = component(uv, "uv_size", 1, s.texH);
            JsonObject tint = object(c, "minecraft:particle_appearance_tinting");
            JsonElement color = tint.get("color");
            if (color != null && color.isJsonArray() && color.getAsJsonArray().size() >= 3) {
                s.r = color.getAsJsonArray().get(0).getAsFloat();
                s.g = color.getAsJsonArray().get(1).getAsFloat();
                s.b = color.getAsJsonArray().get(2).getAsFloat();
                if (color.getAsJsonArray().size() > 3) s.a = color.getAsJsonArray().get(3).getAsFloat();
            } else if (color != null && color.isJsonObject() && color.getAsJsonObject().has("gradient")) {
                JsonObject grad = color.getAsJsonObject().getAsJsonObject("gradient");
                if (!grad.entrySet().isEmpty()) {
                    for (Map.Entry<String, JsonElement> stop : grad.entrySet()) {
                        try {
                            float at = Float.parseFloat(stop.getKey());
                            String hex = stop.getValue().getAsString().replace("#", "");
                            if (hex.length() == 8) hex = hex.substring(2);
                            if (hex.length() != 6) continue;
                            s.gradient.add(new float[]{at,
                                Integer.parseInt(hex.substring(0,2),16)/255f,
                                Integer.parseInt(hex.substring(2,4),16)/255f,
                                Integer.parseInt(hex.substring(4,6),16)/255f});
                        } catch (Exception ignored) {}
                    }
                    Collections.sort(s.gradient, new Comparator<float[]>() {
                        @Override public int compare(float[] a, float[] b) { return Float.compare(a[0], b[0]); }
                    });
                }
            }
            SCHEMES.put(name, s);
            return s;
        } catch (Exception ex) {
            SCHEMES.put(name, null);
            return null;
        }
    }

    private static boolean draw(Scheme s, Entry e, float frame, Bobj body, Bobj.Action action, float absoluteFrame) {
        ResourceLocation texture = CosmeticTextures.get(s.texture, false);
        if (texture == null) return false;
        Minecraft.getMinecraft().getTextureManager().bindTexture(texture);
        WorldRenderer wr = Tessellator.getInstance().getWorldRenderer();
        wr.begin(GL11.GL_QUADS, net.minecraft.client.renderer.vertex.DefaultVertexFormats.POSITION_TEX_COLOR);
        float tick = frame / 20f;
        int count = s.instant > 0 ? Math.min((int)s.instant, (int)s.max) : Math.min((int)s.max, (int)(s.rate * Math.min(tick, s.active)));
        Integer boneIndex = body.boneIndex.get(s.bone);
        float[][] currentPose = s.localPosition ? body.bonePose(action, absoluteFrame) : null;
        float[] currentBone = boneIndex == null || currentPose == null ? null : currentPose[boneIndex];
        for (int i = 0; i < count; i++) {
            float born = s.instant > 0 ? 0 : (i + .5f) / Math.max(.01f, s.rate);
            float age = tick - born;
            if (age < 0 || age > s.life) continue;
            long seed = ((long)e.scheme.hashCode() << 32) ^ (i * 0x9E3779B97F4A7C15L);
            RANDOM.setSeed(seed);
            float rx = RANDOM.nextFloat() * 2 - 1, rz = RANDOM.nextFloat() * 2 - 1;
            float px = e.offset[0] + rx * (s.shape.equals("disc") || s.shape.equals("sphere") ? s.radius : s.hx);
            float py = e.offset[1] + (s.shape.equals("sphere") ? (RANDOM.nextFloat()*2-1)*s.radius : RANDOM.nextFloat()*s.hy);
            float pz = e.offset[2] + rz * (s.shape.equals("disc") || s.shape.equals("sphere") ? s.radius : s.hz);
            float vx = rx * s.speed, vy = s.speed, vz = rz * s.speed;
            float ax = s.ax, ay = s.ay, az = s.az;
            float[] emitterBone = null;
            if (!s.localPosition && boneIndex != null) {
                float spawnFrame = e.start + born * 20f;
                float[][] spawnPose = body.bonePose(action, spawnFrame);
                emitterBone = spawnPose[boneIndex];
                float[] pos = transformPoint(emitterBone, px, py, pz);
                float[] vel = transformVector(emitterBone, vx, vy, vz);
                float[] acc = transformVector(emitterBone, ax, ay, az);
                px = pos[0]; py = pos[1]; pz = pos[2];
                vx = vel[0]; vy = vel[1]; vz = vel[2];
                ax = acc[0]; ay = acc[1]; az = acc[2];
            }
            px += vx*age + .5f*ax*age*age;
            py += vy*age + .5f*ay*age*age;
            pz += vz*age + .5f*az*age*age;
            if (s.localPosition && currentBone != null) {
                float[] pos = transformPoint(currentBone, px, py, pz);
                px = pos[0]; py = pos[1]; pz = pos[2];
            }
            float fade = Math.max(0, Math.min(1, (s.life-age)/Math.max(.05f,s.life*.18f)));
            float alpha = s.a * fade;
            float cr = s.r, cg = s.g, cb = s.b;
            if (!s.gradient.isEmpty()) {
                float progress = Math.max(0, Math.min(1, age / Math.max(.05f, s.life)));
                float[] lo = s.gradient.get(0), hi = s.gradient.get(s.gradient.size()-1);
                for (int gi=1; gi<s.gradient.size(); gi++) if (progress <= s.gradient.get(gi)[0]) { lo=s.gradient.get(gi-1); hi=s.gradient.get(gi); break; }
                float span = Math.max(.0001f, hi[0]-lo[0]);
                float mix = Math.max(0, Math.min(1, (progress-lo[0])/span));
                cr=lo[1]+(hi[1]-lo[1])*mix; cg=lo[2]+(hi[2]-lo[2])*mix; cb=lo[3]+(hi[3]-lo[3])*mix;
            }
            float hw = Math.max(.015f, s.width * e.scale[0]);
            float hh = Math.max(.015f, s.height * e.scale[1]);
            float u0=s.u/s.texW, v0=s.v/s.texH, u1=(s.u+s.uw)/s.texW, v1=(s.v+s.uh)/s.texH;
            wr.pos(px-hw,py-hh,pz).tex(u0,v1).color(cr,cg,cb,alpha).endVertex();
            wr.pos(px-hw,py+hh,pz).tex(u0,v0).color(cr,cg,cb,alpha).endVertex();
            wr.pos(px+hw,py+hh,pz).tex(u1,v0).color(cr,cg,cb,alpha).endVertex();
            wr.pos(px+hw,py-hh,pz).tex(u1,v1).color(cr,cg,cb,alpha).endVertex();
        }
        Tessellator.getInstance().draw();
        return true;
    }

    private static float[] transformPoint(float[] m, float x, float y, float z) {
        return new float[]{m[0]*x + m[4]*y + m[8]*z + m[12],
            m[1]*x + m[5]*y + m[9]*z + m[13],
            m[2]*x + m[6]*y + m[10]*z + m[14]};
    }

    private static float[] transformVector(float[] m, float x, float y, float z) {
        return new float[]{m[0]*x + m[4]*y + m[8]*z,
            m[1]*x + m[5]*y + m[9]*z,
            m[2]*x + m[6]*y + m[10]*z};
    }
    private static JsonObject object(JsonObject o, String key) { return o != null && o.has(key) && o.get(key).isJsonObject() ? o.getAsJsonObject(key) : new JsonObject(); }
    private static JsonObject firstObject(JsonObject o, String... keys) { for(String k:keys) if(o.has(k)) return object(o,k); return null; }
    private static String string(JsonObject o,String k,String d) { return o!=null&&o.has(k)&&!o.get(k).isJsonNull()?o.get(k).getAsString():d; }
    private static float number(JsonObject o,String k,float d) { try { JsonElement v=o==null?null:o.get(k); return v!=null&&v.isJsonPrimitive()&&v.getAsJsonPrimitive().isNumber()?v.getAsFloat():d; } catch(Exception ex){return d;} }
    private static float component(JsonObject o,String k,int i,float d) { try { JsonElement v=o==null?null:o.get(k); if(v!=null&&v.isJsonArray()&&v.getAsJsonArray().size()>i)return v.getAsJsonArray().get(i).getAsFloat(); if(v!=null&&v.isJsonPrimitive())return v.getAsFloat(); }catch(Exception ignored){} return d; }
    private static float[] vector(JsonObject o,String k,float d) { return new float[]{component(o,k,0,d),component(o,k,1,d),component(o,k,2,d)}; }

    private static final class Entry {
        final String scheme; final float start,end; final float[] offset,scale;
        Entry(String scheme,float start,float end,float[] offset,float[] scale){this.scheme=scheme;this.start=start;this.end=end;this.offset=offset;this.scale=scale;}
    }
    private static final class Scheme {
        String texture,shape="point",bone="anchor"; boolean localPosition; float rate,max,instant,active,life,speed,ax,ay,az,drag,r=1,g=1,b=1,a=1;
        float radius=.5f,hx=.5f,hy=.5f,hz=.5f,width=.12f,height=.12f,texW=16,texH=16,u,v,uw=16,uh=16; final List<float[]> gradient = new ArrayList<float[]>();
    }
}
