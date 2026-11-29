package com.t3wm0n.rpgit.client.tooltip.helpers;

import com.t3wm0n.rpgit.config.RPGITConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.TypedDataComponent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.fml.ModList;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Данные для 2-й страницы тултипа (клавиша TAB): строки ванильного тултипа, которые добавили
 * другие моды (Apotheosis: сокеты, аффиксы и т.п.).
 * <p>
 * Строки собираются с флагом {@link #isCollecting()}, поэтому наш собственный обработчик тултипа
 * не дублирует в них тир/бонусы. Строки групп из {@code client.extra_info_groups} определяются
 * сравнением тултипа предмета с тултипом его копии БЕЗ компонентов этого пространства имён:
 * что исчезло — строки этого мода. Результат кэшируется (раньше пересобирался каждый кадр).
 */
public final class ModTooltipHelper {

    private static final long CACHE_MS = 250L;

    private static boolean collecting;

    private static ItemStack cachedStack = ItemStack.EMPTY;
    private static boolean cachedAdvanced;
    private static long cachedAt;
    private static List<Component> cachedLines = List.of();

    private ModTooltipHelper() {
    }

    /** true, пока мы сами вызываем getTooltipLines для страницы 2. */
    public static boolean isCollecting() {
        return collecting;
    }

    public static List<Component> getExtraTooltipLines(ItemStack stack) {
        if (stack.isEmpty()) return List.of();

        Minecraft mc = Minecraft.getInstance();
        boolean advanced = mc.options.advancedItemTooltips;
        long now = System.currentTimeMillis();
        if (now - cachedAt < CACHE_MS && advanced == cachedAdvanced
                && ItemStack.matches(stack, cachedStack)) {
            return cachedLines;
        }

        List<Component> lines;
        try {
            lines = build(stack, mc, advanced);
        } catch (RuntimeException e) {
            lines = List.of(); // чужой мод сломал тултип — страница 2 просто пустая
        }
        cachedStack = stack.copy();
        cachedAdvanced = advanced;
        cachedAt = now;
        cachedLines = lines;
        return lines;
    }

    private static List<Component> build(ItemStack stack, Minecraft mc, boolean advanced) {
        List<Component> all = collect(stack, mc, advanced);
        // 0-я строка — название предмета
        if (all.size() <= 1) return List.of();
        List<Component> body = new ArrayList<>(all.subList(1, all.size()));
        body.removeIf(c -> c.getString().trim().isEmpty());
        if (body.isEmpty()) return List.of();

        List<Component> result = new ArrayList<>();
        Set<String> groups = new LinkedHashSet<>(RPGITConfig.INSTANCE.client.extra_info_groups);

        // Какие пространства имён реально есть среди компонентов предмета
        Map<String, List<Component>> grouped = new LinkedHashMap<>();
        List<Component> rest = new ArrayList<>(body);
        for (String ns : groups) {
            if (!ModList.get().isLoaded(ns) || !hasComponentOf(stack, ns)) continue;

            ItemStack without = stack.copy();
            for (TypedDataComponent<?> c : stack.getComponents()) {
                if (ns.equals(BuiltInRegistries.DATA_COMPONENT_TYPE.getKey(c.type()).getNamespace())) {
                    without.remove(c.type());
                }
            }
            List<Component> base = collect(without, mc, advanced);
            Map<String, Integer> counts = new HashMap<>();
            for (Component c : base) counts.merge(c.getString(), 1, Integer::sum);

            List<Component> mine = new ArrayList<>();
            List<Component> left = new ArrayList<>();
            for (Component c : rest) {
                Integer n = counts.get(c.getString());
                if (n != null && n > 0) {
                    counts.put(c.getString(), n - 1);
                    left.add(c);
                } else {
                    mine.add(c);
                }
            }
            if (!mine.isEmpty()) {
                grouped.put(ns, mine);
                rest = left;
            }
        }

        for (var e : grouped.entrySet()) {
            result.add(Component.literal("» " + modName(e.getKey())).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            result.addAll(e.getValue());
        }
        if (!rest.isEmpty()) {
            if (!grouped.isEmpty()) {
                result.add(Component.translatable("tooltip.legendarytiers.extrainfo.other")
                        .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            }
            result.addAll(rest);
        }
        return List.copyOf(result);
    }

    private static boolean hasComponentOf(ItemStack stack, String ns) {
        for (TypedDataComponent<?> c : stack.getComponents()) {
            var key = BuiltInRegistries.DATA_COMPONENT_TYPE.getKey(c.type());
            if (key != null && ns.equals(key.getNamespace())) return true;
        }
        return false;
    }

    private static String modName(String modId) {
        return ModList.get().getModContainerById(modId)
                .map(c -> c.getModInfo().getDisplayName()).orElse(modId);
    }

    private static List<Component> collect(ItemStack stack, Minecraft mc, boolean advanced) {
        Player player = mc.player;
        Item.TooltipContext ctx = mc.level != null ? Item.TooltipContext.of(mc.level) : Item.TooltipContext.EMPTY;
        TooltipFlag flag = advanced ? TooltipFlag.Default.ADVANCED : TooltipFlag.Default.NORMAL;
        collecting = true;
        try {
            return stack.getTooltipLines(ctx, player, flag);
        } finally {
            collecting = false;
        }
    }
}
