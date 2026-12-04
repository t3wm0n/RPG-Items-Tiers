package com.t3wm0n.rpgit;

import com.t3wm0n.rpgit.item.BrokenItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(LegendaryTiers.MOD_ID);

    public static final Supplier<? extends Item> BROKEN_ITEM = ITEMS.registerItem("broken_item", BrokenItem::new, p -> p.stacksTo(1));

    // Блок рунного стола
    public static final Supplier<? extends Item> RUNIC_TABLE_ITEM = ITEMS.registerSimpleBlockItem("runic_table", ModBlocks.RUNIC_TABLE);

    // Чернила
    public static final Supplier<? extends Item> RUNIC_INK = ITEMS.registerItem("runic_ink", Item::new, p -> p.stacksTo(16));
    public static final Supplier<? extends Item> NETHER_INK = ITEMS.registerItem("nether_ink", Item::new, p -> p.stacksTo(16));
    public static final Supplier<? extends Item> ENDER_INK = ITEMS.registerItem("ender_ink", Item::new, p -> p.stacksTo(16));

    // Трафареты
    public static final Supplier<? extends Item> WEAPON_STENCIL = ITEMS.registerItem("weapon_stencil", Item::new, p -> p.stacksTo(3));
    public static final Supplier<? extends Item> RANGED_STENCIL = ITEMS.registerItem("ranged_stencil", Item::new, p -> p.stacksTo(3));
    public static final Supplier<? extends Item> ARMOR_STENCIL = ITEMS.registerItem("armor_stencil", Item::new, p -> p.stacksTo(3));
    public static final Supplier<? extends Item> TOOL_STENCIL = ITEMS.registerItem("tool_stencil", Item::new, p -> p.stacksTo(3));
    public static final Supplier<? extends Item> SHIELD_STENCIL = ITEMS.registerItem("shield_stencil", Item::new, p -> p.stacksTo(3));

    // Очищающий платок
    public static final Supplier<? extends Item> CLEANSING_CLOTH = ITEMS.registerItem("cleansing_cloth", Item::new, p -> p.stacksTo(1));
}