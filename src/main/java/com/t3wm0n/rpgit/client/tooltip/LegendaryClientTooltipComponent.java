package com.t3wm0n.rpgit.client.tooltip;

import com.mojang.blaze3d.platform.InputConstants;
import com.t3wm0n.rpgit.client.KeyState;
import com.t3wm0n.rpgit.client.tooltip.helpers.ModTooltipHelper;
import com.t3wm0n.rpgit.client.tooltip.section.AttributeSection;
import com.t3wm0n.rpgit.client.tooltip.section.ExtraInfoSection;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.lwjgl.glfw.GLFW;

import java.util.List;

public final class LegendaryClientTooltipComponent implements ClientTooltipComponent {

    private final LegendaryTooltipContext context;

    public LegendaryClientTooltipComponent(LegendaryTooltipContext context) {
        this.context = context;
    }

    public LegendaryTooltipContext getContext() {
        return context;
    }

    @Override
    public int getWidth(Font font) {
        return context.tooltipWidth();
    }

    @Override
    public int getHeight(Font font) {

        if (InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), GLFW.GLFW_KEY_TAB)) {
            List<Component> extraLines = ModTooltipHelper.getExtraTooltipLines(context.stack());
            if (!extraLines.isEmpty()) {
                int extraHeight = ExtraInfoSection.getHeight(font, extraLines, context.tooltipWidth());
                return Math.max(1, TooltipLayout.calculatePage2Height(extraHeight) - TooltipLayout.PADDING * 2);
            }
        }
        int attributeCount = AttributeSection.visibleCount(context);

        int enchantmentCount =
                context.stack()
                        .getOrDefault(
                                DataComponents.ENCHANTMENTS,
                                ItemEnchantments.EMPTY
                        )
                        .size();

        return TooltipLayout.calculateHeight(
                enchantmentCount,
                attributeCount,
                context.broken(),
                true,
                true,
                !KeyState.shift(),
                !KeyState.control()
        );
    }

    @Override
    public void extractImage(
            Font font,
            int x,
            int y,
            int width,
            int height,
            GuiGraphicsExtractor graphics
    ) {

        LegendaryTooltipRenderer.render(
                graphics,
                font,
                context,
                x,
                y
        );

    }

    @Override
    public void extractText(GuiGraphicsExtractor graphics, Font font, int x, int y) {
        // весь рендер — в extractImage
    }

}
