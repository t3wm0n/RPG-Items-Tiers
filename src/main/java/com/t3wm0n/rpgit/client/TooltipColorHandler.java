package com.t3wm0n.rpgit.client;

/**
 * ⚠ В 26.1 событие RenderTooltipEvent.Color отсутствует (рамка/фон тултипа задаются стилем тултипа —
 * компонент TOOLTIP_STYLE и текстуры tooltip/*). Наш кастомный тултип рисует свою рамку сам, поэтому
 * обработчик отключён. Если поверх кастомного тултипа виден ванильный фон — нужен ресурс-стиль
 * (assets/legendarytiers/textures/gui/sprites/tooltip/…_background.png, пустой/прозрачный) и
 * установка TOOLTIP_STYLE в TierAssigner.applyTier.
 */
public final class TooltipColorHandler {
    private TooltipColorHandler() {
    }
}
