package com.t3wm0n.rpgit.event;

import com.t3wm0n.rpgit.LegendaryTiers;
import com.t3wm0n.rpgit.ModAttributes;
import net.minecraft.world.entity.EntityTypes;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeModificationEvent;

@EventBusSubscriber(modid = LegendaryTiers.MOD_ID)
public class ModBusEvents {

    @SubscribeEvent
    public static void modifyEntityAttributes(EntityAttributeModificationEvent event) {
        event.add(EntityTypes.PLAYER, ModAttributes.CRIT_CHANCE);
        event.add(EntityTypes.PLAYER, ModAttributes.CRIT_DAMAGE);
        event.add(EntityTypes.PLAYER, ModAttributes.BOW_DRAW_SPEED);
        event.add(EntityTypes.PLAYER, ModAttributes.ARROW_DAMAGE);
    }
}