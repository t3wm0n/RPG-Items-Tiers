package com.t3wm0n.rpgit.client.tooltip.render;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/**
 * ЕДИНАЯ точка контакта тултип-рендереров с API рисования Minecraft.
 * <p>
 * В 1.21.1 рисование шло через GuiGraphics + глобальное состояние RenderSystem (blend, shader color).
 * В 26.x GUI «извлекает состояние» (GuiGraphicsExtractor), глобального состояния нет: цвет-оттенок
 * передаётся аргументом, пайплайн указывается явно, а матрица — 2D (Matrix3x2fStack).
 * Чтобы старый код остался почти без правок, оттенок хранится здесь ({@link #setColor}) и применяется к
 * следующим {@code blit}. При следующем изменении API (26.2/26.3) править нужно только этот файл.
 * <p>
 * ⚠ Аддитивное смешивание (SRC_ALPHA, ONE) в GUI-пайплайнах недоступно без своего RenderPipeline —
 * свечение рисуется обычным альфа-смешиванием (чуть менее ярко).
 */
public final class Gfx {

    private static int tint = 0xFFFFFFFF;

    private Gfx() {
    }

    // ------------------------------------------------------------------ цвет

    public static void setColor(float r, float g, float b, float a) {
        tint = (clamp(a) << 24) | (clamp(r) << 16) | (clamp(g) << 8) | clamp(b);
    }

    public static void resetColor() {
        tint = 0xFFFFFFFF;
    }

    private static int clamp(float v) {
        return Math.max(0, Math.min(255, Math.round(v * 255.0F)));
    }

    // ------------------------------------------------------------------ blit

    /** blit(текстура, x, y, ширина, высота, u, v, uWidth, vHeight, texW, texH) — как в 1.21.1. */
    public static void blit(GuiGraphicsExtractor g, Identifier tex, int x, int y, int w, int h,
                            float u, float v, int uWidth, int vHeight, int texW, int texH) {
        g.blit(RenderPipelines.GUI_TEXTURED, tex, x, y, u, v, w, h, uWidth, vHeight, texW, texH, tint);
    }

    /** blit(текстура, x, y, u, v, ширина, высота, texW, texH) — как в 1.21.1. */
    public static void blit(GuiGraphicsExtractor g, Identifier tex, int x, int y,
                            float u, float v, int w, int h, int texW, int texH) {
        g.blit(RenderPipelines.GUI_TEXTURED, tex, x, y, u, v, w, h, w, h, texW, texH, tint);
    }

    // ------------------------------------------------------------------ матрица (2D)

    public static void push(GuiGraphicsExtractor g) {
        g.pose().pushMatrix();
    }

    public static void pop(GuiGraphicsExtractor g) {
        g.pose().popMatrix();
    }

    public static void translate(GuiGraphicsExtractor g, float x, float y) {
        g.pose().translate(x, y);
    }

    public static void scale(GuiGraphicsExtractor g, float sx, float sy) {
        g.pose().scale(sx, sy);
    }

    /** Поворот в плоскости экрана, градусы. */
    public static void rotateDeg(GuiGraphicsExtractor g, float degrees) {
        g.pose().rotate((float) Math.toRadians(degrees));
    }
}
