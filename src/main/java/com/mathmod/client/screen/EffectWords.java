package com.mathmod.client.screen;

import com.mathmod.client.EffectModel;
import com.mathmod.errand.NetworkWords;
import com.mathmod.scene.Effect;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** What a screen says about the effect that its model shows. */
final class EffectWords {
    private static final String KEY = "screen.mathmod.ritual_scene.effect.";
    private static final double LEAST = 0.1D;

    private EffectWords() {
    }

    /** @param kind where the magic comes from, with a point at its end, or nothing for an Anchor */
    static Component caption(Effect now, EffectModel model, double share, String kind) {
        int phase = now.act().phase(share);
        return now.note().filter(note -> phase == 0 || now.act() != Effect.Act.STORE).map(note -> text("not_now", note))
                .orElseGet(() -> phase == 0 && model.cut() ? text("cut", EffectModel.MOST_REACH, Math.round(now.until()))
                        : text(kind + now.act().name().toLowerCase(Locale.ROOT) + "." + (phase + 1), now.sites().size()));
    }

    /** What a creature or a block has to do with the magic. */
    static List<Component> about(Effect now, EffectModel model, Object lit) {
        if (lit instanceof Effect.Site site) {
            return List.of(Minecraft.getInstance().level.getBlockState(site.pos()).getBlock().getName(), text(!site.store() ? "site.target" : now.act() == Effect.Act.TURN ? "site.bench" : "site.store"));
        }
        Effect.Body body = (Effect.Body) lit;
        Entity entity = model.entity(body);
        List<Component> lines = new ArrayList<>(List.of(entity == null ? Component.empty() : entity.getDisplayName()));
        if (!body.counts()) {
            lines.add(text("why." + body.why().name().toLowerCase(Locale.ROOT)));
        }
        model.flight(body).ifPresent(flight -> {
            if (flight[0] >= LEAST || flight[1] < LEAST) {
                lines.add(text("flight", blocks(flight[0])));
            }
            if (flight[1] >= LEAST) {
                lines.add(text("rise", blocks(flight[1])));
            }
        });
        body.states().forEach(state -> lines.add(text("gets", NetworkWords.matter(state))));
        return lines;
    }

    private static Component text(String name, Object... arguments) {
        return Component.translatable(KEY + name, arguments);
    }

    /** With the comma or the point of the chosen language. */
    private static String blocks(double distance) {
        return String.format(Locale.forLanguageTag(Minecraft.getInstance().getLanguageManager().getSelected().replace('_', '-')), "%.1f", distance);
    }
}
