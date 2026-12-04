package com.t3wm0n.rpgit.client.tooltip;

import net.minecraft.world.inventory.tooltip.TooltipComponent;

public record LegendaryTooltipData(
        LegendaryTooltipContext context
) implements TooltipComponent { }