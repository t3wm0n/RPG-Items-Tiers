package com.t3wm0n.rpgit.client.tooltip.section;

import com.t3wm0n.rpgit.client.tooltip.LegendaryTooltipContext;
import com.t3wm0n.rpgit.client.tooltip.TooltipLayout;
import com.t3wm0n.rpgit.client.tooltip.TooltipTheme;
import com.t3wm0n.rpgit.client.tooltip.TooltipThemes;
import com.t3wm0n.rpgit.client.tooltip.render.IconRenderer;
import com.t3wm0n.rpgit.client.tooltip.render.ProgressBarRenderer;
import com.t3wm0n.rpgit.client.tooltip.render.TextRenderer;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public final class ExperienceSection {

    private ExperienceSection() {
    }

    public static int getHeight() {
        return 30;
    }

    private static void renderCurse(Font font, GuiGraphics graphics, LegendaryTooltipContext context,
                                    int x, int y, int width) {
        var info = com.t3wm0n.rpgit.demon.DemonCurses.fromModifiers(context.modifiers());
        if (info.isEmpty()) {
            return;
        }
        var curse = info.get().curse();
        int textX = x + TooltipLayout.PADDING;
        int maxWidth = width - TooltipLayout.PADDING * 2;

        String title = net.minecraft.network.chat.Component.translatable(curse.nameKey()).getString();
        String desc = net.minecraft.network.chat.Component
                .translatable(curse.descKey(), curse.display(info.get().scaled())).getString();

        // Секция фиксированной высоты 30px: заголовок + до 2 строк описания (с переносом по словам)
        TextRenderer.drawShadow(graphics, font, "☠ " + title, textX, y + 1, 0xFFFF3030);

        var lines = font.split(net.minecraft.network.chat.Component.literal(desc), maxWidth);
        int lineY = y + 1 + font.lineHeight + 1;
        for (int i = 0; i < Math.min(2, lines.size()); i++) {
            graphics.drawString(font, lines.get(i), textX, lineY, 0xFFE08080, false);
            lineY += font.lineHeight;
        }
    }

    public static void render(
            GuiGraphics graphics,
            Font font,
            LegendaryTooltipContext context,
            int x,
            int y,
            int width
    ) {

        // У DEMON нет уровней — вместо полосы опыта показываем проклятие
        if (context.rarity() == com.t3wm0n.rpgit.Rarity.DEMON) {
            renderCurse(font, graphics, context, x, y, width);
            return;
        }

        IconRenderer.drawLevelIcon(
                graphics,
                context.level(),
                x + TooltipLayout.PADDING,
                y,
                32
        );

        int barX =
                x
                        + TooltipLayout.PADDING
                        + 31;
        int barY = y + 8;

        int barWidth =
                width
                        - 34
                        - TooltipLayout.PADDING * 2;

        float progress =
                context.experienceToNextLevel() <= 0
                        ? 1f
                        : (float) context.experienceCurrentLevel()
                          / context.experienceToNextLevel();

        TooltipTheme theme =
                TooltipThemes.get(context.rarity());

        ProgressBarRenderer.draw(
                graphics,
                barX,
                barY,
                barWidth,
                14,
                progress,
                theme
        );

        String text =
                context.experienceCurrentLevel()
                        + " / "
                        + context.experienceToNextLevel()
                        + " XP";

        int textWidth = font.width(text);

        TextRenderer.drawShadow(
                graphics,
                font,
                text,
                barX + (barWidth - textWidth) / 2,
                barY + 3,
                0xFFFFFFFF
        );

    }

}