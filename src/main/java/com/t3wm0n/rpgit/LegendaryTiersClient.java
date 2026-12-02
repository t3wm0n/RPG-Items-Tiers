package com.t3wm0n.rpgit;

import com.t3wm0n.rpgit.client.tooltip.LegendaryClientTooltipComponent;
import com.t3wm0n.rpgit.client.tooltip.LegendaryTooltipData;
import com.t3wm0n.rpgit.client.tooltip.render.RotatingItemPipRenderer;
import com.t3wm0n.rpgit.client.tooltip.render.RotatingItemPipState;
import com.t3wm0n.rpgit.screen.RunicTableScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientTooltipComponentFactoriesEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RegisterPictureInPictureRenderersEvent;

@EventBusSubscriber(modid = LegendaryTiers.MOD_ID, value = Dist.CLIENT)
public class LegendaryTiersClient {

    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenuTypes.RUNIC_TABLE.get(), RunicTableScreen::new);
    }

    @SubscribeEvent
    public static void registerTooltipFactories(RegisterClientTooltipComponentFactoriesEvent event) {
        event.register(
                LegendaryTooltipData.class,
                data -> new LegendaryClientTooltipComponent(data.context())
        );
    }

    @SubscribeEvent
    public static void registerPipRenderers(RegisterPictureInPictureRenderersEvent event) {
        event.register(RotatingItemPipState.class, RotatingItemPipRenderer::new);
    }

}