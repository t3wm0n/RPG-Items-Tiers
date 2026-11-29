package com.t3wm0n.rpgit.event;

import com.t3wm0n.rpgit.LegendaryTiers;
import com.t3wm0n.rpgit.ModDataComponents;
import com.t3wm0n.rpgit.util.TierAssigner;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Замена ВОСЬМИ миксинов (Slot, ResultSlot, MerchantResultSlot, CraftingMenu/MerchantMenu/
 * AbstractContainerMenu.quickMoveStack и т.д.).
 * <p>
 * Идея: не пытаться поймать каждый путь, которым предмет попадает к игроку (крафт, shift-клик,
 * торговля, воронки, команды, подбор с земли ...), а раз в несколько тиков проверять инвентарь
 * игрока и выдавать тир всему, что его ещё не имеет. Это и надёжнее (покрывает ВСЕ пути),
 * и совместимее с другими модами, и не зависит от внутренностей AbstractContainerMenu,
 * которые Mojang регулярно переписывает.
 * <p>
 * Стоимость: ~41 вызов {@code ItemStack#has} раз в 5 тиков на игрока — пренебрежимо.
 */
@EventBusSubscriber(modid = LegendaryTiers.MOD_ID)
public final class TierAcquireEvents {

    /** Как часто (в тиках) проверять инвентарь. 5 тиков = 0.25 с. */
    private static final int SCAN_INTERVAL_TICKS = 5;

    private TierAcquireEvents() {
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }

        // Размазываем нагрузку: у разных игроков скан приходится на разные тики.
        if ((player.tickCount + player.getId()) % SCAN_INTERVAL_TICKS != 0) {
            return;
        }

        // В креативе/наблюдателе предметы остаются "чистыми" (как и раньше: слоты творческой
        // вкладки не вызывали Slot#onTake). Тир выдаётся командой /legendary.
        if (player.isCreative() || player.isSpectator()) {
            return;
        }

        RandomSource random = player.getRandom();
        Inventory inventory = player.getInventory();

        // getContainerSize() = 36 основных + 4 брони + 1 вторая рука
        for (int i = 0, size = inventory.getContainerSize(); i < size; i++) {
            process(inventory.getItem(i), player, random);
        }

        // Предмет "на курсоре" в инвентаре в инвентарь формально не входит.
        process(player.containerMenu.getCarried(), player, random);
    }

    private static void process(ItemStack stack, ServerPlayer player, RandomSource random) {
        if (stack.isEmpty()) {
            return;
        }
        if (stack.has(ModDataComponents.TIER_DATA)) {
            TierAssigner.syncMaxDamage(stack);
        } else {
            TierAssigner.assignIfMissing(stack, player, random);
        }
    }
}
