package com.t3wm0n.rpgit;

import com.t3wm0n.rpgit.client.tooltip.LegendaryClientTooltipComponent;
import com.t3wm0n.rpgit.client.tooltip.LegendaryTooltipData;
import com.t3wm0n.rpgit.screen.RunicTableScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.client.event.RegisterClientTooltipComponentFactoriesEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@OnlyIn(Dist.CLIENT)
public class LegendaryTiersClient {

    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenuTypes.RUNIC_TABLE.get(), RunicTableScreen::new);
    }

    public static void registerTooltipFactories(RegisterClientTooltipComponentFactoriesEvent event) {
        event.register(
                LegendaryTooltipData.class,
                data -> new LegendaryClientTooltipComponent(data.context())
        );
    }

}