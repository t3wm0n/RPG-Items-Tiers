package com.t3wm0n.rpgit.client.tooltip.section;

import com.t3wm0n.rpgit.client.tooltip.LegendaryTooltipContext;
import com.t3wm0n.rpgit.client.tooltip.TooltipTheme;
import com.t3wm0n.rpgit.client.tooltip.render.ItemPreviewRenderer;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class ItemPreviewSection {

    public static int getHeight() {

        return ItemPreviewRenderer.DISPLAY_HEIGHT;
    }

    public static int getWidth() {

        return ItemPreviewRenderer.DISPLAY_WIDTH;
    }

    public static void render(
            GuiGraphicsExtractor graphics,
            LegendaryTooltipContext context,
            int x,
            int y,
            int width,
            int height,
            TooltipTheme theme
    ) {
        int previewX = x + width - getWidth() - 6;

        ItemPreviewRenderer.renderPreviewBox(
                graphics,
                context,
                previewX,
                y,
                height,
                theme
        );
    }
}
