package com.example.lunarforge.cosmetics.render;

import com.example.lunarforge.cosmetics.*;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.client.renderer.entity.RendererLivingEntity;
import net.minecraft.client.renderer.entity.layers.LayerCape;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.ReflectionHelper;
import org.apache.logging.log4j.LogManager;
import org.lwjgl.opengl.GL11;

public final class CosmeticLayers {
    private static boolean installed;

    private CosmeticLayers() {}

    public static List<Cosmetic> worn(EntityPlayer player) {
        if (player instanceof Mannequin) return ((Mannequin)player).cosmetics();
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer != null && player.getUniqueID().equals(mc.thePlayer.getUniqueID())) return Loadout.equipped();
        return Collections.emptyList();
    }

    public static final class Events {
        @net.minecraftforge.fml.common.eventhandler.SubscribeEvent
        public void pre(net.minecraftforge.client.event.RenderLivingEvent.Pre event) {
            if (!(event.entity instanceof EntityPlayer) || !(event.renderer instanceof RenderPlayer)) return;
            EntityPlayer p = (EntityPlayer)event.entity;
            net.minecraft.client.model.ModelPlayer m = ((RenderPlayer)event.renderer).getMainModel();
            List<Cosmetic> worn = worn(p);
            if (!worn.isEmpty()) GeckoCosmetics.hideParts(p, m, worn);
        }

        @net.minecraftforge.fml.common.eventhandler.SubscribeEvent
        public void name(net.minecraftforge.client.event.RenderLivingEvent.Specials.Pre event) {
            if (event.entity instanceof Mannequin) event.setCanceled(true);
        }
    }

    static final class Unhide implements LayerRenderer<AbstractClientPlayer> {
        private final RenderPlayer render;
        Unhide(RenderPlayer render) { this.render = render; }

        @Override public void doRenderLayer(AbstractClientPlayer p, float a, float b, float c, float d, float e, float f, float g) {
            net.minecraft.client.model.ModelPlayer m = render.getMainModel();
            m.bipedHead.showModel = m.bipedBody.showModel = m.bipedRightArm.showModel = m.bipedLeftArm.showModel = true;
            m.bipedRightLeg.showModel = m.bipedLeftLeg.showModel = true;
        }

        @Override public boolean shouldCombineTextures() { return false; }
    }

    static final class Models implements LayerRenderer<AbstractClientPlayer> {
        private final RenderPlayer render;

        Models(RenderPlayer render) { this.render = render; }

        @Override public void doRenderLayer(AbstractClientPlayer p, float limbSwing, float limbSwingAmount, float partialTicks,
                                            float ageInTicks, float netHeadYaw, float headPitch, float scale) {
            if (p.isInvisible()) return;
            for (Cosmetic c : worn(p)) {
                if (!visibleByGeneralSetting(c) || !c.renderable()) continue;
                if (c.geckolib) GeckoCosmetics.render(p, render.getMainModel(), c, partialTicks);
                else if (c.type != CosmeticType.CLOAK && c.type != CosmeticType.WINGS) ObjCosmetics.render(p, render.getMainModel(), c);
            }
        }

        @Override public boolean shouldCombineTextures() { return false; }
    }

    private static boolean visibleByGeneralSetting(Cosmetic c) {
        String key;
        switch (c.type) {
            case CLOAK: key = "showCloaks"; break;
            case HAT: key = "showHats"; break;
            case BANDANNA: key = "showBandannas"; break;
            case GLASSES: key = "showGlasses"; break;
            case MASK: key = "showMasks"; break;
            case PET: key = "showPets"; break;
            case COMPANION: key = "showCompanions"; break;
            case BACKPACK: key = "showBackpacks"; break;
            case BODYWEAR: key = "showBodywear"; break;
            case NECKWEAR: key = "showNeckwear"; break;
            case WINGS: key = "showWings"; break;
            case BELTS: key = "showBelts"; break;
            case SHOES: key = "showShoes"; break;
            case WRISTWEAR: key = "showWristwear"; break;
            case SHIELDS: key = "showShields"; break;
            case AURAS: key = "showAuras"; break;
            case SUITS: key = "showSuits"; break;
            case SWORD: key = "showSwords"; break;
            case PICKAXE: key = "showPickaxes"; break;
            case AXE: key = "showAxes"; break;
            case SHOVEL: key = "showShovels"; break;
            case HOE: key = "showHoes"; break;
            case HAND: key = "showEmptyHandItems"; break;
            default: key = null;
        }
        if (key == null) return true;
        boolean headwear = c.type == CosmeticType.HAT || c.type == CosmeticType.BANDANNA
            || c.type == CosmeticType.GLASSES || c.type == CosmeticType.MASK;
        boolean bodywear = c.type == CosmeticType.BACKPACK || c.type == CosmeticType.BODYWEAR
            || c.type == CosmeticType.NECKWEAR || c.type == CosmeticType.WINGS
            || c.type == CosmeticType.BELTS || c.type == CosmeticType.SHOES
            || c.type == CosmeticType.WRISTWEAR || c.type == CosmeticType.SHIELDS
            || c.type == CosmeticType.AURAS || c.type == CosmeticType.SUITS;
        boolean item = c.type == CosmeticType.SWORD || c.type == CosmeticType.PICKAXE
            || c.type == CosmeticType.AXE || c.type == CosmeticType.SHOVEL
            || c.type == CosmeticType.HOE || c.type == CosmeticType.HAND;

        // "Show All" is a master override, not a prerequisite for every
        // individual category switch. Individual switches remain useful
        // when the master override is off.
        if (headwear && com.example.lunarforge.gui.ui.UiModel.generalFlag("showHeadwearAll", false)) return true;
        if (bodywear && com.example.lunarforge.gui.ui.UiModel.generalFlag("showBodywearAll", false)) return true;
        if (item && com.example.lunarforge.gui.ui.UiModel.generalFlag("showItems", false)) return true;
        return com.example.lunarforge.gui.ui.UiModel.generalFlag(key, false);
    }

    static Cosmetic find(EntityPlayer player, CosmeticType type) {
        for (Cosmetic c : worn(player))
            if (c.type == type && visibleByGeneralSetting(c) && !c.geckolib && c.renderable()) return c;
        return null;
    }

    public static void install() {
        if (installed) return;
        installed = true;
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new Events());
        com.example.lunarforge.cosmetics.emote.EmoteRenderer emotes = new com.example.lunarforge.cosmetics.emote.EmoteRenderer();
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(emotes);
        net.minecraftforge.fml.common.FMLCommonHandler.instance().bus().register(emotes);
        for (RenderPlayer render : Minecraft.getMinecraft().getRenderManager().getSkinMap().values()) {
            try {
                List<LayerRenderer<?>> layers = ReflectionHelper.getPrivateValue(RendererLivingEntity.class, render, "layerRenderers", "field_177097_h");

                for (int i = 0; i < layers.size(); i++)
                    if (layers.get(i) instanceof LayerCape) layers.set(i, new Cloak(render, layers.get(i)));
                if (!containsCloak(layers)) layers.add(new Cloak(render, null));
                layers.add(0, new Unhide(render));
                layers.add(new Wings(render));
                layers.add(new Models(render));
            } catch (Exception e) {
                LogManager.getLogger("LunarForge/Cosmetics").error("Could not add cosmetic layers", e);
            }
        }
    }

    private static boolean containsCloak(List<LayerRenderer<?>> layers) {
        for (LayerRenderer<?> l : layers) if (l instanceof Cloak) return true;
        return false;
    }

    static final class Cloak implements LayerRenderer<AbstractClientPlayer> {
        private final RenderPlayer render;
        @SuppressWarnings("rawtypes") private final LayerRenderer vanilla;

        Cloak(RenderPlayer render, LayerRenderer<?> vanilla) { this.render = render; this.vanilla = vanilla; }

        @SuppressWarnings("unchecked")
        @Override public void doRenderLayer(AbstractClientPlayer p, float limbSwing, float limbSwingAmount, float partialTicks,
                                            float ageInTicks, float netHeadYaw, float headPitch, float scale) {
            Cosmetic cloak = find(p, CosmeticType.CLOAK);
            ResourceLocation texture = cloak == null || p.isInvisible() ? null : CosmeticTextures.get(cloak);
            boolean cloth = com.example.lunarforge.gui.ui.UiModel.generalFlag("showClothCloaks", false);
            if (texture == null) {
                // Render the player's normal cape through the cloth mesh when enabled.
                if (cloth) {
                    if (p.isWearing(net.minecraft.entity.player.EnumPlayerModelParts.CAPE) && p.getLocationCape() != null)
                        renderWaveyClothCape(render, p, partialTicks, p.getLocationCape());
                } else if (vanilla != null) {
                    vanilla.doRenderLayer(p, limbSwing, limbSwingAmount, partialTicks, ageInTicks, netHeadYaw, headPitch, scale);
                }
                return;
            }
            if (cloth) {
                renderWaveyClothCape(render, p, partialTicks, texture);
                return;
            }
            GlStateManager.color(1, 1, 1, 1);
            Minecraft.getMinecraft().getTextureManager().bindTexture(texture);
            GlStateManager.pushMatrix();
            GlStateManager.translate(0, 0, .125f);

            boolean still = p instanceof Mannequin;
            double dx = still ? 0 : p.prevChasingPosX + (p.chasingPosX - p.prevChasingPosX) * partialTicks - (p.prevPosX + (p.posX - p.prevPosX) * partialTicks);
            double dy = still ? 0 : p.prevChasingPosY + (p.chasingPosY - p.prevChasingPosY) * partialTicks - (p.prevPosY + (p.posY - p.prevPosY) * partialTicks);
            double dz = still ? 0 : p.prevChasingPosZ + (p.chasingPosZ - p.prevChasingPosZ) * partialTicks - (p.prevPosZ + (p.posZ - p.prevPosZ) * partialTicks);
            float yaw = p.prevRenderYawOffset + (p.renderYawOffset - p.prevRenderYawOffset) * partialTicks;
            double sin = MathHelper.sin(yaw * (float)Math.PI / 180f), cos = -MathHelper.cos(yaw * (float)Math.PI / 180f);
            float lift = MathHelper.clamp_float((float)dy * 10f, -6f, 32f);
            float forward = (float)(dx * sin + dz * cos) * 100f;
            float side = (float)(dx * cos - dz * sin) * 100f;
            if (forward < 0) forward = 0;
            float bob = still ? 0 : p.prevCameraYaw + (p.cameraYaw - p.prevCameraYaw) * partialTicks;
            lift += MathHelper.sin((p.prevDistanceWalkedModified + (p.distanceWalkedModified - p.prevDistanceWalkedModified) * partialTicks) * 6f) * 32f * bob;
            if (p.isSneaking()) lift += 25f;
            GlStateManager.rotate(6f + forward / 2f + lift, 1, 0, 0);
            GlStateManager.rotate(side / 2f, 0, 0, 1);
            GlStateManager.rotate(-side / 2f, 0, 1, 0);
            GlStateManager.rotate(180f, 0, 1, 0);
            render.getMainModel().renderCape(.0625f);
            GlStateManager.popMatrix();
        }

        @Override public boolean shouldCombineTextures() { return false; }
    }

    /**
     * Segmented WaveyCapes-style mesh for the player's vanilla cape.
     * The rows flex independently with a smooth travelling wave; the lower
     * rows lag behind movement and wind, giving the cloth a soft drape.
     */
    private static void renderWaveyClothCape(RenderPlayer render, AbstractClientPlayer p, float partialTicks,
                                              ResourceLocation capeTexture) {
        if (p.isInvisible() || capeTexture == null) return;

        Minecraft mc = Minecraft.getMinecraft();
        mc.getTextureManager().bindTexture(capeTexture);

        double dx = p.prevChasingPosX + (p.chasingPosX - p.prevChasingPosX) * partialTicks
            - (p.prevPosX + (p.posX - p.prevPosX) * partialTicks);
        double dy = p.prevChasingPosY + (p.chasingPosY - p.prevChasingPosY) * partialTicks
            - (p.prevPosY + (p.posY - p.prevPosY) * partialTicks);
        double dz = p.prevChasingPosZ + (p.chasingPosZ - p.prevChasingPosZ) * partialTicks
            - (p.prevPosZ + (p.posZ - p.prevPosZ) * partialTicks);
        float yaw = p.prevRenderYawOffset + (p.renderYawOffset - p.prevRenderYawOffset) * partialTicks;
        double sin = MathHelper.sin(yaw * (float)Math.PI / 180f);
        double cos = -MathHelper.cos(yaw * (float)Math.PI / 180f);
        float lift = MathHelper.clamp_float((float)dy * 10f, -6f, 32f);
        float forward = (float)(dx * sin + dz * cos) * 100f;
        float side = (float)(dx * cos - dz * sin) * 100f;
        if (forward < 0) forward = 0;
        float bob = p.prevCameraYaw + (p.cameraYaw - p.prevCameraYaw) * partialTicks;
        lift += MathHelper.sin((p.prevDistanceWalkedModified
            + (p.distanceWalkedModified - p.prevDistanceWalkedModified) * partialTicks) * 6f) * 32f * bob;
        if (p.isSneaking()) lift += 25f;

        float time = (p.ticksExisted + partialTicks) * .105f;
        float movement = Math.min(1f, MathHelper.sqrt_float((float)(dx * dx + dz * dz)) * 12f);
        float wind = MathHelper.sin(time * .73f + p.getEntityId() * .31f) * .035f;
        float turn = MathHelper.clamp_float(side / 900f, -.16f, .16f);
        GlStateManager.pushMatrix();
        GlStateManager.translate(0, 0, .125f);
        GlStateManager.rotate(5f + forward * .42f + lift * .72f, 1, 0, 0);
        GlStateManager.rotate(side * .24f, 0, 0, 1);
        GlStateManager.rotate(-side * .24f, 0, 1, 0);
        GlStateManager.rotate(180f, 0, 1, 0);
        GlStateManager.color(1, 1, 1, 1);

        final int rows = 16;
        final int columns = 8;
        net.minecraft.client.renderer.Tessellator tess = net.minecraft.client.renderer.Tessellator.getInstance();
        net.minecraft.client.renderer.WorldRenderer wr = tess.getWorldRenderer();
        GlStateManager.disableCull();
        wr.begin(GL11.GL_QUADS, net.minecraft.client.renderer.vertex.DefaultVertexFormats.POSITION_TEX_NORMAL);
        for (int row = 0; row < rows; row++) {
            float v0 = row / (float) rows;
            float v1 = (row + 1) / (float) rows;
            float y0 = row / 16f;
            float y1 = (row + 1) / 16f;
            for (int col = 0; col < columns; col++) {
                float u0 = col / (float) columns;
                float u1 = (col + 1) / (float) columns;
                float x0 = -5f / 16f + u0 * (10f / 16f);
                float x1 = -5f / 16f + u1 * (10f / 16f);
                float z00 = capeDepth(u0, v0, time, movement, wind, turn);
                float z10 = capeDepth(u1, v0, time, movement, wind, turn);
                float z01 = capeDepth(u0, v1, time, movement, wind, turn);
                float z11 = capeDepth(u1, v1, time, movement, wind, turn);
                float texU0 = u0 * (10f / 64f);
                float texU1 = u1 * (10f / 64f);
                float texV0 = v0 * (16f / 32f);
                float texV1 = v1 * (16f / 32f);
                wr.pos(x0, y0, z00).tex(texU0, texV0).normal(0, 0, 1).endVertex();
                wr.pos(x1, y0, z10).tex(texU1, texV0).normal(0, 0, 1).endVertex();
                wr.pos(x1, y1, z11).tex(texU1, texV1).normal(0, 0, 1).endVertex();
                wr.pos(x0, y1, z01).tex(texU0, texV1).normal(0, 0, 1).endVertex();
            }
        }
        tess.draw();
        GlStateManager.enableCull();
        GlStateManager.popMatrix();
    }

    private static float capeDepth(float u, float v, float time, float movement, float wind, float turn) {
        float edge = Math.abs(u - .5f) * 2f;
        float phase = time * 1.45f - v * 4.2f + u * 2.1f;
        float travellingWave = (float)Math.sin(phase) * (.035f + movement * .075f) * v;
        float flutter = (float)Math.sin(time * 2.1f + v * 7f + u * 3f) * (.012f + movement * .025f) * v;
        float windBend = wind * v * (1f + edge * .7f);
        float turnBend = turn * (u - .5f) * v * .55f;
        float gravityDrape = -.045f * v * v;
        return gravityDrape + travellingWave + flutter + windBend + turnBend;
    }

    static final class Wings implements LayerRenderer<AbstractClientPlayer> {
        private static final WingModel MODEL = new WingModel();
        private final RenderPlayer render;

        Wings(RenderPlayer render) { this.render = render; }

        @Override public void doRenderLayer(AbstractClientPlayer p, float limbSwing, float limbSwingAmount, float partialTicks,
                                            float ageInTicks, float netHeadYaw, float headPitch, float scale) {
            Cosmetic wings = find(p, CosmeticType.WINGS);
            if (wings == null || p.isInvisible()) return;
            ResourceLocation texture = CosmeticTextures.get(wings);
            if (texture == null) return;
            GlStateManager.pushMatrix();
            render.getMainModel().bipedBody.postRender(.0625f);
            if (p.isSneaking()) GlStateManager.translate(0, .2f, 0);
            GlStateManager.color(1, 1, 1, 1);
            MODEL.render(.13f, .0625f, texture);
            GlStateManager.popMatrix();
        }

        @Override public boolean shouldCombineTextures() { return false; }
    }
}
