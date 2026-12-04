package com.t3wm0n.rpgit.client.tooltip.render;

import com.t3wm0n.rpgit.LegendaryTiers;
import com.t3wm0n.rpgit.client.tooltip.TooltipIcons;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

public final class IconRenderer {

    private IconRenderer() {
    }


    private static final Identifier ICONS =
            Identifier.fromNamespaceAndPath(
                    LegendaryTiers.MOD_ID,
                    "textures/gui/tooltip/icons.png"
            );


    public static void draw(
            GuiGraphicsExtractor graphics,
            int x,
            int y,
            int textureX,
            int textureY
    ) {
        Gfx.blit(graphics, 
                ICONS,
                x,
                y,
                TooltipIcons.DRAW_SIZE,
                TooltipIcons.DRAW_SIZE,
                textureX,
                textureY,
                TooltipIcons.ICON_SIZE,
                TooltipIcons.ICON_SIZE,
                512,
                512
        );

    }

    public static void draw(
            GuiGraphicsExtractor graphics,
            int x,
            int y,
            int textureX,
            int textureY,
            int size
    ) {
        Gfx.blit(graphics, 
                ICONS,
                x,
                y,
                size,
                size,
                textureX,
                textureY,
                TooltipIcons.ICON_SIZE,
                TooltipIcons.ICON_SIZE,
                512,
                512
        );
    }

    public static void drawScaled(
            GuiGraphicsExtractor graphics,
            int x,
            int y,
            int u,
            int v,
            int size
    ) {
        Gfx.blit(graphics, 
                ICONS,
                x,
                y,
                size,
                size,
                u,
                v,
                16,
                16,
                256,
                256
        );
    }

    public static void drawLevelIcon(
            GuiGraphicsExtractor graphics,
            int level,
            int x,
            int y,
            int size
    ) {
        Gfx.blit(graphics, 

                TooltipIcons.levelTexture(level),
                x,
                y,
                size,
                size,
                TooltipIcons.levelU(level),
                TooltipIcons.levelV(),
                64,
                64,
                640,
                64

        );
    }
}