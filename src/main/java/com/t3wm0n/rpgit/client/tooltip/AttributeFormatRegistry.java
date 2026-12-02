package com.t3wm0n.rpgit.client.tooltip;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ai.attributes.Attribute;

import java.util.HashMap;
import java.util.Map;

public final class AttributeFormatRegistry {

    private static final Map<Identifier, AttributeFormat> FORMATS = new HashMap<>();

    static {

        /*
         * INTEGER
         */

        register("minecraft:luck", AttributeFormat.INTEGER);
        register("minecraft:max_health", AttributeFormat.INTEGER);
        register("minecraft:armor_toughness", AttributeFormat.INTEGER);

        /*
         * DECIMAL
         */

        register("minecraft:attack_damage", AttributeFormat.DECIMAL);
        register("minecraft:attack_speed", AttributeFormat.DECIMAL);
        register("minecraft:armor", AttributeFormat.DECIMAL);


        register("minecraft:block_interaction_range", AttributeFormat.DECIMAL);
        register("minecraft:entity_interaction_range", AttributeFormat.DECIMAL);

        /*
         * PERCENT
         */

        register("minecraft:movement_speed", AttributeFormat.PERCENT);
        register("minecraft:block_break_speed", AttributeFormat.PERCENT);
        register("minecraft:jump_strength", AttributeFormat.PERCENT);
        register("minecraft:gravity", AttributeFormat.PERCENT);
        register("minecraft:knockback_resistance", AttributeFormat.PERCENT);

        register("legendarytiers:generic.crit_chance", AttributeFormat.PERCENT);
        register("legendarytiers:generic.crit_damage", AttributeFormat.PERCENT);
        register("legendarytiers:generic.bow_draw_speed", AttributeFormat.PERCENT);
        register("legendarytiers:generic.arrow_damage", AttributeFormat.PERCENT);

        /*
         * Mixin attributes
         */

        register("legendarytiers:durability", AttributeFormat.PERCENT);

        /*
         * SpellEngine / Spell Power (атрибуты есть только при установленном моде)
         */
        register("spell_power:fire", AttributeFormat.DECIMAL);
        register("spell_power:frost", AttributeFormat.DECIMAL);
        register("spell_power:arcane", AttributeFormat.DECIMAL);
        register("spell_power:lightning", AttributeFormat.DECIMAL);
        register("spell_power:soul", AttributeFormat.DECIMAL);
        register("spell_power:healing", AttributeFormat.DECIMAL);
        register("spell_power:haste", AttributeFormat.PERCENT);
    }

    private AttributeFormatRegistry() {
    }

    private static void register(
            String id,
            AttributeFormat format
    ) {

        FORMATS.put(
                Identifier.parse(id),
                format
        );

    }

    public static AttributeFormat get(
            Attribute attribute
    ) {

        Identifier id =
                BuiltInRegistries.ATTRIBUTE.getKey(attribute);

        return FORMATS.getOrDefault(
                id,
                AttributeFormat.DECIMAL
        );

    }

    public static AttributeFormat get(String attributeId) {

        return FORMATS.getOrDefault(
                Identifier.parse(attributeId),
                AttributeFormat.DECIMAL
        );

    }

}