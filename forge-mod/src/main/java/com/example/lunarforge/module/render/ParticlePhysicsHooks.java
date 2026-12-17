package com.example.lunarforge.module.render;

import com.example.lunarforge.module.ModuleManager;
import com.example.lunarforge.gui.ui.UiModel;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.entity.Entity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;

/** Controls block collision for particles without disabling their normal movement or gravity. */
public final class ParticlePhysicsHooks {
    private ParticlePhysicsHooks() {}

    @SuppressWarnings("unchecked")
    public static List<AxisAlignedBB> collisions(World world, Entity entity, AxisAlignedBB bounds) {
        if (entity instanceof EntityFX) {
            UiModel model = ModuleManager.model();
            if (model != null && !model.flag("performance", "particlePhysics", true)) {
                return Collections.emptyList();
            }
        }
        return world.getCollidingBoundingBoxes(entity, bounds);
    }
}
