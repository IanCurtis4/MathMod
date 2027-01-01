package com.mathmod.ritual;

import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.dimension.DimensionConstantsServices;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.CircleReading;
import com.mathmod.drawing.Outline;
import com.mathmod.drawing.Phrase;
import com.mathmod.drawing.Sign;
import com.mathmod.figure.AnchorCircle;
import com.mathmod.great.Roll;
import com.mathmod.program.CirclePayment;
import com.mathmod.program.ProgramExecutionPolicy;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.program.ProgramExecutor;
import com.mathmod.program.ProgramMessageComponents;
import com.mathmod.solid.Itself;
import com.mathmod.structure.StructureScan;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import com.mathmod.tables.TurnedOffRunes;
import com.mathmod.tables.Ranges;
import com.mathmod.tables.RitualSwitch;
import java.util.function.Predicate;

/**
 * What an Anchor remembers about the Altar of Correspondence around it. A lit altar keeps the states of its circle on
 * everyone in its area, and each payment lasts a while. That time only runs while the altar serves someone.
 */
public final class CorrespondenceRitual {
    /** Ticks between two beats. */
    public static final int BEAT = 20;
    /** Beats between two looks at the structure, and between two tries to pay. */
    private static final int LOOK_BEATS = 5;
    private static final int MINUTE = 60 * 20;
    private static final int RING_POINTS = 72;
    private static final String KEY = Ritual.CORRESPONDENCE.key();
    private static final String LIT_TAG = "lit";
    private static final String FREE_TAG = "free";
    private static final String PAID_TAG = "paid";
    private static final String BROKEN_TAG = "broken";
    private static final String UNPAID_TAG = "unpaid";
    private static final String AUTOMATIC_TAG = "automatic";

    private boolean lit;
    /** Lit by a player in creative mode, who never pays. */
    private boolean free;
    /** Lit without a hand, so the server says whom it may serve. */
    private boolean automatic;
    /** Ticks that are paid for and not used. They belong to the circle, and stay when the altar goes out. */
    private int paid;
    /** True when the altar went out by itself, because something of it was taken. */
    private boolean broken;
    /** True while the altar waits for a payment that it could not make. */
    private boolean unpaid;
    /** The server turned the ritual or one of its runes off. Not saved. */
    private boolean off;

    // Not saved.
    private int beats;
    private List<BlockPos> witnesses = List.of();
    /** How many creatures each part of the circle found on the last beat. */
    private List<Integer> found = List.of();
    private final KeptStates states = new KeptStates();

    public boolean lit() {
        return lit;
    }

    /** True while the altar is at work, or would be if somebody came. */
    public boolean shines() {
        return lit && !unpaid && !off;
    }

    public boolean free() {
        return free;
    }

    /** How many creatures this part of the circle found on the last beat. @param phrase counted from 0 */
    int served(int phrase) {
        return phrase < found.size() ? found.get(phrase) : 0;
    }

    /** Ticks that are paid for and not used. */
    public int paid() {
        return paid;
    }

    /** Lights the altar, or says why not. A refusal costs nothing. */
    public ProgramExecutionResult light(ServerLevel level, BlockPos anchor, KeptCircle circle, RitualAltar altar, @Nullable ServerPlayer lighter) {
        if (!altar.complete()) {
            return ProgramExecutionResult.failure(KEY + "incomplete");
        }
        Optional<ProgramExecutionResult> refusal = ProgramExecutor.refusal(circle.reading(), level);
        if (refusal.isPresent()) {
            return refusal.get();
        }
        boolean creative = lighter != null && lighter.getAbilities().instabuild;
        ProgramExecutionResult result = creative ? ProgramExecutionResult.success(KEY + "lit")
                : paid > 0 ? new ProgramExecutionResult(true, KEY + "lit_again", List.of(minutes(paid)), Map.of(), Map.of())
                : CirclePayment.light(level, anchor, CirclePayment.price(circle.reading()));
        if (!result.success()) {
            return result;
        }
        if (!creative && paid <= 0) {
            paid = circle.period();
        }
        lit = true;
        free = creative;
        automatic = AutomaticMagic.is(lighter);
        broken = false;
        unpaid = false;
        beats = 0;
        sound(level, anchor, true);
        if (lighter != null) {
            ring(lighter, anchor, circle);
        }
        return result;
    }

