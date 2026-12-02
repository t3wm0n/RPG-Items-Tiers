package com.t3wm0n.rpgit.client.tooltip.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class RarityRenderer {

    private RarityRenderer() {
    }

    public static void render(

            GuiGraphicsExtractor graphics,

            String text,

            int centerX,

            int y,

            int color

    ) {

        Font font =
                Minecraft.getInstance().font;

        int width =
                font.width(text);

        graphics.text(

                font,

                text,

                centerX - width / 2,

                y,

                color,

                false

        );

    }

}