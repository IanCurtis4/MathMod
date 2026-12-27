package com.mathmod.client.screen;

import com.mathmod.client.EffectModel;
import com.mathmod.client.screen.ProgrammerLayout.Rect;
import com.mathmod.scene.Effect;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.function.IntConsumer;
import javax.annotation.Nullable;

/**
 * The place around the player as a model, with what the spell on the Proof Desk would do there now, again and again. It turns
 * with the mouse, and its bar of time can be held.
 */
final class SpellEffectPane {
    private static final String KEY = "screen.mathmod.proof_desk.effect_model.";
    /** Ticks from the start of an effect to its end, and that its end stays. */
    private static final double EFFECT_TICKS = 70.0D;
    private static final double END_TICKS = 20.0D;
    /** Ticks between two questions, before and after the first answer. */
    private static final int SOON = 3;
    private static final int LATER = 10;
    private static final int LINE = 10;
    private static final int MOST_LINES = 3;
    private static final int BAR = 9;
    /** A pane wider than this needs only one line for its words. */
    private static final int WIDE = 250;
    private static final float LEAST_PITCH = 12.0F;
    private static final float WIDE_ZOOM = 1.4F;
    private static final float LEAST_ZOOM = 0.6F;
    private static final float MOST_ZOOM = 5.0F;
    private static final float ZOOM_STEP = 1.25F;

    private enum Held { NOTHING, MODEL, TIME }

    private final Font font;
    private final IntConsumer asks;
    private Rect area = new Rect(0, 0, 0, 0);
    @Nullable
    private EffectModel model;
    @Nullable
    private Effect effect;
    /** Which spell the questions are about. */
    private int number;
    private boolean answered;
    private boolean empty = true;
    private int age;
    private double time;
    private boolean stopped;
    private float yaw = 24.0F;
    private float pitch = 42.0F;
    /** 0 until the player chooses. */
    private float zoom;
    private Held held = Held.NOTHING;

    /** @param asks sends the question about the spell of the desk, under a number */
    SpellEffectPane(Font font, IntConsumer asks) {
        this.font = font;
        this.asks = asks;
    }

    void place(int x, int y, int width, int height) {
        area = new Rect(x, y, width, height);
    }

    /** @param none true while there is no whole formula */
    void change(boolean none) {
        number++;
        answered = false;
        empty = none;
        age = 0;
        if (none) {
            close();
        } else {
            asks.accept(number);
        }
    }

    void show(int about, Effect next) {
        if (about != number || empty) {
            return;
        }
        if (!answered && !stopped && (effect == null || effect.act() != next.act())) {
            time = 0.0D;
        }
        answered = true;
        effect = next;
        Minecraft minecraft = Minecraft.getInstance();
        if (!next.shows()) {
            closeModel();
        } else if (model == null) {
            model = new EffectModel(minecraft.level, minecraft.player, next);
        } else {
            model.show(next);
        }
    }

    void tick() {
        if (!empty && ++age % (answered ? LATER : SOON) == 0) {
            asks.accept(number);
        }
        if (model != null) {
            model.tick();
            if (!stopped && held != Held.TIME && ++time >= EFFECT_TICKS + END_TICKS) {
                time = 0.0D;
            }
        }
    }

    void close() {
        effect = null;
        closeModel();
    }

    private void closeModel() {
        if (model != null) {
            model.close();
            model = null;
        }
    }

    /** Stops at a share of the effect, for pictures of the screen. */
    void stopAt(double share) {
        stopped = true;
        time = EFFECT_TICKS * share;
    }

    /** The first point of the model with something of the effect under it. */
    double[] pointAtTarget() {
        for (int y = area.y() + 4; y < area.bottom(); y += 4) {
            for (int x = area.x() + 4; x < area.right(); x += 4) {
                if (model.at(x, y, time / EFFECT_TICKS).filter(found -> found instanceof Effect.Body body && body.counts()).isPresent()) {
                    return new double[]{x, y};
                }
            }
        }
        throw new IllegalStateException("the model shows no target");
    }