    /** Gives the states of a folded altar once, to all around whoever unfolds it. */
    public static ProgramExecutionResult unfold(ServerPlayer caster, CircleReading circle) {
        ServerLevel level = caster.serverLevel();
        Optional<ProgramExecutionResult> refusal = ProgramExecutor.refusal(circle, level);
        if (refusal.isPresent()) {
            return refusal.get();
        }
        double reach = Ranges.FOLDED_ALTAR.now() * DimensionConstantsServices.forPlace(level, caster.position()).rangeScale();
        Set<LivingEntity> given = new HashSet<>();
        Set<LivingEntity> found = new HashSet<>();
        for (Phrase phrase : circle.phrases()) {
            for (LivingEntity creature : served(level, caster.position(), 0.0D, reach, phrase)) {
                found.add(creature);
            }
        }
        for (LivingEntity creature : found) {
            // Each one has a chance of its own.
            CirclePayment.draw(level, circle).ifPresent(acts -> acts.phrases().stream().filter(phrase -> is(phrase.who(), creature)).forEach(phrase -> {
                ProgramExecutor.keep(acts.only(phrase), level, caster.blockPosition(), creature);
                given.add(creature);
            }));
        }
        if (found.isEmpty()) {
            return ProgramExecutionResult.failure("fold.mathmod.nobody", Math.round(reach));
        }
        ring(caster, caster.blockPosition(), reach);
        return new ProgramExecutionResult(true, "fold.mathmod.given", List.of(given.size()), Map.of(), Map.of());
    }

    /** What {@link #light} would say now. Nothing is spent. */
    public ProgramExecutionResult rehearse(ServerLevel level, BlockPos anchor, KeptCircle circle, RitualAltar altar, ServerPlayer lighter) {
        return !altar.complete() ? ProgramExecutionResult.failure(KEY + "incomplete") : ProgramExecutor.refusal(circle.reading(), level)
                .or(() -> lighter.getAbilities().instabuild || paid > 0 ? Optional.empty() : CirclePayment.refusal(level, anchor, CirclePayment.price(circle.reading())))
                .orElseGet(() -> ProgramExecutionResult.success(KEY + "lit"));
    }

    /** Puts the altar out at the wish of a player. What is paid stays. */
    public ProgramExecutionResult putOut(ServerLevel level, BlockPos anchor) {
        goOut(level, anchor, false);
        return paid > 0 ? new ProgramExecutionResult(true, KEY + "put_out_paid", List.of(minutes(paid)), Map.of(), Map.of())
                : ProgramExecutionResult.success(KEY + "put_out");
    }

    private void goOut(ServerLevel level, BlockPos anchor, boolean byItself) {
        lit = false;
        free = false;
        automatic = false;
        found = List.of();
        broken = byItself;
        sound(level, anchor, false);
    }

    /** The Anchor says something else now, so nothing of the old circle counts any more. */
    public void forget(ServerLevel level, BlockPos anchor) {
        if (lit) {
            goOut(level, anchor, true);
        }
        paid = 0;
    }

