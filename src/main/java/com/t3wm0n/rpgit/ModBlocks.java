package com.t3wm0n.rpgit;

import com.t3wm0n.rpgit.block.RunicTableBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(LegendaryTiers.MOD_ID);

    public static final Supplier<? extends Block> RUNIC_TABLE = BLOCKS.registerBlock("runic_table", RunicTableBlock::new,
            p -> p.strength(2.5F).sound(SoundType.WOOD).noOcclusion());
}