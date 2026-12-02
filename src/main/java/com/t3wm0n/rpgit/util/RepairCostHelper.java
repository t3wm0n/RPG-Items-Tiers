package com.t3wm0n.rpgit.util;

import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.level.Level;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Материал и базовое количество для ремонта предмета.
 * <p>
 * 26.x: классов TieredItem/ArmorItem и перебора рецептов больше нет. Материал берётся из компонента
 * {@code REPAIRABLE} (его ставит ваниль и большинство модов), тип предмета — по тегам
 * ({@code #minecraft:swords/pickaxes/...}) и компоненту EQUIPPABLE. Кэш заполняется лениво на любой
 * стороне (клиент и выделенный сервер больше не зависят от ServerStartingEvent).
 * <p>
 * ⚠ Предметы без REPAIRABLE (раньше они определялись по самому частому ингредиенту рецепта) теперь
 * не имеют записи о ремонте — для таких модовых предметов добавьте компонент REPAIRABLE датапаком.
 */
public final class RepairCostHelper {

    private static final Map<Item, Optional<RepairEntry>> CACHE = new ConcurrentHashMap<>();

    private RepairCostHelper() {
    }

    /** Сбрасывает кэш (вызывается при старте сервера и перезагрузке данных). */
    public static void buildCache(Level level) {
        CACHE.clear();
    }

    public static Optional<RepairEntry> get(Item item) {
        return CACHE.computeIfAbsent(item, RepairCostHelper::compute);
    }

    private static Optional<RepairEntry> compute(Item item) {
        ItemStack proto = item.getDefaultInstance();
        var repairable = proto.get(DataComponents.REPAIRABLE);
        if (repairable == null) {
            return Optional.empty();
        }

        HolderSet<Item> materials = repairable.items();
        if (materials.size() == 0) {
            return Optional.empty();
        }

        ItemStack display = ItemStack.EMPTY;
        for (Holder<Item> holder : materials) {
            display = new ItemStack(holder.value());
            if (!display.isEmpty()) {
                break;
            }
        }
        if (display.isEmpty()) {
            return Optional.empty();
        }

        Ingredient ingredient = Ingredient.of(materials);
        return Optional.of(new RepairEntry(ingredient, display, baseCost(item, proto)));
    }

    private static int baseCost(Item item, ItemStack proto) {
        if (proto.is(ItemTags.SWORDS)) return 2;
        if (proto.is(ItemTags.PICKAXES) || proto.is(ItemTags.AXES)) return 3;
        if (proto.is(ItemTags.HOES)) return 2;
        if (proto.is(ItemTags.SHOVELS)) return 1;
        if (proto.is(Items.MACE)) return 2;

        Equippable equippable = proto.get(DataComponents.EQUIPPABLE);
        if (equippable != null) {
            EquipmentSlot slot = equippable.slot();
            return switch (slot) {
                case HEAD -> 5;
                case CHEST -> 8;
                case LEGS -> 7;
                case FEET -> 4;
                default -> getFallbackCost(item);
            };
        }
        return getFallbackCost(item);
    }

    public static int getFallbackCost(Item item) {
        int maxDurability = new ItemStack(item).getMaxDamage();

        if (maxDurability <= 0) return 3;
        if (maxDurability < 100) return 2;
        else if (maxDurability < 300) return 4;
        else if (maxDurability < 600) return 5;
        else if (maxDurability < 1000) return 6;
        else if (maxDurability < 2000) return 8;
        else if (maxDurability < 3000) return 12;
        else if (maxDurability < 4000) return 16;
        return 8;
    }

    /**
     * Сколько материалов нужно для ремонта ЭТОГО предмета: базовое количество из рецепта
     * + 1 за каждые N уровней (N — config repair.levels_per_extra_material, по умолчанию 10).
     * Пример: алмазная кирка (3 алмаза): ур.1 -> 3, ур.10 -> 4, ур.20 -> 5.
     *
     * @param stack сломанный предмет (или предмет с тиром): уровень берётся из его опыта
     */
    public static int getAmountFor(RepairEntry entry, ItemStack stack) {
        int exp = stack.getOrDefault(com.t3wm0n.rpgit.ModDataComponents.EXPERIENCE, 0);
        int level = com.t3wm0n.rpgit.util.ExperienceUtil.getLevel(exp);
        var cfg = com.t3wm0n.rpgit.config.RPGITConfig.INSTANCE.repair;
        int extra = level / cfg.levels_per_extra_material.get();
        return Math.min(cfg.max_materials.get(), entry.amount() + extra);
    }
}