    /**
     * @param reading as a piece in the air makes it now
     * @param written as it is drawn, which is what is paid. A smaller circle uses it up slower
     * @return true when something changed that has to be saved
     */
    public boolean beat(ServerLevel level, BlockPos anchor, CircleReading reading, CircleReading written, ChalkDrawing drawing) {
        KeptCircle circle = lit ? KeptCircle.of(reading).orElse(null) : null;
        if (circle == null) {
            return false;
        }
        boolean look = beats++ % LOOK_BEATS == 0;
        if (look && !stands(level, anchor, new KeptCircle(written))) {
            goOut(level, anchor, true);
            return true;
        }
        // It stays lit, takes nothing and gives nothing, until the server has the ritual and the rune again.
        off = !RitualSwitch.CORRESPONDENCE.on() || TurnedOffRunes.refusal(circle.reading()).isPresent();
        if (off) {
            found = List.of();
            return false;
        }
        Map<Phrase, List<LivingEntity>> served = new LinkedHashMap<>();
        List<Roll> rolls = automatic ? AutomaticMagic.rolls(level, anchor) : List.of();
        circle.reading().phrases().forEach(phrase -> served.put(phrase, served(level, anchor, circle, phrase).stream()
                .filter(creature -> !automatic || !(creature instanceof ServerPlayer person) || AutomaticMagic.allows(true, rolls, person)).toList()));
        int all = served.values().stream().mapToInt(List::size).sum();
        served.replaceAll((phrase, creatures) -> few(reading, creatures));
        found = circle.reading().phrases().stream().map(phrase -> served.get(phrase).size()).toList();
        if (served.values().stream().allMatch(List::isEmpty)) {
            return false;
        }
        if (!free && !pays(level, anchor, new KeptCircle(written), reading, served.values().stream().mapToInt(List::size).sum() / (double) all, look)) {
            return false;
        }
        served.forEach((phrase, creatures) -> states.give(level, anchor, circle.reading(), phrase, creatures));
        show(level, anchor, drawing);
        return true;
    }

    /** Those of them that get it now, when a piece in the air says that not all do. */
    static List<LivingEntity> few(CircleReading circle, List<LivingEntity> found) {
        return circle.few() == null ? found : circle.few().of(found, LivingEntity::getUUID);
    }

    /** Uses up one beat of what is paid, and pays for more when nothing is left. @param part of those that it finds, up to 1 */
    private boolean pays(ServerLevel level, BlockPos anchor, KeptCircle circle, CircleReading now, double part, boolean look) {
        if (paid <= 0) {
            if (unpaid && !look) {
                return false;
            }
            if (!CirclePayment.renew(level, anchor, CirclePayment.price(circle.reading())).success()) {
                if (!unpaid) {
                    level.playSound(null, anchor, SoundEvents.CANDLE_EXTINGUISH, SoundSource.BLOCKS, 1.0F, 0.7F);
                }
                unpaid = true;
                level.sendParticles(ParticleTypes.SMOKE, anchor.getX() + 0.5D, anchor.getY() + 1.05D, anchor.getZ() + 0.5D,
                        6, 0.15D, 0.05D, 0.15D, 0.0D);
                return false;
            }
            unpaid = false;
            paid = circle.period();
        }
        paid -= now.equals(circle.reading()) ? BEAT : Math.max(1, (int) Math.round(BEAT * part * MovedPush.shareNow(circle.reading(), now)));
        return true;
    }

    private boolean stands(ServerLevel level, BlockPos anchor, KeptCircle circle) {
        if (!RitualAltar.loaded(level, anchor)) {
            return true;
        }
        Optional<RitualAltar> altar = RitualAltar.read(level, anchor, circle.reading()).filter(RitualAltar::complete);
        witnesses = altar.map(found -> found.testimony().cells().stream().map(cell -> StructureScan.at(anchor, cell)).toList()).orElse(List.of());
        return altar.isPresent();
    }

