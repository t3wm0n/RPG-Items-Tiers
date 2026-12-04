package com.t3wm0n.rpgit.loot;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.t3wm0n.rpgit.ModItems;
import com.t3wm0n.rpgit.Rarity;
import com.t3wm0n.rpgit.util.TierAssigner;
import com.t3wm0n.rpgit.util.TierHelper;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

/**
 * Глобальный лут-модификатор (GLM) — замена LootTableFillMixin.
 * <ul>
 *   <li>выдаёт тиры тирируемым предметам из лута;</li>
 *   <li>с шансом {@code stencil_chance} добавляет случайный трафарет;</li>
 *   <li>в лут-таблицах из {@code demon_loot_tables} (данжи) тирируемый предмет с шансом
 *       {@code demon_chance} становится DEMON — это ЕДИНСТВЕННЫЙ источник DEMON-предметов.</li>
 * </ul>
 * Подключается через {@code data/neoforge/loot_modifiers/global_loot_modifiers.json},
 * параметры настраиваются в {@code data/legendarytiers/loot_modifiers/tier_loot.json}
 * (и могут переопределяться датапаками — с миксином так было нельзя).
 * <p>
 * Бонус по сравнению с миксином: используется {@code context.getRandom()}, поэтому лут с
 * фиксированным сидом (структуры, /loot, seed в сундуке) теперь детерминирован.
 */
public class TierLootModifier extends LootModifier {

    /** Лут данжей, где может выпасть DEMON. Шаблон оканчивается на '*' — совпадение по префиксу. */
    public static final List<String> DEFAULT_DEMON_TABLES = List.of(
            "minecraft:chests/simple_dungeon",
            "minecraft:chests/stronghold_*",
            "minecraft:chests/ancient_city*",
            "minecraft:chests/bastion_*",
            "minecraft:chests/end_city_treasure",
            "minecraft:chests/nether_bridge",
            "minecraft:chests/woodland_mansion",
            "minecraft:chests/trial_chambers/*",
            "minecraft:chests/jungle_temple",
            "minecraft:chests/desert_pyramid"
    );

    public static final MapCodec<TierLootModifier> CODEC = RecordCodecBuilder.mapCodec(inst ->
            codecStart(inst)
                    .and(Codec.BOOL.optionalFieldOf("containers_only", true)
                            .forGetter(m -> m.containersOnly))
                    .and(Codec.floatRange(0.0F, 1.0F).optionalFieldOf("stencil_chance", 0.05F)
                            .forGetter(m -> m.stencilChance))
                    .and(Codec.floatRange(0.0F, 1.0F).optionalFieldOf("demon_chance", 0.03F)
                            .forGetter(m -> m.demonChance))
                    .and(Codec.STRING.listOf().optionalFieldOf("demon_loot_tables", DEFAULT_DEMON_TABLES)
                            .forGetter(m -> m.demonTables))
                    .apply(inst, TierLootModifier::new));

    private final boolean containersOnly;
    private final float stencilChance;
    private final float demonChance;
    private final List<String> demonTables;

    public TierLootModifier(Optional<Holder<LootItemCondition>> condition, int priority, boolean containersOnly, float stencilChance,
                            float demonChance, List<String> demonTables) {
        super(condition, priority);
        this.containersOnly = containersOnly;
        this.stencilChance = stencilChance;
        this.demonChance = demonChance;
        this.demonTables = List.copyOf(demonTables);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> generatedLoot, LootContext context) {
        if (containersOnly && !isContainerLoot(context)) {
            return generatedLoot;
        }

        Player player = findPlayer(context);
        RandomSource random = context.getRandom();

        // DEMON выпадает ТОЛЬКО отсюда (лут данжей): в обычном броске шанс 0, крафта/торговли нет.
        boolean demonTable = demonChance > 0.0F && matchesAny(context.getQueriedLootTableId(), demonTables);

        for (ItemStack stack : generatedLoot) {
            if (demonTable && TierHelper.isTierable(stack) && random.nextFloat() < demonChance
                    && TierAssigner.assignRarity(stack, Rarity.DEMON, random)) {
                continue;
            }
            TierAssigner.assignIfMissing(stack, player, random);
        }

        if (stencilChance > 0.0F && random.nextFloat() < stencilChance) {
            generatedLoot.add(randomStencil(random));
        }

        return generatedLoot;
    }

    /**
     * Приближение старого поведения LootTable#fill: сундуки, бочки, вагонетки и т.п.
     * Мобы (DAMAGE_SOURCE), блоки (BLOCK_STATE) и рыбалка (TOOL) — не считаются.
     */
    private static boolean isContainerLoot(LootContext context) {
        if (!context.hasParameter(LootContextParams.ORIGIN)
                || context.hasParameter(LootContextParams.DAMAGE_SOURCE)
                || context.hasParameter(LootContextParams.BLOCK_STATE)
                || context.hasParameter(LootContextParams.TOOL)) {
            return false;
        }
        String path = context.getQueriedLootTableId().getPath();
        return !path.startsWith("archaeology/") && !path.startsWith("gameplay/");
    }

    private static boolean matchesAny(Identifier id, List<String> patterns) {
        String full = id.toString();
        for (String pattern : patterns) {
            if (pattern.endsWith("*")
                    ? full.startsWith(pattern.substring(0, pattern.length() - 1))
                    : full.equals(pattern)) {
                return true;
            }
        }
        return false;
    }

    private static @Nullable Player findPlayer(LootContext context) {
        if (context.getOptional(LootContextParams.THIS_ENTITY) instanceof Player p) {
            return p;
        }
        if (context.getOptional(LootContextParams.LAST_DAMAGE_PLAYER) instanceof Player p) {
            return p;
        }
        return null;
    }

    private static ItemStack randomStencil(RandomSource random) {
        return switch (random.nextInt(5)) {
            case 0 -> new ItemStack(ModItems.WEAPON_STENCIL.get());
            case 1 -> new ItemStack(ModItems.RANGED_STENCIL.get());
            case 2 -> new ItemStack(ModItems.ARMOR_STENCIL.get());
            case 3 -> new ItemStack(ModItems.TOOL_STENCIL.get());
            default -> new ItemStack(ModItems.SHIELD_STENCIL.get());
        };
    }

    @Override
    public MapCodec<? extends IGlobalLootModifier> codec() {
        return CODEC;
    }
}
