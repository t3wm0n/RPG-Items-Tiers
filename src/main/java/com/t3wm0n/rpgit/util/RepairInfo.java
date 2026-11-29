package com.t3wm0n.rpgit.util;

import net.minecraft.world.item.ItemStack;

public record RepairInfo(

        boolean repairable,

        ItemStack material,

        int amount

) {
}