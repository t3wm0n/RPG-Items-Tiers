package com.t3wm0n.rpgit.screen;

import com.t3wm0n.rpgit.client.tooltip.render.Gfx;
import com.t3wm0n.rpgit.LegendaryTiers;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

import java.util.List;

public class RunicTableScreen extends AbstractContainerScreen<RunicTableMenu> {
    private static final Identifier TEXTURE =
            Identifier.fromNamespaceAndPath(LegendaryTiers.MOD_ID, "textures/gui/runic_table.png");

    private static final int TEXTURE_WIDTH = 256;
    private static final int TEXTURE_HEIGHT = 310;
    private static final int BUTTON_X = 195;
    private static final int BUTTON_Y = 176;
    private static final int BUTTON_X2 = 152;
    private static final int BUTTON_Y2 = 176;
    private static final int BUTTON_WIDTH = 24;
    private static final int BUTTON_HEIGHT = 20;
    private static final int BUTTON_WIDTH2 = 23;
    private static final int BUTTON_HEIGHT2 = 20;
    private static final int BUTTON_TEX_X = 195;
    private static final int BUTTON_TEX_Y = 176;
    private static final int BUTTON_TEX_X2 = 152;
    private static final int BUTTON_TEX_Y2 = 176;
    private boolean buttonHovered = false;
    private boolean buttonHovered2 = false;

    public RunicTableScreen(RunicTableMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, TEXTURE_WIDTH, TEXTURE_HEIGHT); // imageWidth/imageHeight теперь final
    }

    @Override
    protected void init() {
        super.init();
        // Прозрачная кнопка только для обработки кликов
        Button invisibleButton = Button.builder(Component.empty(), button -> {
                    if (this.minecraft != null && this.minecraft.gameMode != null) {
                        this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, 0);
                    }
                }).pos(this.leftPos + BUTTON_X, this.topPos + BUTTON_Y)
                .size(BUTTON_WIDTH, BUTTON_HEIGHT)
                .build();
        invisibleButton.setAlpha(0.0F);
        this.addRenderableWidget(invisibleButton);

        // Прозрачная кнопка реролла бонусов
        Button rerollButton = Button.builder(Component.empty(), button -> {
                    if (this.minecraft != null && this.minecraft.gameMode != null) {
                        this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, 1);
                    }
                }).pos(this.leftPos + BUTTON_X2, this.topPos + BUTTON_Y2)
                .size(BUTTON_WIDTH2, BUTTON_HEIGHT2)
                .build();
        rerollButton.setAlpha(0.0F);
        this.addRenderableWidget(rerollButton);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        // Рисуем весь фон GUI
        Gfx.blit(graphics, TEXTURE, leftPos, topPos, 0, 0, TEXTURE_WIDTH, TEXTURE_HEIGHT, TEXTURE_WIDTH, TEXTURE_HEIGHT);

        // Кнопка 1
        int btn1X = this.leftPos + BUTTON_X;
        int btn1Y = this.topPos + BUTTON_Y;
        buttonHovered = isMouseOver(mouseX, mouseY, btn1X, btn1Y, BUTTON_WIDTH, BUTTON_HEIGHT);
        renderButton(graphics, btn1X, btn1Y, BUTTON_TEX_X, BUTTON_TEX_Y, BUTTON_WIDTH, BUTTON_HEIGHT, buttonHovered);

        // Кнопка 2
        int btn2X = this.leftPos + BUTTON_X2;
        int btn2Y = this.topPos + BUTTON_Y2;
        buttonHovered2 = isMouseOver(mouseX, mouseY, btn2X, btn2Y, BUTTON_WIDTH2, BUTTON_HEIGHT2);
        renderButton(graphics, btn2X, btn2Y, BUTTON_TEX_X2, BUTTON_TEX_Y2,BUTTON_WIDTH2, BUTTON_HEIGHT2, buttonHovered2);
    }

    private void renderButton(GuiGraphicsExtractor graphics, int x, int y, int uoff, int voff, int width, int height, boolean hovered) {
        Gfx.push(graphics);
        if (hovered) {
            float scale = 1.1f;
            float cx = x + width / 2.0f;
            float cy = y + height / 2.0f;
            Gfx.translate(graphics, cx, cy);
            Gfx.scale(graphics, scale, scale);
            Gfx.translate(graphics, -cx, -cy);
        }
        Gfx.blit(graphics, TEXTURE, x, y, uoff, voff, width, height, TEXTURE_WIDTH, TEXTURE_HEIGHT);
        Gfx.pop(graphics);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        // Тултип предмета под курсором теперь выводит сам AbstractContainerScreen (в конце extractRenderState)
        super.extractRenderState(graphics, mouseX, mouseY, delta);

        // Подсказки для пустых слотов
        for (int i = 0; i < 6; i++) {
            Slot slot = this.menu.getSlot(i);
            if (!slot.hasItem()) {
                if (isHovering(slot.x, slot.y, 16, 16, mouseX, mouseY)) {
                    String tooltip = switch (i) {
                        case 0 -> Component.translatable("tooltip.legendarytiers.slot_item").getString();
                        case 1 -> Component.translatable("tooltip.legendarytiers.slot_ink").getString();
                        case 2 -> Component.translatable("tooltip.legendarytiers.slot_stencil").getString();
                        case 3 -> Component.translatable("tooltip.legendarytiers.slot_catalyst").getString();
                        case 4 -> Component.translatable("tooltip.legendarytiers.slot_item").getString();
                        case 5 -> Component.translatable("tooltip.legendarytiers.slot_ink").getString();
                        default -> "";
                    };
                    if (!tooltip.isEmpty()) {
                        graphics.setTooltipForNextFrame(font, List.of(Component.literal(tooltip).getVisualOrderText()), mouseX, mouseY);
                    }
                }
            }
        }

        // Подсказка для кнопки
        if (buttonHovered) {
            graphics.setTooltipForNextFrame(font, Component.translatable("tooltip.legendarytiers.reforge_button"), mouseX, mouseY);
        }
        if (buttonHovered2) {
            graphics.setTooltipForNextFrame(font, Component.translatable("tooltip.legendarytiers.reroll_button"), mouseX, mouseY);
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        // Пусто – скрываем названия
    }

    private boolean isMouseOver(double mouseX, double mouseY, int x, int y, int w, int h) {
        return mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + h;
    }
}