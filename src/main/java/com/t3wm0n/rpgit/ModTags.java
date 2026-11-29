package com.t3wm0n.rpgit;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

public class ModTags {
    public static final TagKey<Item> WEAPON = createItemTag("weapon");
    public static final TagKey<Item> RANGED_WEAPON = createItemTag("ranged_weapon");
    public static final TagKey<Item> ARMOR = createItemTag("armor");
    public static final TagKey<Item> TOOL = createItemTag("tool");
    public static final TagKey<Item> SHIELD = createItemTag("shield");
    /** Посохи/жезлы. Посохи SpellEngine определяются автоматически (см. SpellEngineCompat), тег — для остального. */
    public static final TagKey<Item> MAGIC_WEAPON = createItemTag("magic_weapon");

    private static TagKey<Item> createItemTag(String name) {
        return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(LegendaryTiers.MOD_ID, name));
    }
    public static final TagKey<Item> TIERABLE_ITEMS = TagKey.create(Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath(LegendaryTiers.MOD_ID, "tierable_items"));
}
