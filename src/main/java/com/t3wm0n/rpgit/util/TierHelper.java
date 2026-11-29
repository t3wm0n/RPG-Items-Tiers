package com.t3wm0n.rpgit.util;

import com.t3wm0n.rpgit.ModTags;
import com.t3wm0n.rpgit.config.RPGITConfig;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class TierHelper {

    // Раньше КАЖДЫЙ вызов isTierable/getItemType заново парсил строки конфига
    // (ResourceLocation.tryParse + TagKey.create на каждую запись). Теперь список
    // компилируется один раз и пересобирается только если содержимое конфига изменилось.
    private static final CachedList ADDITIONAL_TIERABLE = new CachedList();
    private static final CachedList ADDITIONAL_WEAPONS = new CachedList();
    private static final CachedList ADDITIONAL_RANGED = new CachedList();
    private static final CachedList ADDITIONAL_ARMOR = new CachedList();
    private static final CachedList ADDITIONAL_SHIELDS = new CachedList();
    private static final CachedList ADDITIONAL_MAGIC = new CachedList();
    private static final CachedList ADDITIONAL_TOOLS = new CachedList();

    /**
     * Проверяет, является ли предмет Tierable.
     * Сначала проверяет JSON-тег главного файла (ModTags.TIERABLE_ITEM),
     * а затем дополнительные записи из конфига.
     */
    public static boolean isTierable(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;

        // 1. Проверка главного JSON тега
        if (stack.is(ModTags.TIERABLE_ITEMS)) {
            return true;
        }

        // 2. Посохи (тег, конфиг или автоопределение SpellEngine) тоже тирируются
        if (isMagic(stack)) {
            return true;
        }

        // 3. Проверка дополнительных записей из конфига
        return ADDITIONAL_TIERABLE.matches(stack, RPGITConfig.INSTANCE.tiers_system.additional_tierable_items);
    }

    /**
     * Определяет тип предмета ("weapon", "ranged", "armor", "tool", "shield").
     * Сначала смотрит JSON-теги мода, затем дополнительные теги из конфига.
     */
    public static String getItemType(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return "tool";

        var types = RPGITConfig.INSTANCE.item_types;

        // Посох — приоритетнее остальных (посох может лежать и в теге оружия)
        if (isMagic(stack)) {
            return "magic";
        }

        if (stack.is(ModTags.WEAPON) || ADDITIONAL_WEAPONS.matches(stack, types.additional_weapons)) {
            return "weapon";
        }
        if (stack.is(ModTags.RANGED_WEAPON) || ADDITIONAL_RANGED.matches(stack, types.additional_ranged)) {
            return "ranged";
        }
        if (stack.is(ModTags.ARMOR) || ADDITIONAL_ARMOR.matches(stack, types.additional_armor)) {
            return "armor";
        }
        if (stack.is(ModTags.SHIELD) || ADDITIONAL_SHIELDS.matches(stack, types.additional_shields)) {
            return "shield";
        }
        if (stack.is(ModTags.TOOL) || ADDITIONAL_TOOLS.matches(stack, types.additional_tools)) {
            return "tool";
        }

        return "tool"; // Fallback
    }

    /**
     * Магический предмет (посох/жезл): тег {@code legendarytiers:magic_weapon}, список в конфиге
     * или автоопределение посохов SpellEngine (только если предмет не относится к другим категориям мода).
     */
    public static boolean isMagic(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        if (stack.is(ModTags.MAGIC_WEAPON)
                || ADDITIONAL_MAGIC.matches(stack, RPGITConfig.INSTANCE.item_types.additional_magic)) {
            return true;
        }
        return com.t3wm0n.rpgit.compat.SpellEngineCompat.isMagicStaff(stack)
                && !stack.is(ModTags.WEAPON) && !stack.is(ModTags.RANGED_WEAPON)
                && !stack.is(ModTags.TOOL) && !stack.is(ModTags.ARMOR) && !stack.is(ModTags.SHIELD);
    }

    // ------------------------------------------------------------------------------------

    private record Compiled(List<String> source, Set<ResourceLocation> items, List<TagKey<Item>> tags) {
        static final Compiled EMPTY = new Compiled(List.of(), Set.of(), List.of());
    }

    /** Скомпилированный список '#tag' / 'item_id' из конфига. Потокобезопасен (immutable + volatile). */
    private static final class CachedList {
        private volatile Compiled compiled = Compiled.EMPTY;

        boolean matches(ItemStack stack, List<? extends String> entries) {
            if (entries == null || entries.isEmpty()) return false;

            Compiled c = compiled;
            if (!c.source().equals(entries)) { // дёшево: пара строк с закэшированным hashCode
                c = compile(entries);
                compiled = c;
            }

            for (TagKey<Item> tag : c.tags()) {
                if (stack.is(tag)) return true;
            }
            return !c.items().isEmpty() && c.items().contains(BuiltInRegistries.ITEM.getKey(stack.getItem()));
        }

        private static Compiled compile(List<? extends String> entries) {
            Set<ResourceLocation> items = new HashSet<>();
            List<TagKey<Item>> tags = new ArrayList<>();

            for (String entry : entries) {
                if (entry.startsWith("#")) {
                    ResourceLocation id = ResourceLocation.tryParse(entry.substring(1));
                    if (id != null) tags.add(TagKey.create(Registries.ITEM, id));
                } else {
                    ResourceLocation id = ResourceLocation.tryParse(entry);
                    if (id != null) items.add(id);
                }
            }
            return new Compiled(List.copyOf(entries), Set.copyOf(items), List.copyOf(tags));
        }
    }
}