    /** "I" is every player in the area. Of the others, only the nearest ones, as many as one proof can hold. */
    static List<LivingEntity> served(ServerLevel level, BlockPos anchor, KeptCircle circle, Phrase phrase) {
        double rangeScale = DimensionConstantsServices.forPlace(level, Vec3.atCenterOf(anchor)).rangeScale();
        double until = circle.until(rangeScale);
        double from = circle.from(rangeScale);
        Outline outline = circle.outline(rangeScale);
        Itself itself = level.getBlockEntity(anchor) instanceof RuneAnchorBlockEntity drawn ? drawn.itself().orElse(null) : null;
        if (itself == null) {
            return served(level, Vec3.atCenterOf(anchor), from, until, outline, phrase);
        }
        int side = itself.side(until);
        return served(level, Vec3.atCenterOf(anchor), from, until, phrase, creature -> {
            BlockPos at = creature.blockPosition().subtract(anchor);
            return itself.holds(at.getX(), at.getY(), at.getZ(), side) && holds(outline, Vec3.atCenterOf(anchor), creature);
        });
    }

    static List<LivingEntity> served(ServerLevel level, Vec3 center, double from, double until, Phrase phrase) {
        return served(level, center, from, until, Outline.NONE, phrase);
    }

    /** @param outline as large as it is in the world */
    static List<LivingEntity> served(ServerLevel level, Vec3 center, double from, double until, Outline outline, Phrase phrase) {
        return served(level, center, from, until, phrase, creature -> holds(outline, center, creature));
    }

    static boolean holds(Outline outline, Vec3 center, Entity creature) {
        return outline.holds(creature.getX() - center.x, creature.getY() - center.y, creature.getZ() - center.z);
    }

