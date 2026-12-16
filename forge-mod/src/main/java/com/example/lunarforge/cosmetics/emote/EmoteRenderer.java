package com.example.lunarforge.cosmetics.emote;

import com.example.lunarforge.cosmetics.CosmeticTextures;
import com.example.lunarforge.cosmetics.render.Mannequin;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.opengl.GL11;

public final class EmoteRenderer {
    private static final float SCALE = .9375f;
    private int savedView = -1;

    @SubscribeEvent
    public void render(RenderPlayerEvent.Pre event) {
        AbstractClientPlayer p = (AbstractClientPlayer)event.entityPlayer;
        Emotes.Emote e = Emotes.playing(p);
        if (e == null || !Emotes.ready()) return;
        boolean preview = p instanceof Mannequin;
        float frame = Emotes.frame(p, event.partialRenderTick, preview);
        if (frame < 0) { Emotes.finish(p); return; }
        event.setCanceled(true);

        Bobj body = Emotes.body("slim".equals(p.getSkinType())), lib = Emotes.library();
        Bobj.Action action = lib.actions.get("emote_" + e.key);
        float[][] skin = body.pose(action, frame);
        float yaw = preview ? p.renderYawOffset : p.prevRenderYawOffset + (p.renderYawOffset - p.prevRenderYawOffset) * event.partialRenderTick;

        GlStateManager.pushMatrix();
        GlStateManager.translate(event.x, event.y, event.z);
        GlStateManager.rotate(-yaw, 0, 1, 0);
        GlStateManager.scale(SCALE, SCALE, SCALE);
        GlStateManager.enableRescaleNormal();
        GlStateManager.color(1, 1, 1, 1);
        GlStateManager.enableAlpha();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        Minecraft.getMinecraft().getTextureManager().bindTexture(p.getLocationSkin());
        for (Bobj.Mesh m : body.meshes.values())
            if (m.name.equals("body")) draw(m, skin);
        for (String[] prop : e.meshes) {
            if (frame < Float.parseFloat(prop[1])) continue;
            Bobj.Mesh m = lib.meshes.get(prop[0]);
            String tex = Emotes.meshTexture(prop[0]);
            ResourceLocation loc = tex == null ? null : CosmeticTextures.get(tex, false);
            if (m == null || loc == null) continue;
            Minecraft.getMinecraft().getTextureManager().bindTexture(loc);
            draw(m, skin);
        }
        GlStateManager.disableBlend();
        GlStateManager.disableRescaleNormal();
        GlStateManager.popMatrix();

        if ("make_it_rain".equals(e.particleEffect)) drawMoneyRain(p, event.x, event.y, event.z, frame);
        if ((e.morph != null && !e.morph.isEmpty()) || (e.particleEffect != null && !e.particleEffect.isEmpty()))\n            EmoteParticles.render(e, event.x, event.y, event.z, frame);
    }

    /**
     * Lightweight billboard particles for the Make It Rain emote.
     * Positions are derived from the emote frame so the effect stays in sync
     * with the animation and does not need a per-player particle entity list.
     */
    private static void drawMoneyRain(AbstractClientPlayer player, double x, double y, double z, float frame) {
        ResourceLocation texture = CosmeticTextures.get("emotes/textures/dollar.webp", false);
        if (texture == null) return;

        Minecraft mc = Minecraft.getMinecraft();
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, z);
        GlStateManager.rotate(-mc.getRenderManager().playerViewY, 0, 1, 0);
        GlStateManager.rotate(mc.getRenderManager().playerViewX, 1, 0, 0);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.disableLighting();
        GlStateManager.depthMask(false);
        mc.getTextureManager().bindTexture(texture);

        WorldRenderer wr = Tessellator.getInstance().getWorldRenderer();
        wr.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
        final int count = 14;
        for (int i = 0; i < count; i++) {
            double phase = frame * 0.075 + i * 0.173;
            double fall = phase - Math.floor(phase);
            double px = Math.sin(i * 12.9898) * 0.95;
            double pz = Math.cos(i * 7.233) * 0.75;
            double py = 0.25 + (1.0 - fall) * 3.1;
            double sway = Math.sin(phase * Math.PI * 2.0 + i) * 0.12;
            double halfW = 0.11;
            double halfH = 0.15;
            double cx = px + sway;
            wr.pos(cx - halfW, py - halfH, pz).tex(0, 1).endVertex();
            wr.pos(cx - halfW, py + halfH, pz).tex(0, 0).endVertex();
            wr.pos(cx + halfW, py + halfH, pz).tex(1, 0).endVertex();
            wr.pos(cx + halfW, py - halfH, pz).tex(1, 1).endVertex();
        }
        Tessellator.getInstance().draw();

