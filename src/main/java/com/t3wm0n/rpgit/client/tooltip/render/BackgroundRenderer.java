package com.t3wm0n.rpgit.client.tooltip.render;

import com.t3wm0n.rpgit.client.tooltip.TooltipTextures;
import com.t3wm0n.rpgit.client.tooltip.TooltipTheme;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public final class BackgroundRenderer {

    private BackgroundRenderer() {}

    public static void render(
            GuiGraphics graphics,
            int x,
            int y,
            int width,
            int height,
            TooltipTheme theme
    ) {

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();

        graphics.blit(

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

        RenderSystem.disableBlend();

        FrameRenderer.render(
                graphics,
                x,
                y,
                width,
                height,
                theme
        );

    }


    public static void drawBackground(
            GuiGraphics graphics,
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