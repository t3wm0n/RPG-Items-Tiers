package com.t3wm0n.rpgit.client.tooltip.render;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Mth;

import static com.t3wm0n.rpgit.client.tooltip.TooltipTextures.RARITY_STONE;
import static com.t3wm0n.rpgit.client.tooltip.TooltipTextures.RARITY_STONE_GLOW;

public class StoneBackgroundRenderer {

    public static void renderGlowingStone(
            GuiGraphicsExtractor graphics,
            float x,
            float y,
            float width,
            float height,
            int themeColor // RGB цвет тира (например, 0xFF55FF)
    ) {
        // 1. Отрисовка базовой текстуры камня (Обычный рендер)
        Gfx.blit(graphics, 
                RARITY_STONE,
                (int) x, (int) y,
                0, 0,
                (int) width, (int) height,
                (int) width, (int) height
        );

        // 2. Вычисление пульсации свечения (Плавный синус от 0.5f до 1.0f)
        float time = (System.currentTimeMillis() % 1_000_000L) / 1000.0F;
        float pulse = 0.75F + Mth.sin(time * 3.0F) * 0.25F; // Скорость 3.0

        // Извлекаем R, G, B из цвета темы
        float r = ((themeColor >> 16) & 0xFF) / 255.0F;
        float g = ((themeColor >> 8) & 0xFF) / 255.0F;
        float b = (themeColor & 0xFF) / 255.0F;

        // 3. Отрисовка Glow-маски с покраской и прозрачностью
        // Включаем аддитивное смешивание для эффекта "свечения изнутри"

        // Окрашиваем маску в цвет тира + применяем пульсацию в Alpha
        Gfx.setColor(r, g, b, pulse);

        // Рисуем маску поверх камня
        Gfx.blit(graphics, 
                RARITY_STONE_GLOW,
                (int) x, (int) y,
                0, 0,
                (int) width, (int) height,
                (int) width, (int) height
        );

        // Сбрасываем цвет graphics к дефолтному (белый, альфа 1.0), чтобы не испортить рендер текста!
        Gfx.setColor(1.0F, 1.0F, 1.0F, 1.0F);
    }
}