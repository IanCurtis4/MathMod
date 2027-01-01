package com.mathmod.client;

import com.mathmod.MathMod;
import com.mathmod.cipher.CipherLimits;
import com.mathmod.drawing.HandBonus;
import com.mathmod.manuscript.ManuscriptTitles;
import com.mathmod.tables.Balance;
import com.mathmod.tables.MagicTables;
import com.mathmod.tables.PropertyTable;
import com.mathmod.tables.RitualSwitch;
import com.mathmod.tables.TheoremTable;
import java.util.List;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/** Whoever leaves a server has the own materials, runes, properties, theorems, rituals, prices, ranges and limits of Ciphers again. A world of this game puts them back when it stops. */
@EventBusSubscriber(modid = MathMod.MOD_ID, value = Dist.CLIENT)
final class OwnMagicTables {
    private OwnMagicTables() {
    }

    @SubscribeEvent
    static void onLeave(ClientPlayerNetworkEvent.LoggingOut event) {
        ManuscriptTitles.forget();
        if (ServerLifecycleHooks.getCurrentServer() == null) {
            MagicTables.reset();
            Balance.reset();
            PropertyTable.reset();
            TheoremTable.reset();
            RitualSwitch.turnOff(List.of());
            CipherLimits.publish(CipherLimits.DEFAULT);
            HandBonus.publish(HandBonus.DEFAULT);
        }
    }
}
