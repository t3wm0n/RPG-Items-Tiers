package com.t3wm0n.rpgit.demon;

import com.t3wm0n.rpgit.ModDataComponents;
import com.t3wm0n.rpgit.ModifierEntry;
import com.t3wm0n.rpgit.Rarity;
import com.t3wm0n.rpgit.TierData;
import com.t3wm0n.rpgit.config.RPGITConfig;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Чтение проклятий из предметов и поиск активных проклятий у игрока. */
public final class DemonCurses {

    private static final EquipmentSlot[] WORN = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.OFFHAND
    };

    private DemonCurses() {
    }

    /** Проклятие с его сохранённой (базовой) силой. */
    public record Info(DemonCurse curse, double magnitude) {
        /** Сила с учётом множителя из конфига (прочность — как есть: это уже готовый модификатор). */
        public double scaled() {
            return curse == DemonCurse.DURABILITY ? magnitude : magnitude * strength();
        }
    }

    /** Активное проклятие на конкретном предмете игрока. */
    public record Active(DemonCurse curse, double magnitude, ItemStack stack) {
    }

    public static double strength() {
        return RPGITConfig.INSTANCE.demon.curse_strength.get();
    }

    /** Достаёт проклятие из списка модификаторов (вызывать только для предметов с редкостью DEMON). */
    public static Optional<Info> fromModifiers(List<ModifierEntry> modifiers) {
        if (modifiers == null) return Optional.empty();
        for (ModifierEntry e : modifiers) {
            if ("curse".equals(e.target()) && e.attribute().isPresent()) {
                String attr = e.attribute().get();
                if (attr.startsWith(DemonCurse.ENTRY_PREFIX)) {
                    Optional<DemonCurse> c = DemonCurse.byId(attr.substring(DemonCurse.ENTRY_PREFIX.length()));
                    if (c.isPresent()) return Optional.of(new Info(c.get(), e.value()));
                }
            }
        }
        for (ModifierEntry e : modifiers) {
            if ("durability".equals(e.target()) && e.value() < 0) {
                return Optional.of(new Info(DemonCurse.DURABILITY, e.value()));
            }
        }
        return Optional.empty();
    }

    public static Optional<Info> fromStack(ItemStack stack) {
        if (stack.isEmpty()) return Optional.empty();
        TierData tier = stack.get(ModDataComponents.TIER_DATA);
        if (tier == null || tier.rarity() != Rarity.DEMON) return Optional.empty();
        return fromModifiers(tier.modifiers());
    }

    /** Проклятие одного предмета в виде списка (0 или 1 элемент) — удобно для обработчиков событий. */
    public static List<Active> forStack(ItemStack stack) {
        Optional<Info> info = fromStack(stack);
        if (info.isEmpty() || info.get().curse() == DemonCurse.DURABILITY) return List.of();
        return List.of(new Active(info.get().curse(), info.get().scaled(), stack));
    }

    /** Проклятия предметов, надетых на игрока (броня + вторая рука), опционально и главной руки. */
    public static List<Active> worn(Player player, boolean includeMainHand) {
        List<Active> result = new ArrayList<>(2);
        if (includeMainHand) {
            result.addAll(forStack(player.getMainHandItem()));
        }
        for (EquipmentSlot slot : WORN) {
            result.addAll(forStack(player.getItemBySlot(slot)));
        }
        return result;
    }

    /** Суммарная сила проклятия данного вида у игрока (0, если нет). */
    public static double total(Player player, DemonCurse curse, boolean includeMainHand) {
        double sum = 0;
        for (Active a : worn(player, includeMainHand)) {
            if (a.curse() == curse) sum += a.magnitude();
        }
        return sum;
    }
}
