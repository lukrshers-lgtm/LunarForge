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
            if (texture == null) {
                // Show Cloth Capes adds WaveyCapes-style motion to the normal
                // player cape. Leave vanilla rendering untouched when disabled.
                if (vanilla != null) {
                    if (com.example.lunarforge.gui.ui.UiModel.generalFlag("showClothCloaks", false))
                        renderWaveyClothCape(p, partialTicks);
                    else
                        vanilla.doRenderLayer(p, limbSwing, limbSwingAmount, partialTicks, ageInTicks, netHeadYaw, headPitch, scale);
                }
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
     * Lightweight cloth motion for the player's regular Minecraft cape.
     * Uses the same cape model and movement response as vanilla, with extra
     * low-amplitude, time-varying flex so the cape no longer moves as a rigid
     * board. All rendering stays on the render thread.
     */
    private static void renderWaveyClothCape(AbstractClientPlayer p, float partialTicks) {
        if (p.isInvisible() || !p.isWearing(net.minecraft.entity.player.EnumPlayerModelParts.CAPE)
                || p.getLocationCape() == null) return;

        Minecraft mc = Minecraft.getMinecraft();
        mc.getTextureManager().bindTexture(p.getLocationCape());
        GlStateManager.pushMatrix();
        GlStateManager.translate(0, 0, .125f);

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

        float time = (p.ticksExisted + partialTicks) * .12f;
        float speed = MathHelper.sqrt_float((float)(dx * dx + dz * dz));
        float flutter = MathHelper.sin(time + p.getEntityId() * .37f) * (1.5f + Math.min(3f, speed * 18f));
        float ripple = MathHelper.sin(time * 1.7f + p.getEntityId()) * 1.8f;
        GlStateManager.rotate(6f + forward / 2f + lift + flutter, 1, 0, 0);
        GlStateManager.rotate(side / 2f + ripple, 0, 0, 1);
        GlStateManager.rotate(-side / 2f + ripple * .45f, 0, 1, 0);
        GlStateManager.rotate(180f, 0, 1, 0);
        GlStateManager.color(1, 1, 1, 1);
        renderCapeModel(p).renderCape(.0625f);
        GlStateManager.popMatrix();
    }

    private static net.minecraft.client.model.ModelPlayer renderCapeModel(AbstractClientPlayer p) {
        return Minecraft.getMinecraft().getRenderManager().getSkinMap()
            .get(p.getSkinType().equals("slim") ? "default" : "default").getMainModel();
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
