package com.t3wm0n.rpgit.client.tooltip;

import com.t3wm0n.rpgit.LegendaryTiers;
import com.t3wm0n.rpgit.Rarity;
import net.minecraft.resources.ResourceLocation;

public final class TooltipHeaderTextures {

    private TooltipHeaderTextures() {}

    public static ResourceLocation get(Rarity rarity) {

        return switch (rarity) {

            case COMMON ->
                    texture("common");

            case RARE ->
                    texture("rare");

            case EPIC ->
                    texture("epic");

            case LEGENDARY ->
                    texture("legendary");

            case MYTHIC ->
                    texture("mythic");

            case DEMON ->
                    texture("demon");

            case DIVINE ->
                    texture("divine");

        };

    }

    private static ResourceLocation texture(String name) {

        return ResourceLocation.fromNamespaceAndPath(

                LegendaryTiers.MOD_ID,

                "textures/gui/tooltip/header/" + name + ".png"

        );

    }

}