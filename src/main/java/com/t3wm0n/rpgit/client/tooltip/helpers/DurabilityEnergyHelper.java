package com.t3wm0n.rpgit.client.tooltip.helpers;

import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.component.TypedDataComponent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

public final class DurabilityEnergyHelper {

    private DurabilityEnergyHelper() {}

    public enum StorageType {
        ENERGY,
        FLUID,
        DURABILITY,
        NONE
    }

    public record Info(long current, long max, StorageType type, String unit) {
        public float getRatio() {
            return max <= 0 ? 0.0f : (float) ((double) current / max);
        }
    }

    public static Info getDurabilityOrEnergy(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;

        // 1. Энергия через NeoForge 26.x transfer-API (Capabilities.Energy.ITEM)
        try {
            EnergyHandler energy = ItemAccess.forStack(stack).getCapability(Capabilities.Energy.ITEM);
            if (energy != null && energy.getCapacityAsLong() > 0) {
                return new Info(energy.getAmountAsLong(), energy.getCapacityAsLong(), StorageType.ENERGY, "FE/RF");
            }
        } catch (Exception ignored) {}

        // 2. Жидкость (Capabilities.Fluid.ITEM): суммируем по всем слотам
        try {
            ResourceHandler<FluidResource> fluids = ItemAccess.forStack(stack).getCapability(Capabilities.Fluid.ITEM);
            if (fluids != null && fluids.size() > 0) {
                long cur = 0;
                long cap = 0;
                for (int i = 0; i < fluids.size(); i++) {
                    cur += fluids.getAmountAsLong(i);
                    cap += fluids.getCapacityAsLong(i, fluids.getResource(i));
                }
                if (cap > 0) {
                    return new Info(cur, cap, StorageType.FLUID, "mB");
                }
            }
        } catch (Exception ignored) {}

        // 3. Попытка #3: Проверка DataComponents & Custom NBT
        Info componentEnergy = getEnergyFromComponents(stack);
        if (componentEnergy != null) {
            return componentEnergy;
        }

        // 4. Попытка #4: Стандартная прочность Minecraft
        if (stack.isDamageableItem() || stack.getMaxDamage() > 0) {
            int maxDamage = stack.getMaxDamage();
            int currentDamage = Math.max(0, maxDamage - stack.getDamageValue());
            return new Info(currentDamage, maxDamage, StorageType.DURABILITY, "");
        }

        return null;
    }

    private static Info getEnergyFromComponents(ItemStack stack) {
        // --- Вариант А: Сканируем кастомные DataComponents предметов ---
        for (TypedDataComponent<?> component : stack.getComponents()) {
            DataComponentType<?> type = component.type();
            Identifier id = BuiltInRegistries.DATA_COMPONENT_TYPE.getKey(type);

            if (id != null && id.getNamespace().equals("oritech")) {
                Object value = component.value();
                // Если компонент от Oritech хранит числовое значение энергии
                if (value instanceof Number num) {
                    long cur = num.longValue();
                    return new Info(cur, 2_000_000L, StorageType.ENERGY, "FE/RF");
                }
            }
        }

        // --- Вариант Б: Чтение из NBT / CustomData ---
        CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
        if (customData != null && !customData.isEmpty()) {
            var tag = customData.copyTag();

            if (tag.contains("oritech:energy")) {
                long cur = tag.getLongOr("oritech:energy", 0L);
                long max = tag.contains("oritech:max_energy") ? tag.getLongOr("oritech:max_energy", 0L) : 2_000_000L;
                if (max > 0) return new Info(cur, max, StorageType.ENERGY, "FE/RF");
            }

            if (tag.contains("energy")) {
                long cur = tag.getLongOr("energy", 0L);
                long max = tag.contains("max_energy") ? tag.getLongOr("max_energy", 0L) : (tag.contains("maxEnergy") ? tag.getLongOr("maxEnergy", 0L) : 0L);
                if (max <= 0) max = 100_000L; // Дефолтный фолбэк
                return new Info(cur, max, StorageType.ENERGY, "FE/RF");
            }

            if (tag.contains("Energy")) {
                long cur = tag.getLongOr("Energy", 0L);
                long max = tag.contains("MaxEnergy") ? tag.getLongOr("MaxEnergy", 0L) : 100_000L;
                return new Info(cur, max, StorageType.ENERGY, "FE/RF");
            }
        }

        return null;
    }
}