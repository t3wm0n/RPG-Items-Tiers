package com.t3wm0n.rpgit.demon;

import net.minecraft.util.RandomSource;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/**
 * Проклятия редкости DEMON. У каждого DEMON-предмета ровно ОДНО проклятие + ОДИН максимальный бонус.
 * <p>
 * Хранение: проклятие лежит в обычном списке модификаторов тира как
 * {@code ModifierEntry(target="curse", attribute="legendarytiers:curse/<id>", operation="curse", value=magnitude)}
 * (так не меняется кодек TierData и не ломаются старые сохранения). Исключение — {@link #DURABILITY}:
 * это обычный отрицательный модификатор прочности.
 * <p>
 * Эффекты реализованы в {@code DemonCurseEvents} (и LEADEN — в {@code ModAttributeEvents}).
 * Ни одно проклятие не убивает игрока напрямую (здоровье не опускается ниже 1).
 */
public enum DemonCurse {

    /** Расход сытости: за каждое использование (на броне/щите — постоянно). magnitude = единицы истощения (4.0 = 1 сытости). */
    HUNGER_DRAIN("hunger_drain", 2.0, "weapon", "ranged", "magic", "tool", "armor", "shield"),

    /** Потеря здоровья за каждое использование. magnitude = HP (2.0 = 1 сердце). */
    BLOOD_PRICE("blood_price", 1.0, "weapon", "ranged", "magic", "tool"),

    /** Налог души: потеря очков опыта за использование (если опыта нет — платите кровью). magnitude = очки опыта. */
    SOUL_TAX("soul_tax", 3.0, "weapon", "ranged", "magic", "tool"),

    /** Разделённая боль: часть нанесённого урона получаете сами. magnitude = доля урона. */
    BACKLASH("backlash", 0.25, "weapon", "ranged", "magic"),

    /** Бесплодие: пока предмет в руке/на вас, вы не можете лечиться (любые источники). */
    NO_HEALING("no_healing", 1.0, "weapon", "ranged", "magic", "tool", "armor", "shield"),

    /** Хрупкая плоть: вы получаете больше урона. magnitude = прибавка к урону. */
    FRAGILE("fragile", 0.35, "weapon", "ranged", "magic", "tool", "armor", "shield"),

    /** Свинцовая тяжесть: меньше скорость движения. magnitude = доля. */
    LEADEN("leaden", 0.25, "weapon", "ranged", "magic", "tool", "armor", "shield"),

    /** Тление: каждое использование изнашивает предмет дополнительно. magnitude = доп. единицы прочности. */
    DECAYING("decaying", 2.0, "weapon", "ranged", "magic", "tool"),

    /** Хрупкий металл: огромный штраф к прочности (хранится как обычный модификатор "durability"). */
    DURABILITY("durability", -0.9, "weapon", "ranged", "magic", "tool", "armor", "shield");

    /** Префикс id в ModifierEntry#attribute. */
    public static final String ENTRY_PREFIX = "legendarytiers:curse/";

    private final String id;
    private final double defaultMagnitude;
    private final Set<String> types;

    DemonCurse(String id, double defaultMagnitude, String... types) {
        this.id = id;
        this.defaultMagnitude = defaultMagnitude;
        this.types = Set.of(types);
    }

    public String id() {
        return id;
    }

    public double defaultMagnitude() {
        return defaultMagnitude;
    }

    public boolean appliesTo(String itemType) {
        return types.contains(itemType);
    }

    /** Хранится ли проклятие отдельной записью "curse" (иначе — обычным модификатором прочности). */
    public boolean isStoredAsEntry() {
        return this != DURABILITY;
    }

    public String entryId() {
        return ENTRY_PREFIX + id;
    }

    public String nameKey() {
        return "curse.legendarytiers." + id;
    }

    public String descKey() {
        return "curse.legendarytiers." + id + ".desc";
    }

    /** Значение для подстановки в описание (%s). {@code scaled} — уже с учётом множителя из конфига. */
    public String display(double scaled) {
        return switch (this) {
            case HUNGER_DRAIN -> fmt(scaled / 4.0);              // единицы сытости
            case BLOOD_PRICE -> fmt(scaled / 2.0);               // сердца
            case SOUL_TAX, DECAYING -> String.valueOf(Math.round(scaled));
            case BACKLASH, FRAGILE, LEADEN -> Math.round(scaled * 100) + "%";
            case DURABILITY -> Math.round(Math.abs(scaled) * 100) + "%";
            case NO_HEALING -> "";
        };
    }

    private static String fmt(double v) {
        return String.format(Locale.ROOT, "%.1f", v);
    }

    public static Optional<DemonCurse> byId(String id) {
        for (DemonCurse c : values()) {
            if (c.id.equals(id)) return Optional.of(c);
        }
        return Optional.empty();
    }

    /** Случайное проклятие, допустимое для типа предмета (weapon/ranged/magic/tool/armor/shield). */
    public static DemonCurse roll(String itemType, RandomSource random) {
        List<DemonCurse> pool = new ArrayList<>();
        for (DemonCurse c : values()) {
            if (c.appliesTo(itemType)) pool.add(c);
        }
        if (pool.isEmpty()) return DURABILITY;
        return pool.get(random.nextInt(pool.size()));
    }
}
