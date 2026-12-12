package com.t3wm0n.rpgit;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import com.t3wm0n.rpgit.demon.DemonCurse;
import com.t3wm0n.rpgit.util.ExperienceUtil;
import com.t3wm0n.rpgit.util.TierHelper;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public class TierModifierLoader {

    private static final Logger LOGGER = LogUtils.getLogger();

    // Структура для хранения данных о редкости (кэшируется один раз при старте)
    private record RarityModifierData(
            int minAttrs,
            int maxAttrs,
            List<AttributeDef> attributes,
            int totalWeight
    ) {}

    private record AttributeDef(String id, int weight, double min, double max, String operation) {
        // Автоматически определяем, является ли оператор добавлением абсолютного значения (ADD_VALUE / addition)
        public boolean isInt() {
            return id.contains("armor") || id.contains("health") || id.contains("luck") || id.contains("toughness");
        }

        /**
         * Атрибут может не существовать (например, spell_power:* без SpellEngine/SpellPower) —
         * такие записи просто не участвуют в генерации. Так один JSON работает и с модом, и без него.
         */
        public boolean isAvailable() {
            if ("durability".equals(id)) return true;
            ResourceLocation rl = ResourceLocation.tryParse(id);
            return rl != null && BuiltInRegistries.ATTRIBUTE.containsKey(rl);
        }
    }

    // Кэш: Тип предмета (weapon, armor, magic...) -> Редкость -> Данные модификаторов
    private static final Map<String, Map<Rarity, RarityModifierData>> attributeCache = new HashMap<>();
    private static boolean loaded = false;

    public static void loadBuiltin() {
        if (loaded) return;
        loadForType("weapon", "data/legendarytiers/tier_modifiers/weapon_modifiers.json");
        loadForType("ranged", "data/legendarytiers/tier_modifiers/ranged_modifiers.json");
        loadForType("armor", "data/legendarytiers/tier_modifiers/armor_modifiers.json");
        loadForType("tool", "data/legendarytiers/tier_modifiers/tool_modifiers.json");
        loadForType("shield", "data/legendarytiers/tier_modifiers/shield_modifiers.json");
        loadForType("magic", "data/legendarytiers/tier_modifiers/magic_modifiers.json");
        loaded = true;
    }

    private static void loadForType(String type, String resourcePath) {
        try (InputStream stream = TierModifierLoader.class.getClassLoader().getResourceAsStream(resourcePath)) {
            if (stream == null) {
                LOGGER.warn("Tier modifiers file not found: {}", resourcePath);
                return;
            }
            JsonObject json = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
            Map<Rarity, RarityModifierData> rarityMap = new EnumMap<>(Rarity.class);

            for (Rarity rarity : Rarity.values()) {
                String key = rarity.name().toLowerCase();
                if (json.has(key)) {
                    JsonObject rarityObj = json.getAsJsonObject(key);
                    int minAttrs = rarityObj.has("min_attrs") ? rarityObj.get("min_attrs").getAsInt() : 1;
                    int maxAttrs = rarityObj.has("max_attrs") ? rarityObj.get("max_attrs").getAsInt() : 1;

                    JsonArray attrs = rarityObj.getAsJsonArray("attributes");
                    List<AttributeDef> list = new ArrayList<>();
                    int totalWeight = 0;

                    for (JsonElement elem : attrs) {
                        JsonObject attrObj = elem.getAsJsonObject();
                        String id = attrObj.get("id").getAsString();
                        int weight = attrObj.get("weight").getAsInt();
                        double min = attrObj.get("min").getAsDouble();
                        double max = attrObj.get("max").getAsDouble();
                        String operation = attrObj.get("operation").getAsString();

                        list.add(new AttributeDef(id, weight, min, max, operation));
                        totalWeight += weight;
                    }

                    rarityMap.put(rarity, new RarityModifierData(minAttrs, maxAttrs, list, totalWeight));
                }
            }
            attributeCache.put(type, rarityMap);
        } catch (Exception e) {
            LOGGER.error("Failed to load tier modifiers for type '{}' from {}", type, resourcePath, e);
        }
    }

    /** Записи пула, чьи атрибуты реально существуют в игре. */
    private static List<AttributeDef> availablePool(RarityModifierData data) {
        List<AttributeDef> list = new ArrayList<>(data.attributes().size());
        for (AttributeDef def : data.attributes()) {
            if (def.isAvailable()) {
                list.add(def);
            } else {
                LOGGER.debug("Skipping unavailable attribute '{}' in tier modifiers", def.id());
            }
        }
        return list;
    }

    /**
     * Генерирует TierData для предмета с учётом его типа, редкости и уровня.
     */
    public static TierData generate(ItemStack stack, Rarity rarity, RandomSource random) {
        loadBuiltin(); // Загружаем ресурсы при первом вызове

        String type = TierHelper.getItemType(stack);
        Map<Rarity, RarityModifierData> rarityMap = attributeCache.get(type);
        if (rarityMap == null) {
            return new TierData(rarity, List.of(), -1f);
        }

        RarityModifierData rarityData = rarityMap.get(rarity);
        if (rarityData == null || rarityData.attributes().isEmpty()) {
            return new TierData(rarity, List.of(), -1f);
        }

        List<AttributeDef> pool = availablePool(rarityData);
        if (pool.isEmpty()) {
            return new TierData(rarity, List.of(), -1f);
        }

        if (rarity == Rarity.DEMON) {
            return generateDemon(type, pool, random);
        }

        int minAttrs = rarityData.minAttrs();
        int maxAttrs = rarityData.maxAttrs();
        int count = minAttrs == maxAttrs ? minAttrs : minAttrs + random.nextInt(maxAttrs - minAttrs + 1);

        int exp = stack.getOrDefault(ModDataComponents.EXPERIENCE, 0);

        List<ModifierEntry> modifiers = new ArrayList<>();
        float totalQuality = 0;

        List<AttributeDef> availablePool = new ArrayList<>(pool);
        Set<String> usedIds = new HashSet<>();

        while (modifiers.size() < count && !availablePool.isEmpty()) {
            AttributeDef def = getRandomAttributeByWeight(availablePool, random);
            if (def == null) break;

            availablePool.remove(def);

            if (usedIds.add(def.id())) {
                double min = def.min();
                double max = def.max();

                // 1. Выбиваем БАЗОВОЕ значение строго в диапазоне из JSON [min, max]
                double baseValue = min == max ? min : min + random.nextDouble() * (max - min);

                boolean isGravity = isGravityAttribute(def.id());

                // 2. Рассчитываем итоговое значение с учётом уровня предмета (+1% к значению за уровень)
                double levelMultiplier = ExperienceUtil.getMultiplier(exp);
                double value = formatValue(def, baseValue); //* levelMultiplier);

                if (max < 0 && value > 0) {
                    value = -value;
                }

                if (value == 0.0) {
                    continue;
                }

                modifiers.add(toEntry(def, value));

                // 4. Качество рассчитывается относительно исходного барьера из JSON
                double range = max - min;
                double normalized;
                if (range <= 0) {
                    normalized = 1.0;
                } else if (isGravity) {
                    normalized = (max - baseValue) / range; // Инвертированное качество
                } else {
                    normalized = (baseValue - min) / range;
                }
                totalQuality += (float) Math.clamp(normalized, 0.0, 1.0);
            }
        }

        // Фолбэк, если ничего не выбилось
        if (modifiers.isEmpty()) {
            AttributeDef def = pool.get(0);
            double value = def.min() == 0.0 ? 0.01 : def.min();
            if (def.isInt()) {
                value = Math.round(value);
            } else {
                value = Math.round(value * 100.0) / 100.0;
            }

            modifiers.add(toEntry(def, value));
            totalQuality = 0;
        }

        float avgQuality = modifiers.isEmpty() ? 0.5f : totalQuality / modifiers.size();
        float quantityFactor = maxAttrs <= 0 ? 1.0f : (float) modifiers.size() / maxAttrs;
        float finalQuality = avgQuality * quantityFactor;

        return new TierData(rarity, modifiers, finalQuality);
    }

    /**
     * DEMON: ровно один МАКСИМАЛЬНЫЙ бонус (крайнее значение диапазона из JSON, без уровней)
     * и одно проклятие, допустимое для типа предмета. Качество всегда максимальное.
     */
    private static TierData generateDemon(String type, List<AttributeDef> pool, RandomSource random) {
        DemonCurse curse = DemonCurse.roll(type, random);

        List<AttributeDef> boons = new ArrayList<>(pool);
        if (curse == DemonCurse.DURABILITY) {
            // бонус к прочности вместе со штрафом к прочности — бессмыслица
            boons.removeIf(d -> "durability".equals(d.id()));
        }

        List<ModifierEntry> modifiers = new ArrayList<>(2);

        AttributeDef boon = getRandomAttributeByWeight(boons, random);
        if (boon != null) {
            // «Максимальный» = крайнее по модулю значение диапазона
            double extreme = Math.abs(boon.max()) >= Math.abs(boon.min()) ? boon.max() : boon.min();
            modifiers.add(toEntry(boon, formatValue(boon, extreme)));
        }

        if (curse == DemonCurse.DURABILITY) {
            modifiers.add(new ModifierEntry("durability", Optional.empty(), "multiply_total", curse.defaultMagnitude()));
        } else {
            modifiers.add(new ModifierEntry("curse", Optional.of(curse.entryId()), "curse", curse.defaultMagnitude()));
        }

        return new TierData(Rarity.DEMON, modifiers, 1.0f);
    }

    private static ModifierEntry toEntry(AttributeDef def, double value) {
        boolean durability = "durability".equals(def.id());
        return new ModifierEntry(
                durability ? "durability" : "attribute",
                durability ? Optional.empty() : Optional.of(def.id()),
                def.operation(),
                value
        );
    }

    private static double formatValue(AttributeDef def, double value) {
        if (def.isInt()) {
            return Math.round(value);
        }
        double precision = isGravityAttribute(def.id()) ? 10000.0 : 100.0;
        return Math.round(value * precision) / precision;
    }

    /**
     * Быстрый и экономный алгоритм взвешенного случайного выбора
     */
    private static AttributeDef getRandomAttributeByWeight(List<AttributeDef> pool, RandomSource random) {
        int totalWeight = 0;
        for (AttributeDef def : pool) {
            totalWeight += def.weight();
        }

        if (totalWeight <= 0) return null;

        int randomWeight = random.nextInt(totalWeight);
        int currentWeight = 0;

        for (AttributeDef def : pool) {
            currentWeight += def.weight();
            if (randomWeight < currentWeight) {
                return def;
            }
        }

        return pool.get(0);
    }

    private static boolean isGravityAttribute(String attributeId) {
        if (attributeId == null) return false;
        return attributeId.equals("generic.gravity")
                || attributeId.equals("minecraft:generic.gravity")
                || attributeId.endsWith(":gravity");
    }
}