        GlStateManager.depthMask(true);
        GlStateManager.enableLighting();
        GlStateManager.disableBlend();
        GlStateManager.popMatrix();
    }


    /**
     * Visible fallback for emotes whose CDN particle scheme is not available.
     * This is deliberately lightweight and deterministic: it avoids spawning
     * world entities and keeps the effect synchronized to the emote timeline.
     */
    private static void drawMorphFallback(String morph, double x, double y, double z, float frame) {
        int hash = morph.hashCode();
        float r = .35f + ((hash >>> 16) & 0x7f) / 255f;
        float g = .35f + ((hash >>> 8) & 0x7f) / 255f;
        float b = .35f + (hash & 0x7f) / 255f;
        Minecraft mc = Minecraft.getMinecraft();
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, z);
        GlStateManager.rotate(-mc.getRenderManager().playerViewY, 0, 1, 0);
        GlStateManager.rotate(mc.getRenderManager().playerViewX, 1, 0, 0);
        GlStateManager.disableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.disableLighting();
        GlStateManager.depthMask(false);
        WorldRenderer wr = Tessellator.getInstance().getWorldRenderer();
        wr.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        for (int i = 0; i < 18; i++) {
            double phase = frame * .055 + i * .137;
            double cycle = phase - Math.floor(phase);
            double angle = i * 2.399963229728653 + phase * .35;
            double radius = .35 + (i % 5) * .13;
            double cx = Math.cos(angle) * radius;
            double cz = Math.sin(angle) * radius;
            double cy = .2 + cycle * 2.15;
            double size = .035 + (i % 3) * .009;
            float alpha = (float)(.25 + .75 * Math.sin(cycle * Math.PI));
            float cr = Math.min(1f, r + (i % 3) * .12f);
            float cg = Math.min(1f, g + ((i + 1) % 3) * .12f);
            float cb = Math.min(1f, b + ((i + 2) % 3) * .12f);
            wr.pos(cx-size, cy-size, cz).color(cr,cg,cb,alpha).endVertex();
            wr.pos(cx-size, cy+size, cz).color(cr,cg,cb,alpha).endVertex();
            wr.pos(cx+size, cy+size, cz).color(cr,cg,cb,alpha).endVertex();
            wr.pos(cx+size, cy-size, cz).color(cr,cg,cb,alpha).endVertex();
        }
        Tessellator.getInstance().draw();
        GlStateManager.depthMask(true);
        GlStateManager.enableLighting();
        GlStateManager.disableBlend();
        GlStateManager.enableTexture2D();
        GlStateManager.popMatrix();
    }

    private static void draw(Bobj.Mesh m, float[][] skin) {
        int n = m.pos.length / 3;
        float[] out = new float[n * 3];
        float[][] rot = new float[n][];
        for (int i = 0; i < n; i++) {
            float x = m.pos[i * 3], y = m.pos[i * 3 + 1], z = m.pos[i * 3 + 2];
            int[] bi = m.weightBones[i]; float[] bw = m.weights[i];
            float total = 0, ox = 0, oy = 0, oz = 0;
            for (int k = 0; k < bi.length; k++) {
                float[] s = skin[bi[k]]; float w = bw[k];
                ox += w * (s[0] * x + s[4] * y + s[8] * z + s[12]);
                oy += w * (s[1] * x + s[5] * y + s[9] * z + s[13]);
                oz += w * (s[2] * x + s[6] * y + s[10] * z + s[14]);
                total += w;
            }
            if (total <= 0) { ox = x; oy = y; oz = z; } else { ox /= total; oy /= total; oz /= total; }
            out[i * 3] = ox; out[i * 3 + 1] = oy; out[i * 3 + 2] = oz;
            rot[i] = bi.length > 0 ? skin[bi[0]] : null;
        }
        WorldRenderer wr = Tessellator.getInstance().getWorldRenderer();
        wr.begin(GL11.GL_TRIANGLES, DefaultVertexFormats.OLDMODEL_POSITION_TEX_NORMAL);
        for (int t = 0; t < m.tris.length; t += 3) {
            int v = m.tris[t], vt = m.tris[t + 1], vn = m.tris[t + 2];
            float u = vt >= 0 ? m.uv[vt * 2] : 0, vv = vt >= 0 ? m.uv[vt * 2 + 1] : 0;
            float nx = 0, ny = 1, nz = 0;
            if (vn >= 0) {
                nx = m.normals[vn * 3]; ny = m.normals[vn * 3 + 1]; nz = m.normals[vn * 3 + 2];
                float[] s = rot[v];
                if (s != null) { float a = s[0] * nx + s[4] * ny + s[8] * nz, b = s[1] * nx + s[5] * ny + s[9] * nz, c = s[2] * nx + s[6] * ny + s[10] * nz; nx = a; ny = b; nz = c; }
            }
            wr.pos(out[v * 3], out[v * 3 + 1], out[v * 3 + 2]).tex(u, vv).normal(nx, ny, nz).endVertex();
        }
        Tessellator.getInstance().draw();
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null) { savedView = -1; return; }
        Emotes.Emote e = Emotes.playing(mc.thePlayer);
        if (e != null) {
            net.minecraft.util.MovementInput in = mc.thePlayer.movementInput;
            boolean moving = in != null && (in.moveForward != 0 || in.moveStrafe != 0 || in.jump || in.sneak);
            if (moving || Emotes.frame(mc.thePlayer, 0, false) < 0) { Emotes.stop(mc.thePlayer); e = null; }
        }
        if (e != null && savedView < 0) { savedView = mc.gameSettings.thirdPersonView; mc.gameSettings.thirdPersonView = 2; }
        else if (e == null && savedView >= 0) { mc.gameSettings.thirdPersonView = savedView; savedView = -1; }
    }
}
