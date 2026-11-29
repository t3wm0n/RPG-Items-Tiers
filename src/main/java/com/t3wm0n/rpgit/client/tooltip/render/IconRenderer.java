package com.t3wm0n.rpgit.client.tooltip.render;

import com.t3wm0n.rpgit.LegendaryTiers;
import com.t3wm0n.rpgit.client.tooltip.TooltipIcons;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public final class IconRenderer {

    private IconRenderer() {
    }


    private static final ResourceLocation ICONS =
            ResourceLocation.fromNamespaceAndPath(
                    LegendaryTiers.MOD_ID,
                    "textures/gui/tooltip/icons.png"
            );


    public static void draw(
            GuiGraphics graphics,
            int x,
            int y,
            int textureX,
            int textureY
    ) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        graphics.blit(
                ICONS,
                x,
                y,
                TooltipIcons.DRAW_SIZE,
                TooltipIcons.DRAW_SIZE,
                textureX,
                textureY,
                TooltipIcons.ICON_SIZE,
                TooltipIcons.ICON_SIZE,
                512,
                512
        );
        RenderSystem.defaultBlendFunc();

    }

    public static void draw(
            GuiGraphics graphics,
            int x,
            int y,
            int textureX,
            int textureY,
            int size
    ) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        graphics.blit(
                ICONS,
                x,
                y,
                size,
                size,
                textureX,
                textureY,
                TooltipIcons.ICON_SIZE,
                TooltipIcons.ICON_SIZE,
                512,
                512
        );
        RenderSystem.defaultBlendFunc();
    }

    public static void drawScaled(
            GuiGraphics graphics,
            int x,
            int y,
            int u,
            int v,
            int size
    ) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        graphics.blit(
                ICONS,
                x,
                y,
                size,
                size,
                u,
                v,
                16,
                16,
                256,
                256
        );
        RenderSystem.defaultBlendFunc();
    }

    public static void drawLevelIcon(
            GuiGraphics graphics,
            int level,
            int x,
            int y,
            int size
    ) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        graphics.blit(

                TooltipIcons.levelTexture(level),
                x,
                y,
                size,
                size,
                TooltipIcons.levelU(level),
                TooltipIcons.levelV(),
                64,
                64,
                640,
                64

        );
        RenderSystem.disableBlend();
    }
}