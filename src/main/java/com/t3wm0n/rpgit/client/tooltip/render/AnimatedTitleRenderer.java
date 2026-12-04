package com.t3wm0n.rpgit.client.tooltip.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class AnimatedTitleRenderer {

    private AnimatedTitleRenderer() {
    }

    public static void render(

            GuiGraphicsExtractor graphics,

            String title,

            int centerX,

            int y,

            int color

    ) {

        Font font =
                Minecraft.getInstance().font;

        float t =
                (System.currentTimeMillis() % 1200L)
                        / 1200f;

        int offset =
                (int)(Math.sin(t * Math.PI * 2.0) * 1.5);

        int width =
                font.width(title);

        graphics.text(

                font,

                title,

                centerX - width / 2,

                y + offset,

                color,

                true

        );

    }

}