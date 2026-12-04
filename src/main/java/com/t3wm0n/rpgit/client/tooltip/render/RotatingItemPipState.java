package com.t3wm0n.rpgit.client.tooltip.render;

import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import org.jetbrains.annotations.Nullable;

public record RotatingItemPipState(
        ItemStackRenderState itemState,
        float rotationDeg,
        float tiltDeg,
        float bobY,
        int x0,
        int y0,
        int x1,
        int y1,
        float scale,
        @Nullable ScreenRectangle scissorArea,
        @Nullable ScreenRectangle bounds
) implements PictureInPictureRenderState {

    public RotatingItemPipState(
            ItemStackRenderState itemState,
            float rotationDeg,
            float tiltDeg,
            float bobY,
            int x0,
            int y0,
            int x1,
            int y1,
            float scale,
            @Nullable ScreenRectangle scissorArea
    ) {
        this(
                itemState,
                rotationDeg,
                tiltDeg,
                bobY,
                x0,
                y0,
                x1,
                y1,
                scale,
                scissorArea,
                PictureInPictureRenderState.getBounds(x0, y0, x1, y1, scissorArea)
        );
    }
}