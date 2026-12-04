package com.t3wm0n.rpgit.event;

import com.t3wm0n.rpgit.LegendaryTiers;
import com.t3wm0n.rpgit.util.TierAttributeHelper;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * Замена ArrowMixin (@ModifyArg на Entity#hurt внутри AbstractArrow#onHitEntity).
 * <p>
 * LivingIncomingDamageEvent срабатывает в том же месте цепочки (до брони и зачарований),
 * а оружие, из которого выпущена стрела, доступно через публичный AbstractArrow#getWeaponItem().
 * Приоритет HIGH — чтобы множитель применялся ДО критического удара (CriticalHitHandler),
 * как и было с миксином.
 */
@EventBusSubscriber(modid = LegendaryTiers.MOD_ID)
public final class ArrowDamageHandler {

    private static final String ARROW_DAMAGE_ATTRIBUTE = "legendarytiers:generic.arrow_damage";

    private ArrowDamageHandler() {
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity().level().isClientSide()) {
            return;
        }
        if (!(event.getSource().getDirectEntity() instanceof AbstractArrow arrow)) {
            return;
        }

        ItemStack weapon = arrow.getWeaponItem();
        if (weapon == null || weapon.isEmpty()) {
            return;
        }

        double multiplier = TierAttributeHelper.getAttribute(weapon, ARROW_DAMAGE_ATTRIBUTE, 1.0);
        if (multiplier != 1.0) {
            event.setAmount(event.getAmount() * (float) multiplier);
        }
    }
}
