package com.t3wm0n.rpgit.client.tooltip.section;

import com.t3wm0n.rpgit.client.tooltip.LegendaryTooltipContext;
import com.t3wm0n.rpgit.client.tooltip.TooltipColors;
import com.t3wm0n.rpgit.client.tooltip.TooltipIcons;
import com.t3wm0n.rpgit.client.tooltip.TooltipLayout;
import com.t3wm0n.rpgit.client.tooltip.render.IconRenderer;
import com.t3wm0n.rpgit.client.tooltip.render.TextRenderer;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public final class ReforgeSection {

    private ReforgeSection() {
    }


    public static int getHeight() {
        return TooltipLayout.REFORGE_HEIGHT;
    }


    public static void render(
            GuiGraphics graphics,
            Font font,
            LegendaryTooltipContext context,
            int x,
            int y,
            int width
    ) {

        if (context == null)
            return;


        int maxAttempts = 3;

        int usedAttempts = context.reforgeAttempts();

        int remainingAttempts = Math.max(
                0,
                maxAttempts - usedAttempts
        );

        int color =
                remainingAttempts > 0
                        ? TooltipColors.TEXT_POSITIVE
                        : TooltipColors.TEXT_NEGATIVE;


        IconRenderer.draw(
                graphics,
                x + TooltipLayout.PADDING,
                y + 4,
                TooltipIcons.REFORGE_X,
                TooltipIcons.REFORGE_Y
        );


        TextRenderer.draw(
                graphics,
                font,
                Component.translatable(
                        "tooltip.legendarytiers.reforge_attempts",
                        remainingAttempts,
                        maxAttempts

                ).getString(),
                x + TooltipLayout.PADDING + TooltipIcons.DRAW_SIZE + 6,
                y + 7,
                color
        );

    }

}