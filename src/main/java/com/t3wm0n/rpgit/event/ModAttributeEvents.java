package com.t3wm0n.rpgit.event;

import com.t3wm0n.rpgit.*;
import com.t3wm0n.rpgit.demon.DemonCurse;
import com.t3wm0n.rpgit.demon.DemonCurses;
import com.t3wm0n.rpgit.util.ExperienceUtil;
import com.t3wm0n.rpgit.util.TierHelper;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.*;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;

@EventBusSubscriber(modid = LegendaryTiers.MOD_ID)
public class ModAttributeEvents {

    @SubscribeEvent
    public static void onItemAttributeModifier(ItemAttributeModifierEvent event) {
        ItemStack stack = event.getItemStack();
        TierData tier = stack.get(ModDataComponents.TIER_DATA);
        if (tier == null) return;

        int exp = stack.getOrDefault(ModDataComponents.EXPERIENCE, 0);
        double levelMultiplier = ExperienceUtil.getMultiplier(exp);

        // Определяем группу слотов по типу предмета
        EquipmentSlotGroup slotGroup = getSlotGroupForItem(stack);

        for (ModifierEntry entry : tier.modifiers()) {
            if (entry.target().equals("durability")) {
                // Прочность хранится в компоненте MAX_DAMAGE (см. TierAssigner), здесь не добавляем
                continue;
            }
            if (entry.target().equals("curse")) {
                // Проклятие LEADEN реализовано атрибутом; остальные проклятия — в DemonCurseEvents
                DemonCurses.fromModifiers(java.util.List.of(entry)).ifPresent(info -> {
                    if (info.curse() == DemonCurse.LEADEN) {
                        event.addModifier(Attributes.MOVEMENT_SPEED,
                                new AttributeModifier(
                                        ResourceLocation.fromNamespaceAndPath(LegendaryTiers.MOD_ID, "demon_leaden" + slotGroup.getSerializedName()),
                                        -info.scaled(),
                                        AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL),
                                slotGroup);
                    }
                });
                continue;
            }
            if (entry.target().equals("attribute") && entry.attribute().isPresent()) {
                ResourceLocation attrId = ResourceLocation.parse(entry.attribute().get());

                // Фильтр block_break_speed: только для инструментов и брони
                // Теги вместо instanceof DiggerItem/ArmorItem: эти классы убраны/переработаны
                // в 1.21.2+, а теги (#minecraft:enchantable/mining и т.п.) живут во всех версиях.
                if (attrId.getPath().contains("block_break_speed") &&
                        !stack.is(ModTags.TOOL) &&
                        !stack.is(ModTags.ARMOR)) {
                    continue;
                }

                var attrHolderOpt = BuiltInRegistries.ATTRIBUTE.getHolder(attrId);
                if (attrHolderOpt.isEmpty()) continue;
                Holder<Attribute> attrHolder = attrHolderOpt.get();

                AttributeModifier.Operation op = switch (entry.operation()) {
                    case "addition" -> AttributeModifier.Operation.ADD_VALUE;
                    case "multiply_base" -> AttributeModifier.Operation.ADD_MULTIPLIED_BASE;
                    case "multiply_total" -> AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL;
                    default -> AttributeModifier.Operation.ADD_VALUE;
                };

//                double value = entry.value() > 0.0001 ?
//                        entry.value() * levelMultiplier :
//                        entry.value() +
//                        (Math.abs(entry.value()) *
//                         ((levelMultiplier - 1) * 2 + 1) -
//                                Math.abs(entry.value()));
                double value = entry.value() * levelMultiplier;

                ResourceLocation modifierId = ResourceLocation.fromNamespaceAndPath(
                        LegendaryTiers.MOD_ID,
                        "tier_mod_" + slotGroup.getSerializedName() + "_" + attrId.getPath().replace('.', '_')
                );

                event.addModifier(attrHolder,
                        new AttributeModifier(modifierId, value, op),
                        slotGroup);
            }
        }
    }

    private static EquipmentSlotGroup getSlotGroupForItem(ItemStack stack) {
        if (stack.is(ModTags.ARMOR)) {
            EquipmentSlot slot = stack.getEquipmentSlot();
            if (slot == null) {
                Equipable equipable = Equipable.get(stack);
                if (equipable != null) {
                    slot = equipable.getEquipmentSlot();
                }
            }
            return slot != null ? EquipmentSlotGroup.bySlot(slot) : EquipmentSlotGroup.ARMOR;
        } else if (stack.is(ModTags.WEAPON) || stack.is(ModTags.TOOL) || stack.is(ModTags.RANGED_WEAPON)
                || TierHelper.isMagic(stack)) {
            return EquipmentSlotGroup.MAINHAND;
        } else if (stack.is(ModTags.SHIELD)) {
            return EquipmentSlotGroup.OFFHAND;
        }
        // Для остальных предметов (например, элитры) используем ANY
        return EquipmentSlotGroup.ANY;
    }
}