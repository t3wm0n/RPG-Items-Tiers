package com.t3wm0n.rpgit.compat;

import com.mojang.serialization.Codec;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * Мягкая совместимость со SpellEngine БЕЗ compile-зависимости: компонент контейнера заклинаний
 * ищется в реестре по id. Если SpellEngine не установлен — всё это не делает ничего.
 * <p>
 * Посох = предмет с компонентом {@code spell_engine:spell_container}, чьё содержимое — не ARCHERY
 * (луки SpellEngine с ARCHERY остаются в категории ranged). Всё остальное — теги/конфиг
 * ({@code legendarytiers:magic_weapon}, {@code item_types.additional_magic}).
 * <p>
 * ⚠ Структура компонента сверялась по документации, а не по исходникам: проверьте на реальном посохе
 * (команда {@code /legendary} или выдача тира) и при необходимости поправьте {@link #isArchery}.
 */
public final class SpellEngineCompat {

    private static final ResourceLocation CONTAINER_ID = ResourceLocation.fromNamespaceAndPath("spell_engine", "spell_container");

    private static volatile boolean resolved;
    private static volatile DataComponentType<?> containerType;

    private SpellEngineCompat() {
    }

    private static DataComponentType<?> container() {
        if (!resolved) {
            containerType = BuiltInRegistries.DATA_COMPONENT_TYPE.get(CONTAINER_ID); // null, если мода нет
            resolved = true;
        }
        return containerType;
    }

    /** Быстрая проверка (вызывается для каждого предмета без тира): есть ли контейнер заклинаний. */
    public static boolean isMagicStaff(ItemStack stack) {
        DataComponentType<?> type = container();
        if (type == null || !stack.has(type)) {
            return false;
        }
        return !isArchery(stack, type);
    }

    @SuppressWarnings("unchecked")
    private static boolean isArchery(ItemStack stack, DataComponentType<?> type) {
        try {
            Codec<Object> codec = (Codec<Object>) type.codec();
            Object value = stack.get((DataComponentType<Object>) type);
            if (codec == null || value == null) {
                return false;
            }
            Tag tag = codec.encodeStart(NbtOps.INSTANCE, value).result().orElse(null);
            if (tag instanceof CompoundTag compound && compound.contains("content", Tag.TAG_STRING)) {
                return "ARCHERY".equalsIgnoreCase(compound.getString("content"));
            }
        } catch (RuntimeException ignored) {
            // неожиданная структура — считаем посохом
        }
        return false;
    }
}
