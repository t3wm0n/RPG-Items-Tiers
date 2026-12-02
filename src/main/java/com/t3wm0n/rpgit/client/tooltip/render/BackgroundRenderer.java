package com.t3wm0n.rpgit.client.tooltip.render;

import com.t3wm0n.rpgit.client.tooltip.TooltipTextures;
import com.t3wm0n.rpgit.client.tooltip.TooltipTheme;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class BackgroundRenderer {

    private BackgroundRenderer() {}

    public static void render(
            GuiGraphicsExtractor graphics,
            int x,
            int y,
            int width,
            int height,
            TooltipTheme theme
    ) {


        Gfx.blit(graphics, 

                TooltipTextures.BACKGROUND,

                x,
                y,

                0,
                0,

                width,
                height,

                512,
                512

        );

        drawBackground(
                graphics,
                x,
                y,
                width,
                height,
                theme
                );


//        FrameRenderer.render(
//                graphics,
//                x,
//                y,
//                width,
//                height,
//                theme
//        );

    }


    public static void drawBackground(
            GuiGraphicsExtractor graphics,
            int x,
            int y,
            int width,
            int height,
            TooltipTheme theme
    ) {

        // 1. Отрисовка витающих частиц (МЕЖДУ ФОНОМ И РАМКОЙ)
        ParticleRenderer.renderParticles(graphics, x, y, width, height, theme);

        // 2. Отрисовка рамки
        FrameRenderer.render(graphics, x, y, width, height, theme);
    }

}