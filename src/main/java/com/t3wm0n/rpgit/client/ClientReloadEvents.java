package com.t3wm0n.rpgit.client;

import com.t3wm0n.rpgit.LegendaryTiers;
import com.t3wm0n.rpgit.client.tooltip.render.ExternalIcons;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;

/** Сбрасывает кэш внешних иконок атрибутов при перезагрузке ресурсов (F3+T, смена ресурспака). */
@EventBusSubscriber(modid = LegendaryTiers.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientReloadEvents {

    private ClientReloadEvents() {
    }

    @SubscribeEvent
    public static void onRegister(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((net.minecraft.server.packs.resources.ResourceManagerReloadListener)
                manager -> ExternalIcons.clear());
    }
}
