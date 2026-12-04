package com.t3wm0n.rpgit.util;

import com.t3wm0n.rpgit.ModDataComponents;
import com.t3wm0n.rpgit.ModifierEntry;
import com.t3wm0n.rpgit.TierData;
import net.minecraft.world.item.ItemStack;

public class TierAttributeHelper {

    public static double getAttribute(ItemStack stack, String attributeId, double baseValue) {

        TierData tier = stack.get(ModDataComponents.TIER_DATA);
        if (tier == null)
            return baseValue;

        int exp = stack.getOrDefault(ModDataComponents.EXPERIENCE, 0);
        int level = ExperienceUtil.getLevel(exp);
        double levelMultiplier = ExperienceUtil.getMultiplier(exp);

        double value = baseValue;

        for (ModifierEntry entry : tier.modifiers()) {

            if (!entry.target().equals("attribute"))
                continue;

            if (entry.attribute().isEmpty())
                continue;

            if (!entry.attribute().get().equals(attributeId))
                continue;

            double modifier = entry.value() * levelMultiplier;

            switch (entry.operation()) {

                case "addition" ->
                        value += modifier;

                case "multiply_base" ->
                        value += baseValue * modifier;

                case "multiply_total" ->
                        value *= 1.0 + modifier;
            }
        }

        return value;
    }
}