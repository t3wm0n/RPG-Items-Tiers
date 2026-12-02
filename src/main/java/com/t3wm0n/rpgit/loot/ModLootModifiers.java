package com.t3wm0n.rpgit.loot;

import com.mojang.serialization.MapCodec;
import com.t3wm0n.rpgit.LegendaryTiers;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Supplier;

public final class ModLootModifiers {

    private static final DeferredRegister<MapCodec<? extends IGlobalLootModifier>> LOOT_MODIFIERS =
            DeferredRegister.create(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, LegendaryTiers.MOD_ID);

    public static final Supplier<MapCodec<TierLootModifier>> TIER_LOOT =
            LOOT_MODIFIERS.register("tier_loot", () -> TierLootModifier.CODEC);

    private ModLootModifiers() {
    }

    public static void register(IEventBus modEventBus) {
        LOOT_MODIFIERS.register(modEventBus);
    }
}
