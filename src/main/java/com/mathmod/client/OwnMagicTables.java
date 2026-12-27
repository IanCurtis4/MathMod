package com.mathmod.client;

import com.mathmod.MathMod;
import com.mathmod.tables.MagicTables;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/** Whoever leaves a server has the own materials and runes again. A world of this game puts them back when it stops. */
@EventBusSubscriber(modid = MathMod.MOD_ID, value = Dist.CLIENT)
final class OwnMagicTables {
    private OwnMagicTables() {
    }

    @SubscribeEvent
    static void onLeave(ClientPlayerNetworkEvent.LoggingOut event) {
        if (ServerLifecycleHooks.getCurrentServer() == null) {
            MagicTables.reset();
        }
    }
}
