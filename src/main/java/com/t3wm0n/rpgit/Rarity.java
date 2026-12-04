package com.t3wm0n.rpgit;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;

public enum Rarity {
    COMMON(ChatFormatting.AQUA, 60.0, "rarity.legendarytiers.common"),        // Обычный (голубой)
    RARE(ChatFormatting.BLUE, 29.4, "rarity.legendarytiers.rare"),          // Редкий (синий)
    EPIC(ChatFormatting.DARK_PURPLE, 8.0, "rarity.legendarytiers.epic"),   // Эпический (фиолетовый)
    LEGENDARY(ChatFormatting.GOLD, 2.0, "rarity.legendarytiers.legendary"),      // Легендарный (жёлто-золотой)
    MYTHIC(ChatFormatting.RED, 0.5, "rarity.legendarytiers.mythic"),          // Мифический (красный)
    DIVINE(ChatFormatting.WHITE, 0.1, "rarity.legendarytiers.divine"),        // Божественный (бело-радужный, цвет пока белый)
    /**
     * Проклятая редкость. НИКОГДА не выпадает в обычном броске (шанс 0), только из лута данжей
     * (см. TierLootModifier). Один максимальный бонус + одно проклятие, уровней нет.
     */
    DEMON(ChatFormatting.DARK_RED, 0.0, "rarity.legendarytiers.demon");

    public static final Codec<Rarity> CODEC = Codec.STRING.xmap(Rarity::valueOf, Rarity::name);
    public static final StreamCodec<ByteBuf, Rarity> STREAM_CODEC = ByteBufCodecs.fromCodec(CODEC);
    private final ChatFormatting color;
    private final double baseChance;
    private String translationKey = "";

    Rarity(ChatFormatting color, double baseChance, String translationKey) {
        this.color = color;
        this.baseChance = baseChance;
        this.translationKey = translationKey;
    }

    public ChatFormatting getColor() {
        return color;
    }
    public double getBaseChance() {
        return baseChance;
    }
    public String getTranslationKey() { return translationKey; }

    /** Выпадает ли редкость в обычном броске (крафт, торговля, обычный лут). DEMON — нет. */
    public boolean isRollable() {
        return this != DEMON;
    }

    /** Прокачивается ли предмет этой редкости (опыт/уровни). У DEMON уровней нет. */
    public boolean usesLevels() {
        return this != DEMON;
    }

    public Component getDisplayName() {
        return Component.translatable(translationKey).withStyle(color);
    }

    public static Rarity getRandomRarity(Player player, RandomSource random) {
        // Уровень везения (атрибут Luck, базово 0)
        float luck = player != null ? player.getLuck() : 0;

        // Базовые шансы (DEMON сюда не входит — у него chance 0 и он выпадает только из лута данжей)
        final int last = DIVINE.ordinal();
        double[] chances = new double[last + 1];
        for (int i = 0; i <= last; i++) {
            chances[i] = values()[i].baseChance;
        }

        // Везение переносит `luck * luck_bonus_percent` процентных пунктов вероятности из COMMON
        // в EPIC..DIVINE, РАСПРЕДЕЛЯЯ их пропорционально базовым шансам этих редкостей.
        // (Раньше каждому из 4 высших тиров прибавлялось одно и то же, из-за чего DIVINE (0.1%)
        // рос в разы быстрее остальных, а комментарий и код расходились: "+1%" против `luck * 0.5`.)
        double sumHigh = 0;
        for (int i = EPIC.ordinal(); i <= last; i++) sumHigh += chances[i];

        double shift = luck * com.t3wm0n.rpgit.config.RPGITConfig.INSTANCE.tiers_system.luck_bonus_percent.get();
        // не уводим COMMON ниже нуля и не отнимаем у высших больше, чем у них есть
        shift = Math.max(-sumHigh, Math.min(chances[COMMON.ordinal()], shift));

        if (sumHigh > 0 && shift != 0) {
            for (int i = EPIC.ordinal(); i <= last; i++) {
                chances[i] += shift * (chances[i] / sumHigh);
            }
            chances[COMMON.ordinal()] -= shift;
        }

        double roll = random.nextDouble() * 100.0;
        double cumulative = 0;
        for (int i = 0; i <= last; i++) {
            cumulative += chances[i];
            if (roll < cumulative) {
                return values()[i];
            }
        }
        // Из-за погрешности ничего не выбрали — COMMON
        return COMMON;
    }
}