    // ---- input

    boolean contains(double x, double y) {
        return x >= area.x() && x < area.right() && y >= area.y() && y < area.bottom();
    }

    private TimeBar bar() {
        return new TimeBar(area.x() + 5, area.bottom() - 6, area.width() - 10);
    }

    boolean mouseClicked(double x, double y, int button) {
        if (model == null || button != GLFW.GLFW_MOUSE_BUTTON_LEFT || !contains(x, y)) {
            return false;
        }
        held = bar().contains(x, y) ? Held.TIME : Held.MODEL;
        if (held == Held.TIME) {
            time = EFFECT_TICKS * bar().share(x);
        }
        return true;
    }

    boolean mouseDragged(double x, double dragX, double dragY) {
        switch (held) {
            case MODEL -> {
                yaw = Mth.wrapDegrees(yaw + (float) dragX * 0.7F);
                pitch = Mth.clamp(pitch + (float) dragY * 0.7F, LEAST_PITCH, 90.0F);
            }
            case TIME -> time = EFFECT_TICKS * bar().share(x);
            case NOTHING -> {
                return false;
            }
        }
        return true;
    }

    void mouseReleased() {
        held = Held.NOTHING;
    }

    /** A wide pane has room at the sides, so it can start closer. */
    private float zoom() {
        return zoom > 0.0F ? zoom : area.width() > area.height() ? WIDE_ZOOM : 1.0F;
    }

    void zoom(int way) {
        zoom = Mth.clamp(way > 0 ? zoom() * ZOOM_STEP : zoom() / ZOOM_STEP, LEAST_ZOOM, MOST_ZOOM);
    }

    // ---- drawing

    /** @return what the pointer is on, in words, or nothing */
    List<FormattedCharSequence> render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        MathGuiTheme.panel(graphics, area.x(), area.y(), area.width(), area.height());
        if (model == null) {
            if (empty || effect != null) {
                List<FormattedCharSequence> lines = font.split(Component.translatable(empty ? KEY + "empty" : "screen.mathmod.ritual_scene.effect_none"), area.width() - 16);
                int y = area.y() + (area.height() - lines.size() * LINE) / 2;
                for (int line = 0; line < lines.size(); line++) {
                    graphics.drawCenteredString(font, lines.get(line), area.x() + area.width() / 2, y + line * LINE, MathGuiTheme.MUTED);
                }
            }
            return List.of();
        }
        double share = Math.min(1.0D, (time + (stopped || held == Held.TIME ? 0.0F : partialTick)) / EFFECT_TICKS);
        int room = area.width() > WIDE ? 1 : MOST_LINES;
        int height = area.height() - 2 - room * LINE - BAR - 2;
        boolean over = held == Held.NOTHING && contains(mouseX, mouseY) && mouseY < area.y() + 1 + height;
        Object pointed = over ? model.at(mouseX, mouseY, share).orElse(null) : null;
        model.render(graphics, area.x() + 1, area.y() + 1, area.width() - 2, height, yaw, pitch, zoom(), share, pointed, partialTick);
        List<FormattedCharSequence> words = font.split(caption(share), area.width() - 10);
        int top = area.y() + 1 + height + 2;
        for (int line = 0; line < Math.min(room, words.size()); line++) {
            graphics.drawString(font, words.get(line), area.x() + 5, top + line * LINE, MathGuiTheme.IVORY, false);
        }
        bar().render(graphics, share, effect.act().phases());
        if (pointed != null) {
            return EffectWords.about(effect, model, pointed).stream().map(Component::getVisualOrderText).toList();
        }
        return words.size() > room && contains(mouseX, mouseY) && mouseY >= top && mouseY < top + room * LINE ? words : List.of();
    }

    private Component caption(double share) {
        boolean hides = effect.act() == Effect.Act.MARK && effect.sites().isEmpty() && effect.note().isEmpty();
        return hides ? Component.translatable(KEY + "hidden." + (effect.act().phase(share) + 1)) : EffectWords.caption(effect, model, share, "cast.");
    }
}
