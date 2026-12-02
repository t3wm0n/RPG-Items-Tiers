package com.t3wm0n.rpgit.client.tooltip.render;

import com.t3wm0n.rpgit.ModDataComponents;
import com.t3wm0n.rpgit.client.tooltip.LegendaryTooltipContext;
import com.t3wm0n.rpgit.client.tooltip.TooltipTextures;
import com.t3wm0n.rpgit.client.tooltip.TooltipTheme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public final class ItemPreviewRenderer {

    private static final int FRAME_TEX_WIDTH = 256;
    private static final int FRAME_TEX_HEIGHT = 320;

    public static final int DISPLAY_HEIGHT = 120;
    public static final int DISPLAY_WIDTH = (DISPLAY_HEIGHT * FRAME_TEX_WIDTH) / FRAME_TEX_HEIGHT;

    private ItemPreviewRenderer() {}

    public static void renderPreviewBox(
            GuiGraphicsExtractor graphics,
            LegendaryTooltipContext context,
            int x,
            int y,
            int tooltipHeight,
            TooltipTheme theme
    ) {
        if (context == null || context.stack().isEmpty()) return;

        ItemStack displayStack = context.stack();
        if (context.broken()) {
            Identifier originalId = context.stack().get(ModDataComponents.ORIGINAL_ITEM_ID);
            if (originalId != null) {
                Item originalItem = BuiltInRegistries.ITEM.getValue(originalId);
                displayStack = new ItemStack(originalItem);
            }
        }

        int boxX = x;
        int boxY = y;

        int glowColor = theme.borderColor();
        float r = ((glowColor >> 16) & 0xFF) / 255.0F;
        float g = ((glowColor >> 8) & 0xFF) / 255.0F;
        float b = (glowColor & 0xFF) / 255.0F;

        float timeSec = (System.currentTimeMillis() % 1_000_000L) / 1000.0F;
        float rotationAngle = (timeSec * 50.0F) % 360.0F;

        float centerX = boxX + (DISPLAY_WIDTH / 2.0F);
        float itemY = boxY + (DISPLAY_HEIGHT * 0.45F);

        // 1. Рамка ITEM_FRAME (базовый слой — её центр с руной служит фоном окна превью)
        Gfx.setColor(r, g, b, 1.0F);
        Gfx.blit(graphics,
                TooltipTextures.ITEM_FRAME,
                boxX, boxY,
                DISPLAY_WIDTH, DISPLAY_HEIGHT,
                0.0F, 0.0F,
                FRAME_TEX_WIDTH, FRAME_TEX_HEIGHT,
                FRAME_TEX_WIDTH, FRAME_TEX_HEIGHT
        );
        Gfx.resetColor();

        // 2. Новый слой ПОВЕРХ рамки: магический круг и мягкий луч света снизу вверх
        graphics.nextStratum();

        float circleY = itemY + 30.0F;

        // 2.1 Магический круг под предметом
        Gfx.push(graphics);
        Gfx.translate(graphics, centerX, circleY);
        Gfx.scale(graphics, 1.0F, 0.26F);
        Gfx.rotateDeg(graphics, -rotationAngle * 0.7F);
        Gfx.setColor(r, g, b, 0.85F);

        int circleRadius = 32;
        int circleDiameter = circleRadius * 2;
        Gfx.blit(graphics,
                TooltipTextures.MAGIC_CIRCLE,
                -circleRadius, -circleRadius,
                circleDiameter, circleDiameter,
                0.0F, 0.0F,
                256, 256,
                256, 256
        );
        Gfx.pop(graphics);
        Gfx.resetColor();

        // 2.2 Мягкий луч света, поднимающийся из магического круга вверх
        renderLightBeam(graphics, centerX, boxY + 14.0F, circleY, 28, glowColor, timeSec);

        // 3. Вращающийся 3D-предмет (верхний слой поверх круга и луча)
        graphics.nextStratum();

        Minecraft mc = Minecraft.getInstance();
        ItemStackRenderState itemState = new ItemStackRenderState();
        mc.getItemModelResolver().updateForTopItem(
                itemState,
                displayStack,
                ItemDisplayContext.FIXED,
                mc.level,
                null,
                0
        );

        float bob = (float) Math.sin(timeSec * 2.0F) * 2.0F;
        graphics.submitPictureInPictureRenderState(new RotatingItemPipState(
                itemState,
                rotationAngle,
                12.0F,
                bob,
                boxX + 6,
                boxY + 6,
                boxX + DISPLAY_WIDTH - 6,
                boxY + DISPLAY_HEIGHT - 18,
                32.0F,
                null
        ));
    }

    private static void renderLightBeam(
            GuiGraphicsExtractor graphics,
            float centerX,
            float topY,
            float circleY,
            int halfWidth,
            int glowColor,
            float timeSec
    ) {
        int rgb = glowColor & 0x00FFFFFF;
        float pulse = 0.88F + 0.12F * (float) Math.sin(timeSec * 2.5F);
        float maxAlpha = 0x5A * pulse; // плотность свечения у основания (в центре круга)

        int centerXi = Math.round(centerX);
        int baseY = Math.round(circleY);

        for (int dx = -halfWidth; dx < halfWidth; dx += 2) {
            float normX = (dx + 1.0F) / (float) halfWidth; // от -1 до 1
            float edge = Math.max(0.0F, 1.0F - normX * normX);
            float falloff = edge * edge; // мягкое затухание к левому и правому краю

            int alpha = Math.round(maxAlpha * falloff);
            if (alpha <= 1) continue;

            int brightColor = (alpha << 24) | rgb;
            int transparentColor = rgb; // альфа 0, но тот же RGB — без грязного перехода в чёрный

            int sliceX = centerXi + dx;
            // Центр луча поднимается выше, края — ниже (мягкий конус вместо ровного прямоугольника)
            int sliceTopY = Math.round(topY + (1.0F - falloff) * 20.0F);
            // Нижняя кромка повторяет эллипс магического круга и мягко гаснет вниз
            int sliceBottomY = Math.round(circleY + 8.0F * (float) Math.sqrt(edge));

            // Основной восходящий луч: снизу (ярко) -> вверх (прозрачно)
            if (baseY > sliceTopY) {
                graphics.fillGradient(
                        sliceX, sliceTopY,
                        sliceX + 2, baseY,
                        transparentColor,
                        brightColor
                );
            }

            // Мягкое основание внутри эллипса круга, чтобы не было резкого нижнего среза
            if (sliceBottomY > baseY) {
                graphics.fillGradient(
                        sliceX, baseY,
                        sliceX + 2, sliceBottomY,
                        brightColor,
                        transparentColor
                );
            }
        }
    }
}