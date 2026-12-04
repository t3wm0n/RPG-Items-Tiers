package com.t3wm0n.rpgit.client.tooltip.render;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class TextRenderer {

    private TextRenderer() {
    }


    public static void draw(
            GuiGraphicsExtractor graphics,
            Font font,
            String text,
            int x,
            int y,
            int color
    ) {

        graphics.text(
                font,
                text,
                x,
                y,
                color,
                false
        );

    }


    public static void drawShadow(
            GuiGraphicsExtractor graphics,
            Font font,
            String text,
            int x,
            int y,
            int color
    ) {

        graphics.text(
                font,
                text,
                x,
                y,
                color,
                true
        );

    }


    public static void drawCentered(
            GuiGraphicsExtractor graphics,
            Font font,
            String text,
            int centerX,
            int y,
            int color
    ) {

        int width = font.width(text);

        graphics.text(
                font,
                text,
                centerX - width / 2,
                y,
                color,
                false
        );

    }


    public static void drawCenteredShadow(
            GuiGraphicsExtractor graphics,
            Font font,
            String text,
            int centerX,
            int y,
            int color
    ) {

        int width = font.width(text);

        graphics.text(
                font,
                text,
                centerX - width / 2,
                y,
                color,
                true
        );

    }

}