    private static List<LivingEntity> served(ServerLevel level, Vec3 center, double from, double until, Phrase phrase, Predicate<LivingEntity> inside) {
        List<LivingEntity> found = new ArrayList<>(level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(center, 2.0D * until, 2.0D * until, 2.0D * until),
                creature -> creature.isAlive() && !creature.isSpectator() && is(phrase.who(), creature)
                        && creature.distanceToSqr(center) <= until * until && creature.distanceToSqr(center) >= from * from && inside.test(creature)));
        found.sort(Comparator.comparingDouble(creature -> creature.distanceToSqr(center)));
        if (phrase.who() == Sign.SELF) {
            return found;
        }
        return found.subList(0, Math.min(found.size(), Ranges.CREATURE_LIST.count()));
    }

    /** The radius of a circle without an altar, in blocks. @param until 0 without a circle */
    static double plainReach(double until) {
        return until > 0.0D ? Math.min(until, Ranges.CREATURE_SEARCH.now()) : Ranges.CREATURE_SEARCH.now();
    }

    static boolean is(Sign who, LivingEntity creature) {
        return switch (who) {
            case SELF -> creature instanceof ServerPlayer;
            case FOES -> creature instanceof Monster;
            default -> !(creature instanceof ServerPlayer);
        };
    }

    // ---- what it shows

    /** What the altar around the Anchor is doing, for a player who inspects it. */
    public List<Component> describe(ServerPlayer player, BlockPos anchor, KeptCircle circle) {
        Optional<RitualAltar> altar = RitualAltar.read(player.serverLevel(), anchor, circle.reading());
        List<Component> lines = new ArrayList<>();
        long reach = Math.round(circle.until(DimensionConstantsServices.forPlace(player.serverLevel(), Vec3.atCenterOf(anchor)).rangeScale()));
        if (lit) {
            ring(player, anchor, circle);
            TurnedOffRunes.refusal(circle.reading()).map(ProgramMessageComponents::executionResult).ifPresent(lines::add);
            lines.add(free ? Component.translatable(KEY + "burns_free", reach)
                    : paid > 0 ? Component.translatable(KEY + "burns", reach, minutes(paid))
                    : Component.translatable(KEY + "unpaid", reach));
            if (automatic) {
                AutomaticMagic.describe(player.serverLevel(), anchor, player).ifPresent(lines::add);
            }
            return lines;
        }
        if (broken) {
            lines.add(Component.translatable(KEY + "broken"));
        }
        if (altar.isEmpty()) {
            return lines;
        }
        if (altar.get().complete()) {
            ring(player, anchor, circle);
            lines.add(Component.translatable(KEY + "ready", reach, minutes(circle.period())));
        } else {
            lines.add(Component.translatable(KEY + "not_ready"));
        }
        if (paid > 0) {
            lines.add(Component.translatable(KEY + "still_paid", minutes(paid)));
        }
        return lines;
    }

    private static long minutes(int ticks) {
        return Math.ceilDiv(ticks, MINUTE);
    }

    /** Glyphs fly from the witnesses to the Anchor, and one symbol at a time lights up. */
    private void show(ServerLevel level, BlockPos anchor, ChalkDrawing drawing) {
        Vec3 heart = Vec3.atCenterOf(anchor).add(0.0D, 1.2D, 0.0D);
        for (BlockPos witness : witnesses) {
            Vec3 from = Vec3.atCenterOf(witness).add(0.0D, 0.9D, 0.0D).subtract(heart);
            for (int glyph = 0; glyph < 6; glyph++) {
                level.sendParticles(ParticleTypes.ENCHANT, heart.x, heart.y, heart.z, 0,
                        from.x + spread(level), from.y + spread(level), from.z + spread(level), 1.0D);
            }
        }
        if (!drawing.marks().isEmpty()) {
            AnchorCircle.glow(level, anchor, drawing.marks().get(level.random.nextInt(drawing.marks().size())));
        }
    }

    private static double spread(ServerLevel level) {
        return (level.random.nextDouble() - 0.5D) * 0.4D;
    }

    /** Shows one player where the area ends. */
    private static void ring(ServerPlayer player, BlockPos anchor, KeptCircle circle) {
        double rangeScale = DimensionConstantsServices.forPlace(player.serverLevel(), Vec3.atCenterOf(anchor)).rangeScale();
        ring(player, anchor, circle.until(rangeScale), circle.outline(rangeScale));
    }

    static void ring(ServerPlayer player, BlockPos anchor, double until) {
        ring(player, anchor, until, Outline.NONE);
    }

    private static void ring(ServerPlayer player, BlockPos anchor, double until, Outline outline) {
        for (int point = 0; point < RING_POINTS; point++) {
            float turn = Mth.TWO_PI * point / RING_POINTS;
            double reach = outline.until(Mth.sin(turn), Mth.cos(turn), until);
            player.serverLevel().sendParticles(player, ParticleTypes.END_ROD, true,
                    anchor.getX() + 0.5D + reach * Mth.sin(turn), anchor.getY() + 0.8D, anchor.getZ() + 0.5D + reach * Mth.cos(turn),
                    2, 0.0D, 0.4D, 0.0D, 0.0D);
        }
    }

    private static void sound(ServerLevel level, BlockPos anchor, boolean on) {
        level.playSound(null, anchor, on ? SoundEvents.BEACON_ACTIVATE : SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 1.0F, 1.0F);
    }

    // ---- saving

    /** An altar that was lit without a hand, with some time that is already paid. */
    public static CompoundTag burning(int ticks) {
        CorrespondenceRitual altar = new CorrespondenceRitual();
        altar.lit = true;
        altar.automatic = true;
        altar.paid = ticks;
        return altar.save();
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean(LIT_TAG, lit);
        tag.putBoolean(FREE_TAG, free);
        tag.putInt(PAID_TAG, paid);
        tag.putBoolean(BROKEN_TAG, broken);
        tag.putBoolean(UNPAID_TAG, unpaid);
        tag.putBoolean(AUTOMATIC_TAG, automatic);
        return tag;
    }

    public void load(CompoundTag tag) {
        lit = tag.getBoolean(LIT_TAG);
        free = tag.getBoolean(FREE_TAG);
        paid = Math.max(0, tag.getInt(PAID_TAG));
        broken = tag.getBoolean(BROKEN_TAG);
        unpaid = tag.getBoolean(UNPAID_TAG);
        automatic = tag.getBoolean(AUTOMATIC_TAG);
    }
}
