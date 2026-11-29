package com.t3wm0n.rpgit.util;

import com.t3wm0n.rpgit.ModDataComponents;
import com.t3wm0n.rpgit.Rarity;
import com.t3wm0n.rpgit.TierData;
import com.t3wm0n.rpgit.TierModifierLoader;
import com.t3wm0n.rpgit.event.ModEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * ЕДИНАЯ точка выдачи и обновления тиров.
 * <p>
 * Раньше один и тот же блок "сгенерировать тир -> записать TIER_DATA -> записать EXPERIENCE"
 * был скопирован в 8 миксинах. Теперь вся логика здесь, а вызывают её события
 * ({@code TierAcquireEvents}) и глобальный лут-модификатор ({@code TierLootModifier}).
 * <p>
 * Класс намеренно не использует ничего версионно-хрупкого (кроме ItemStack/DataComponents),
 * поэтому при переходе на 26.x его почти не придётся трогать.
 */
public final class TierAssigner {

    private TierAssigner() {
    }

    /**
     * Выдаёт предмету случайный тир, если он тирируемый и у него ещё нет TIER_DATA.
     *
     * @param luckSource игрок, чья Luck влияет на редкость (может быть null)
     * @return true, если предмет был изменён
     */
    public static boolean assignIfMissing(ItemStack stack, @Nullable Player luckSource, RandomSource random) {
        // Дешёвые проверки первыми: эта функция вызывается для каждого слота инвентаря.
        if (stack.isEmpty() || stack.has(ModDataComponents.TIER_DATA)) {
            return false;
        }
        if (!TierHelper.isTierable(stack)) {
            return false;
        }

        return assignRarity(stack, Rarity.getRandomRarity(luckSource, random), random);
    }

    /**
     * Выдаёт предмету тир ЗАДАННОЙ редкости (используется лутом данжей для DEMON).
     * Для редкостей без данных у этого типа предмета (пустой список модификаторов) ничего не делает.
     */
    public static boolean assignRarity(ItemStack stack, Rarity rarity, RandomSource random) {
        if (stack.isEmpty() || stack.has(ModDataComponents.TIER_DATA) || !TierHelper.isTierable(stack)) {
            return false;
        }

        TierData data = TierModifierLoader.generate(stack, rarity, random);
        if (rarity == Rarity.DEMON && data.modifiers().isEmpty()) {
            return false;
        }

        // Порядок как в старых миксинах: generate() видит EXPERIENCE == 0 (компонента ещё нет).
        applyTier(stack, data);
        stack.set(ModDataComponents.EXPERIENCE, 0);
        return true;
    }

    /**
     * Записывает тир И сразу пересчитывает прочность.
     * Используйте вместо {@code stack.set(TIER_DATA, ...)} везде (реролл, команды и т.д.).
     * <p>
     * Раньше прочность "подсовывал" ItemMaxDamageMixin на каждый вызов getMaxDamage();
     * теперь значение просто лежит в ванильном компоненте MAX_DAMAGE.
     */
    public static void applyTier(ItemStack stack, TierData data) {
        stack.set(ModDataComponents.TIER_DATA, data);
        ModEvents.recalculateMaxDamage(stack);
    }

    /**
     * Самолечение: если у тирированного предмета MAX_DAMAGE не соответствует тиру
     * (предмет создан до удаления ItemMaxDamageMixin, изменён конфигом/датапаком и т.п.),
     * выставляет правильное значение. Ничего не делает, если всё уже верно.
     */
    public static void syncMaxDamage(ItemStack stack) {
        TierData tier = stack.get(ModDataComponents.TIER_DATA);
        if (tier == null) {
            return;
        }

        Integer base = stack.getItem().components().get(DataComponents.MAX_DAMAGE);
        if (base == null || base <= 0) {
            return;
        }

        int expected = ModEvents.calculateMaxDamage(stack, base, tier);
        Integer current = stack.get(DataComponents.MAX_DAMAGE);
        if (current == null || current != expected) {
            stack.set(DataComponents.MAX_DAMAGE, expected);
        }
    }
}
