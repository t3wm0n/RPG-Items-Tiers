package com.t3wm0n.rpgit.client.tooltip.render;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.LightCoordsUtil;

public final class RotatingItemPipRenderer extends PictureInPictureRenderer<RotatingItemPipState> {

    // 26.2: у PictureInPictureRenderer больше нет BufferSource; 26.3 (NeoForge): регистрация через Supplier
    public RotatingItemPipRenderer() {
        super();
    }

    @Override
    public Class<RotatingItemPipState> getRenderStateClass() {
        return RotatingItemPipState.class;
    }

    @Override
    protected String getTextureLabel() {
        return "legendarytiers_rotating_item";
    }

    @Override
    protected float getTranslateY(int height, int guiScale) {
        return height / 2.0F;
    }

    @Override
    protected boolean textureIsReadyToBlit(RotatingItemPipState state) {
        // Перерисовываем каждый кадр ради плавного вращения и покачивания
        return false;
    }

    @Override
    protected void renderToTexture(RotatingItemPipState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector) {
        Minecraft mc = Minecraft.getInstance();
        mc.gameRenderer.lighting().setupFor(
                state.itemState().usesBlockLight() ? Lighting.Entry.ITEMS_3D : Lighting.Entry.ITEMS_FLAT
        );

        poseStack.pushPose();
        poseStack.translate(0.0F, state.bobY() / state.scale(), 0.0F);
        // Обязательно -1.0F по Z, как в ванильном OversizedItemRenderer, чтобы не сработал backface culling
        poseStack.scale(1.0F, -1.0F, -1.0F);
        poseStack.rotateDegrees(Axis.XP, state.tiltDeg());
        poseStack.rotateDegrees(Axis.YP, state.rotationDeg());

        // 26.2+: геометрию отдаём переданному SubmitNodeCollector — сам PictureInPictureRenderer
        // выполнит отрисовку в PiP-текстуру (ручной renderAllFeatures / endBatch больше не нужен).
        state.itemState().submit(
                poseStack,
                submitNodeCollector,
                LightCoordsUtil.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY,
                0
        );
        poseStack.popPose();
    }
}