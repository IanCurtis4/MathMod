package com.mathmod.client.screen;

import com.mathmod.block.AnchorDrawing;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.client.EffectModel;
import com.mathmod.client.GalleryRehearsal;
import com.mathmod.client.ShellRehearsal;
import com.mathmod.great.Descent;
import com.mathmod.great.GreatFigures;
import com.mathmod.great.GreatShell;
import com.mathmod.great.GreatVerb;
import com.mathmod.client.SceneModel;
import com.mathmod.drawing.ChamberDrawing;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.CircleReading;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Spot;
import com.mathmod.drawing.Stroke;
import com.mathmod.drawing.Writing;
import com.mathmod.figure.Freehand;
import com.mathmod.great.GreatProfile;
import com.mathmod.guide.Lesson;
import com.mathmod.guide.Lessons;
import com.mathmod.library.LibraryEntry;
import com.mathmod.library.RitualTags;
import com.mathmod.library.Target;
import com.mathmod.network.RitualSceneRequestPayload;
import com.mathmod.network.RitualSceneRequestPayload.Ask;
import com.mathmod.scene.Above;
import com.mathmod.scene.Effect;
import com.mathmod.scene.Gauge;
import com.mathmod.scene.RitualLink;
import com.mathmod.scene.RitualLink.Role;
import com.mathmod.scene.RitualScene;
import com.mathmod.scene.Trail;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.IntStream;
import javax.annotation.Nullable;

/**
 * A drawing as a model that turns, and beside it what it says. The model can write itself again, one piece at a time, with
 * the tool and the chalk of each, or show what the magic would do now to the world around it. A click on a symbol of the model chooses its piece of the formula. The other side
 * can also list the rituals around, and a click on one of them shows it here. A narrow window shows one side at a time.
 */
public final class RitualSceneScreen extends Screen {
    private static final String KEY = "screen.mathmod.ritual_scene.";
    private static final int MOST_WIDTH = 480;
    private static final int MOST_HEIGHT = 300;
    private static final int EDGE = 8;
    private static final int MARGIN = 8;
    private static final int TOP = 24;
    /** Below this width there is no room for both sides. */
    private static final int BOTH_SIDES = 400;
    private static final int TOOLS = 46;
    private static final int BUTTON_HEIGHT = 16;
    private static final int LINE = 10;
    /** From the frame of the formula to its page. */
    private static final int PAGE = 6;
    /** Pixels that the pointer can move in a click. */
    private static final double CLICK = 3.0D;
    private static final int REFRESH_TICKS = 20;
    /** The state of a ritual comes four times a second, and only while somebody looks. */
    private static final int STATE_TICKS = 5;
    /** Ticks that the effect takes from its start to its end, and that its end stays. */
    private static final int EFFECT_TICKS = 100;
    private static final int END_TICKS = 20;
    private static final float LEAST_PITCH = 12.0F;
    private static final float LEAST_ZOOM = 0.6F;
    private static final float MOST_ZOOM = 5.0F;
    private static final float ZOOM_STEP = 1.25F;

    /** Between the edge of the list and what lies above or under it. */
    private static final int SEARCH = 18;
    private static final int BACK = 16;
    private static final int TAG_BUTTON = 36;
    private static final int NARROW_TAB = 60;
    private static final int LIBRARY_TICKS = 40;

    /** @param name how the trail calls it */
    private record Step(BlockPos pos, Component name) {
    }

    /** A drawing that the server was asked for, with the trail that will lead to it. */
    private record Turn(Step to, Trail<Step> trail) {
    }

    private enum Held { NOTHING, MODEL, TIME, WORDS }

    private enum Side { MODEL, FORMULA, LIBRARY }

    @Nullable
    private Screen before;
    private final SceneModel model;
    /** Only there while it shows, because it holds a piece of the world. */
    @Nullable
    private EffectModel effect;
    private double effectTime;
    private boolean effectPlays;
    private RitualScene scene;
    private Writing writing;
    /** The lines of blocks that say what the scene says, as the client sees them, or {@code null} without any. */
    @Nullable
    private ByHand byHand;
    /** Ticks since the first stroke. */
    private double time;
    private boolean plays;
    private float yaw = 24.0F;
    private float pitch = 52.0F;
    private float zoom = 1.0F;
    private boolean narrow;
    /** False while the model leaves out the piece in the air. */
    private boolean airShows = true;
    /** What stands beside the model, or in its place in a narrow window. */
    private Side side = Side.MODEL;
    /** True when the last page was the list, and not the formula. */
    private boolean listed;
    private LibraryPanel library = new LibraryPanel(this::turnTo);
    /** The drawings that lead to this one, and what they call it. */
    private Trail<Step> trail = Trail.start();
    private Component name;
    @Nullable
    private Turn turn;
    /** The trail of what the library shows while a corner looks for something that fits. */
    private Trail<Step> picking = Trail.start();
    private Held held = Held.NOTHING;
    private int age;
    private int left;
    private int top;
    private int panelWidth;
    private int panelHeight;
    /** Where the tabs begin, and the title ends. */
    private int tabsX;
    private int modelWidth;
    private int wordsX;
    private int wordsWidth;
    private FormulaPanel formula;
    /** How far the pointer went since it was pressed. */
    private double dragged;
    private int scroll;
    /** Where the other page stays while one shows. */
    private int otherScroll;
    private int grabbed;
    private MathButton play;
    @Nullable
    private EditBox search;
    @Nullable
    private EditBox tag;

    private RitualSceneScreen(Minecraft minecraft, RitualScene scene, @Nullable Screen before) {
        super(scene.title());
        this.scene = scene;
        this.before = before;
        name = scene.title();
        byHand = byHand(minecraft);
        writing = Writing.of(placed().drawing());
        time = writing.ticks();
        model = new SceneModel(minecraft.level, placed());
    }

    /** @param floor the drawing without those lines, and with each symbol on its block */
    private record ByHand(Freehand read, ChalkDrawing floor) {
    }

    @Nullable
    private ByHand byHand(Minecraft minecraft) {
        return !scene.sheet() && scene.speaks() && scene.great().isEmpty() && minecraft.level.getBlockEntity(scene.pos()) instanceof RuneAnchorBlockEntity anchor
                ? anchor.hand().filter(hand -> hand.said().equals(scene.drawing())).map(hand -> new ByHand(hand, anchor.drawing())).orElse(null) : null;
    }

    /** What the models show. The words, and what a click asks for, are about the drawing that the lines stand for. */
    private RitualScene placed() {
        RitualScene shown = byHand == null ? scene : scene.onFloor(byHand.read(), byHand.floor());
        return airShows ? shown : shown.under(Optional.empty());
    }

    private void write() {
        writing = Writing.of(placed().drawing());
        time = writing.ticks();
        plays = false;
    }

    /** A scene that the server sent. News about a screen that is closed by now do not open it again. */
    public static void show(RitualScene scene, boolean open) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.screen instanceof RitualSceneScreen screen && screen.scene.pos().equals(scene.pos())) {
            screen.news(scene);
        } else if (!open && minecraft.screen instanceof ChalkFunctionScreen chalk) {
            chalk.show(scene);
        } else if (open && minecraft.level != null) {
            RitualSceneScreen next = new RitualSceneScreen(minecraft, scene, minecraft.screen instanceof NetworkBoardScreen || minecraft.screen instanceof ChalkFunctionScreen ? minecraft.screen : null);
            if (minecraft.screen instanceof RitualSceneScreen screen) {
                next.follow(screen);
            }
            minecraft.setScreen(next);
        }
    }

    /** Another ritual of the library takes the place of the one on the screen, and all the rest stays. */
    private void follow(RitualSceneScreen last) {
        before = last.before;
        library = last.library.movedTo(this::turnTo);
        picking = last.picking;
        if (last.turn != null && last.turn.to.pos.equals(scene.pos())) {
            trail = last.turn.trail;
            name = last.turn.to.name;
        }
        side = last.side;
        listed = last.listed;
        scroll = listed ? last.scroll : 0;
        otherScroll = listed ? 0 : last.otherScroll;
        if (!last.airShows) {
            airShows = false;
            model.show(placed());
        }
        yaw = last.yaw;
        pitch = last.pitch;
    }

    /** The rituals around, for a screen that shows them or that a table opened for them. Without any, the table shows how to make one. */
    public static void show(List<LibraryEntry> entries, boolean open) {
        if (Minecraft.getInstance().screen instanceof RitualSceneScreen screen) {
            screen.library.show(entries);
            if (open && screen.side != Side.LIBRARY) {
                screen.turnTo(Side.LIBRARY);
            }
            screen.scroll = Math.clamp(screen.scroll, 0, screen.mostScroll());
        } else if (open && entries.isEmpty()) {
            GuideScreen.open(Lessons.ALL.getFirst());
        }
    }

    /** From the library, which starts anew unless it looks for a corner. */
    private void turnTo(BlockPos pos) {
        turn = new Turn(new Step(pos, library.nameOf(pos)), library.fitting() ? picking : Trail.start());
        ask(pos);
    }

    /** Into a drawing that this one names, or to what would fit on its empty corner. */
    private void enter(RitualLink link) {
        Step here = new Step(scene.pos(), name);
        if (link.to().isEmpty()) {
            picking = trail.into(here, step -> false);
            library.fitting(link.asks(), scene.pos());
            turnTo(Side.LIBRARY);
            scroll = 0;
            return;
        }
        BlockPos pos = link.to().get();
        turn = new Turn(new Step(pos, link.name()), trail.into(here, step -> step.pos.equals(pos)));
        ask(pos);
    }

    private void goBack() {
        trail.last().ifPresent(step -> {
            turn = new Turn(step, trail.back());
            ask(step.pos);
        });
    }

    private void turnTo(Side next) {
        if (next == side) {
            return;
        }
        // The model has no page, so the two pages only change places when the other one comes.
        if ((next == Side.LIBRARY) != listed) {
            int kept = scroll;
            scroll = otherScroll;
            otherScroll = kept;
            listed = next == Side.LIBRARY;
        }
        side = next;
        if (side == Side.LIBRARY) {
            PacketDistributor.sendToServer(new RitualSceneRequestPayload(scene.pos(), Ask.LIBRARY));
        }
        rebuildWidgets();
    }

    /** How the ritual on the screen goes now. */
    public static void show(BlockPos pos, List<Gauge> gauges) {
        if (Minecraft.getInstance().screen instanceof RitualSceneScreen screen && screen.scene.pos().equals(pos)) {
            screen.state(gauges);
        }
    }

    private void state(List<Gauge> gauges) {
        if (!gauges.equals(scene.gauges())) {
            scene = scene.with(gauges);
            model.show(placed().gauges());
            formula.show(gauges);
        }
    }

    /** Asks for the drawing of a place, as for a line of a board. */
    static void ask(BlockPos pos) {
        PacketDistributor.sendToServer(new RitualSceneRequestPayload(pos, Ask.OPEN));
    }

    /** The board that this screen goes back to, which still hears news. */
    @Nullable
    Screen before() {
        return before;
    }

    private void news(RitualScene next) {
        state(next.gauges());
        if (!next.effect().equals(scene.effect())) {
            boolean shows = next.effect().shows();
            boolean other = shows != scene.effect().shows();
            scene = scene.with(next.effect());
            if (effect != null && shows) {
                effect.show(placed());
            } else if (effect != null) {
                turn();
            }
            if (other) {
                rebuildWidgets();
            }
        }
        if (next.equals(scene)) {
            return;
        }
        if (name.equals(scene.title())) {
            name = next.title();
        }
        boolean other = !next.drawing().equals(scene.drawing());
        boolean piece = next.above().isPresent() != scene.above().isPresent();
        scene = next;
        byHand = byHand(minecraft);
        if (other) {
            write();
        }
        model.show(placed());
        if (effect != null) {
            effect.show(placed());
        }
        formula.show(next);
        if (piece) {
            rebuildWidgets();
        }
        scroll = Math.clamp(scroll, 0, mostScroll());
    }

    @Override
    protected void init() {
        panelWidth = Math.min(MOST_WIDTH, width - 2 * EDGE);
        panelHeight = Math.min(MOST_HEIGHT, height - 2 * EDGE);
        left = (width - panelWidth) / 2;
        top = (height - panelHeight) / 2;
        narrow = panelWidth < BOTH_SIDES;
        int inside = panelWidth - 2 * MARGIN;
        modelWidth = narrow ? inside : inside * 58 / 100;
        wordsX = narrow ? left + MARGIN : left + MARGIN + modelWidth + MARGIN;
        wordsWidth = narrow ? inside : inside - modelWidth - MARGIN;
        int tabWidth = narrow ? NARROW_TAB : (wordsWidth - 2) / 2;
        tabsX = left + panelWidth - MARGIN;
        for (Side tab : List.of(Side.LIBRARY, Side.FORMULA, Side.MODEL)) {
            if (narrow || tab != Side.MODEL) {
                tabsX -= tabWidth;
                addRenderableWidget(MathButton.tab(tabsX, top + 4, tabWidth, BUTTON_HEIGHT, text(tab.name().toLowerCase(Locale.ROOT)),
                        button -> turnTo(tab), () -> tab == Side.FORMULA ? wordsShow() : tab == side));
                tabsX -= 2;
            }
        }
        trail.last().ifPresent(step -> {
            MathButton back = addRenderableWidget(MathButton.iconAction(left + MARGIN, top + 4, BACK, BUTTON_HEIGHT, text("back_to", step.name), Component.literal("<"),
                    button -> goBack(), MathButton.Tone.PRIMARY));
            back.setTooltip(Tooltip.create(text("back_to", step.name)));
        });
        if (modelShows()) {
            int y = top + panelHeight - MARGIN - BUTTON_HEIGHT;
            int x = left + MARGIN;
            tool(x, y, 18, "back", "<", () -> step(-1));
            play = addRenderableWidget(MathButton.iconAction(x + 20, y, 62, BUTTON_HEIGHT, text("write"), text("write"), button -> play(), MathButton.Tone.PRIMARY));
            tool(x + 84, y, 18, "next", ">", () -> step(1));
            MathButton other = addRenderableWidget(MathButton.iconAction(x + 106, y, 62, BUTTON_HEIGHT, text(effect == null ? "effect" : "writing"),
                    text(effect == null ? "effect" : "writing"), button -> {
                        turn();
                        rebuildWidgets();
                    }, MathButton.Tone.INSPECTION));
            other.active = scene.effect().shows();
            other.setTooltip(Tooltip.create(text(!scene.effect().shows() ? "effect_none" : effect == null ? "effect_hint" : "writing_hint")));
            if (scene.great().isPresent() || ChamberDrawing.is(scene.drawing())) {
                removeWidget(other);
                MathButton rehearse = addRenderableWidget(MathButton.iconAction(x + 106, y, 62, BUTTON_HEIGHT, text("rehearse"), text("rehearse"),
                        button -> rehearse(), MathButton.Tone.INSPECTION));
                rehearse.active = scene.great().flatMap(RitualScene.Great::profile).or(this::chamber).isPresent();
                rehearse.setTooltip(Tooltip.create(text(drills() ? rehearse.active ? dives() ? "rehearse_descent" : "rehearse_drill" : "rehearse_no_tip" : rehearse.active ? "rehearse_hint" : "rehearse_none")));
            }
            if (circle().flatMap(CircleReading::notice).isPresent()) {
                // In the corner of the model, because the row below has no room for one more.
                MathButton rehearse = addRenderableWidget(MathButton.iconAction(x + 3, top + TOP + 3, 62, BUTTON_HEIGHT, text("rehearse"), text("rehearse"), button -> {
                    PacketDistributor.sendToServer(new RitualSceneRequestPayload(scene.pos(), Ask.REHEARSE));
                    onClose();
                }, MathButton.Tone.INSPECTION));
                rehearse.setTooltip(Tooltip.create(text("rehearse_wave")));
            }
            if (scene.above().isPresent() && effect == null) {
                MathButton air = addRenderableWidget(MathButton.iconAction(x + modelWidth - 89, top + TOP + 3, 86, BUTTON_HEIGHT, text(airShows ? "above.shown" : "above.hidden"), text(airShows ? "above.shown" : "above.hidden"),
                        button -> showAir(!airShows), MathButton.Tone.INSPECTION));
                air.setTooltip(Tooltip.create(text("above.hint")));
            }
            MathButton guide = addRenderableWidget(MathButton.iconAction(x + 170, y, 14, BUTTON_HEIGHT, Component.translatable("guide.mathmod.screen.open"),
                    Component.literal("?"), button -> GuideScreen.open(lesson()), MathButton.Tone.NEUTRAL));
            guide.setTooltip(Tooltip.create(guide.getMessage()));
            tool(x + modelWidth - 38, y, 18, "farther", "-", () -> zoom(-1));
            tool(x + modelWidth - 18, y, 18, "nearer", "+", () -> zoom(1));
            label();
        }
        formula = new FormulaPanel(font, wordsWidth - 2 * PAGE - 4, scene, this::enter, formula);
        library.fit(font, wordsWidth - 2 * PAGE - 4, scene.pos());
        search = null;
        tag = null;
        if (libraryShows()) {
            search = field(top + TOP + 5, wordsWidth - 2 * PAGE, Component.translatable("screen.mathmod.library.search"), 48);
            search.setValue(library.query());
            search.setResponder(written -> {
                library.search(written);
                scroll = 0;
            });
            int y = footY() + 13;
            tag = field(y + 3, wordsWidth - 2 * PAGE - TAG_BUTTON - 2, Component.translatable("screen.mathmod.library.tag_name"), RitualTags.MOST_LETTERS);
            MathButton put = addRenderableWidget(MathButton.iconAction(wordsX + wordsWidth - PAGE - TAG_BUTTON, y, TAG_BUTTON, 14,
                    Component.translatable("screen.mathmod.library.put"), Component.translatable("screen.mathmod.library.put"), button -> putTag(), MathButton.Tone.NEUTRAL));
            put.setTooltip(Tooltip.create(Component.translatable("screen.mathmod.library.tag_hint")));
        }
        scroll = Math.clamp(scroll, 0, mostScroll());
    }

    /** With the piece in the air, or only the floor. */
    public void showAir(boolean shows) {
        airShows = shows;
        model.show(placed());
        rebuildWidgets();
    }

    /** Chooses a node of the piece in the air. */
    public void chooseNode(BlockPos node) {
        formula.chooseNode(node);
    }

    private void tool(int x, int y, int width, String name, String icon, Runnable action) {
        MathButton button = MathButton.iconAction(x, y, width, BUTTON_HEIGHT, text(name), Component.literal(icon), pressed -> action.run(), MathButton.Tone.NEUTRAL);
        button.setTooltip(Tooltip.create(text(name)));
        addRenderableWidget(button);
    }

    /** Without a border, because the panel draws one that fits in. */
    private EditBox field(int y, int fieldWidth, Component name, int letters) {
        EditBox field = addRenderableWidget(new EditBox(font, wordsX + PAGE + 3, y, fieldWidth - 6, 10, name));
        field.setMaxLength(letters);
        field.setBordered(false);
        field.setTextColor(MathGuiTheme.IVORY);
        field.setHint(MathGuiTheme.tooltipSecondary(name.copy()));
        return field;
    }

    private void putTag() {
        if (tag != null && library.tag(tag.getValue())) {
            tag.setValue("");
        }
    }

    private Lesson lesson() {
        return Lessons.like(scene.title().getContents() instanceof TranslatableContents title ? title.getKey() : "", scene.drawing());
    }

    private static Component text(String name, Object... arguments) {
        return Component.translatable(KEY + name, arguments);
    }

    private boolean modelShows() {
        return !narrow || side == Side.MODEL;
    }

    private boolean wordsShow() {
        return narrow ? side == Side.FORMULA : side != Side.LIBRARY;
    }

    private boolean libraryShows() {
        return side == Side.LIBRARY;
    }

    // ---- the effect

    /** From the writing to the effect, or back. */
    private void turn() {
        if (effect != null) {
            effect.close();
            effect = null;
            return;
        }
        effect = new EffectModel(minecraft.level, placed());
        effectTime = 0.0D;
        effectPlays = true;
        plays = false;
    }

    /** The shell of a great figure is too large for a model, so it is shown in the world. */
    public void rehearse() {
        scene.great().ifPresent(great -> great.profile().ifPresent(profile -> {
            onClose();
            if (profile.dives()) {
                GalleryRehearsal.start(scene.pos(), Descent.of(GreatFigures.gallery(minecraft.level, scene.pos(), great.figure(), profile)), true);
                return;
            }
            if (profile.drills()) {
                GalleryRehearsal.start(scene.pos(), GreatFigures.gallery(minecraft.level, scene.pos(), great.figure(), profile), true);
                return;
            }
            if (profile.closes()) {
                ShellRehearsal.start(minecraft.level, scene.pos(), great.figure().shape().equals(GreatVerb.MELTING.shape()) && !great.cipher() ? GreatShell.solid(profile) : GreatShell.of(profile, great.figure()));
            }
        }));
        chamber().ifPresent(profile -> {
            onClose();
            if (profile.closes()) {
                ShellRehearsal.start(minecraft.level, scene.pos(), GreatShell.solid(profile));
            }
        });
    }

    /** What the drawing says, unless something else than the drawing decides. */
    private Optional<CircleReading> circle() {
        return Optional.of(scene).filter(shown -> !shown.sheet() && shown.speaks() && shown.great().isEmpty()).map(shown -> CircleReading.of(shown.drawing())).filter(CircleReading::found);
    }

    private boolean drills() {
        return scene.great().filter(great -> !great.cipher() && great.figure().shape().equals(GreatVerb.DRILL.shape())).isPresent();
    }

    private boolean dives() {
        return scene.great().flatMap(RitualScene.Great::profile).filter(GreatProfile::dives).isPresent();
    }

    /** What stands over the Anchor of a Chamber, as the client sees it. */
    private Optional<GreatProfile> chamber() {
        return minecraft.level.getBlockEntity(scene.pos()) instanceof RuneAnchorBlockEntity anchor && anchor.isChamber() ? anchor.profile() : Optional.empty();
    }

    /** The share of the effect that is over. */
    private double share(float partialTick) {
        return Math.min(1.0D, (effectTime + (effectPlays ? partialTick : 0.0F)) / EFFECT_TICKS);
    }

    /** Shows the effect at a share of its time, for pictures of the screen. */
    public void showEffect(double share) {
        if (!scene.effect().shows()) {
            return;
        }
        if (effect == null) {
            turn();
            rebuildWidgets();
        }
        effectPlays = false;
        effectTime = EFFECT_TICKS * share;
        label();
    }

    /** What the effect shows under a point of the screen. */
    public Optional<Object> targetAt(double x, double y) {
        return effect != null && overModel(x, y) ? effect.at(x, y, share(0.0F)) : Optional.empty();
    }

    // ---- the writing

    private void play() {
        if (effect != null) {
            effectPlays = !effectPlays;
            label();
            return;
        }
        if (!plays && time >= writing.ticks()) {
            time = 0.0D;
        }
        plays = !plays && !writing.pieces().isEmpty();
        label();
    }

    /** To the end of the next piece, or of the one before. */
    private void step(int way) {
        if (effect != null) {
            List<Double> phases = scene.effect().act().phases();
            int phase = scene.effect().act().phase(share(0.0F));
            effectPlays = false;
            effectTime = EFFECT_TICKS * phases.get(Math.floorMod(phase + way, phases.size()));
            label();
            return;
        }
        plays = false;
        int done = writing.at(time).piece();
        boolean inside = time - writing.start(done) > 0.01D;
        time = writing.start(Math.clamp(way > 0 ? done + 1 : inside ? done : done - 1, 0, writing.pieces().size()));
        label();
    }

    private void zoom(int way) {
        zoom = Mth.clamp(way > 0 ? zoom * ZOOM_STEP : zoom / ZOOM_STEP, LEAST_ZOOM, MOST_ZOOM);
    }

    private void label() {
        if (play != null) {
            Component name = text(effect == null ? plays ? "pause" : "write" : effectPlays ? "pause" : "watch");
            play.setMessage(name);
            play.setFixedDisplayMessage(name);
        }
    }

    /** The part of the drawing that shows, for pictures of the screen. */
    public void showWriting(double share) {
        if (effect != null) {
            turn();
            rebuildWidgets();
        }
        plays = false;
        time = writing.ticks() * share;
        label();
    }

    /** Chooses the piece of a corner, for pictures of the screen. */
    public void choose(Spot spot) {
        formula.choose(spot);
    }

    public void chooseReach() {
        formula.chooseReach();
    }

    public void read(boolean asFunction) {
        formula.read(asFunction);
    }

    /** Turns to the list, for pictures of the screen. */
    public void list(String grouping, String order, boolean filters) {
        turnTo(Side.LIBRARY);
        library.look(grouping, order, filters);
        scroll = 0;
    }

    public void listOnly(Target target) {
        library.only(target);
    }

    /** The middle of a ritual in the list. It has to be there. */
    public double[] placeOf(BlockPos pos) {
        int[] at = library.placeOf(pos);
        return new double[]{wordsX + PAGE + at[0], pageTop() + PAGE - scroll + at[1]};
    }

    /** Presses the first way of a kind into another drawing, for pictures of the screen. */
    public void enter(Role role) {
        enter(scene.links().stream().filter(link -> link.role() == role).findFirst().orElseThrow());
    }

    /** Moves the page to the first way of a kind. @return where it lies on the screen */
    public double[] toLink(Role role) {
        scroll = Math.clamp(formula.linkY(role) - LINE * 3L, 0, mostScroll());
        return new double[]{wordsX + PAGE + 40.0D, pageTop() + PAGE - scroll + formula.linkY(role)};
    }

    public boolean shows(BlockPos pos) {
        return scene.pos().equals(pos);
    }

    public void typeTag(String name) {
        tag.setValue(name);
    }

    public boolean lists() {
        return libraryShows() && library.height() > 0;
    }

    private Component caption() {
        if (writing.pieces().isEmpty() && scene.great().isPresent()) {
            return text("great_guide");
        }
        int piece = writing.at(time).piece();
        int count = writing.pieces().size();
        if (piece >= count) {
            return scene.great().filter(great -> !great.figure().closed()).<Component>map(great -> text("great_part", count, great.figure().corners(), writing.chalk()))
                    .orElseGet(() -> byHand != null ? text("done_by_hand", count) : text("done", count, writing.chalk()));
        }
        Writing.Piece now = writing.pieces().get(piece);
        Component what = now.mark() != null ? FormulaPanel.name(now.mark())
                : now.tool() == Writing.Tool.STRING ? Component.translatable("block.mathmod.rune_anchor.drawing." + ((Stroke.Bend) now.strokes().getFirst()).curve().id()) : now.shape() != null || now.tool() == Writing.Tool.COMPASS ? AnchorDrawing.name(now.shape()) : text("line");
        return text("piece", piece + 1, count, text("tool." + now.tool().name().toLowerCase(Locale.ROOT)), what, now.chalk());
    }

    @Override
    public void tick() {
        // The blocks and the chalk reach the client apart from the scene.
        ByHand now = byHand(minecraft);
        if (!Objects.equals(now, byHand)) {
            byHand = now;
            write();
            label();
            model.show(placed());
            if (effect != null) {
                effect.show(placed());
            }
        }
        if (effect != null) {
            effect.tick();
            if (effectPlays && ++effectTime >= EFFECT_TICKS + END_TICKS) {
                effectTime = 0.0D;
            }
        } else {
            model.tick();
        }
        if (plays && ++time >= writing.ticks()) {
            time = writing.ticks();
            plays = false;
            label();
        }
        if (libraryShows()) {
            library.tick();
            scroll = Math.clamp(scroll, 0, mostScroll());
        }
        if (++age % LIBRARY_TICKS == 0 && libraryShows()) {
            PacketDistributor.sendToServer(new RitualSceneRequestPayload(scene.pos(), Ask.LIBRARY));
        }
        if (age % STATE_TICKS == 0) {
            PacketDistributor.sendToServer(new RitualSceneRequestPayload(scene.pos(), age % REFRESH_TICKS == 0 ? Ask.SCENE : Ask.STATE));
        }
    }

    // ---- input

    private int modelHeight() {
        return panelHeight - TOP - MARGIN - TOOLS;
    }

    private boolean overModel(double x, double y) {
        return modelShows() && x >= left + MARGIN && x < left + MARGIN + modelWidth && y >= top + TOP && y < top + TOP + modelHeight();
    }

    /** The symbol of the model under the pointer. */
    public Optional<Mark> symbolAt(double x, double y) {
        return effect == null && overModel(x, y) ? model.markAt(x, y).map(mark -> byHand == null ? mark : new Mark(byHand.read().meant(mark.spot()), mark.sign(), mark.dots(), mark.matter())) : Optional.empty();
    }

    private Optional<Spot> cornerAt(double x, double y) {
        return effect == null && overModel(x, y) ? model.spotAt(x, y, formula.spots().stream().map(this::real).toList()).map(spot -> byHand == null ? spot : byHand.read().meant(spot)) : Optional.empty();
    }

    private Optional<Above.Told> nodeAt(double x, double y) {
        return effect == null && overModel(x, y) ? model.nodeAt(x, y) : Optional.empty();
    }

    @Nullable
    private Spot real(@Nullable Spot spot) {
        return byHand == null || spot == null ? spot : byHand.read().real(spot);
    }

    private boolean overPage(double x, double y) {
        return (wordsShow() || libraryShows()) && x >= wordsX && x < wordsX + wordsWidth && y >= pageTop() + 2 && y < pageTop() + pageHeight() - 2;
    }

    private boolean overWords(double x, double y) {
        return wordsShow() && overPage(x, y);
    }

    private double pageX(double x) {
        return x - wordsX - PAGE;
    }

    private double pageY(double y) {
        return y - pageTop() - PAGE + scroll;
    }

    private TimeBar timeBar() {
        return new TimeBar(left + MARGIN, top + panelHeight - MARGIN - BUTTON_HEIGHT - 11, modelWidth);
    }

    private boolean overTime(double x, double y) {
        return modelShows() && timeBar().contains(x, y);
    }

    private void moveTime(double x) {
        double share = timeBar().share(x);
        if (effect != null) {
            effectPlays = false;
            effectTime = EFFECT_TICKS * share;
            label();
            return;
        }
        plays = false;
        time = writing.ticks() * share;
        label();
    }

    private int wordsHeight() {
        return panelHeight - TOP - MARGIN;
    }

    /** The list lies between its search and the making of tags. */
    private int pageTop() {
        return top + TOP + (libraryShows() ? SEARCH : 0);
    }

    private int pageHeight() {
        return wordsHeight() - (libraryShows() ? SEARCH + LibraryPanel.FOOT + 2 : 0);
    }

    private int footY() {
        return top + TOP + wordsHeight() - LibraryPanel.FOOT;
    }

    /** In pixels. */
    private int mostScroll() {
        return Math.max(0, (libraryShows() ? library.height() : formula.height()) - pageHeight() + 2 * PAGE);
    }

    private ScrollbarLayout.Geometry bar() {
        int height = pageHeight() - 8;
        return ScrollbarLayout.geometry(wordsX + wordsWidth - 6, pageTop() + 4, height, height, height + mostScroll(), scroll, mostScroll());
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        setFocused(null);
        if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            return false;
        }
        ScrollbarLayout.Geometry bar = bar();
        if (overTime(mouseX, mouseY)) {
            held = Held.TIME;
            moveTime(mouseX);
        } else if (overModel(mouseX, mouseY)) {
            held = Held.MODEL;
            dragged = 0.0D;
        } else if ((wordsShow() || libraryShows()) && bar.scrollable() && bar.contains(mouseX, mouseY)) {
            held = Held.WORDS;
            grabbed = bar.dragOffset(mouseY);
            scroll = bar.scrollAt(mouseY, grabbed);
        } else if (overWords(mouseX, mouseY) && formula.press(pageX(mouseX), pageY(mouseY))) {
            scroll = Math.clamp(scroll, 0, mostScroll());
            return true;
        } else if (libraryShows() && (overPage(mouseX, mouseY) ? library.press(pageX(mouseX), pageY(mouseY))
                : library.pressFoot(pageX(mouseX), mouseY - footY()))) {
            scroll = Math.clamp(scroll, 0, mostScroll());
            return true;
        }
        return held != Held.NOTHING;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        switch (held) {
            case MODEL -> {
                dragged += Math.abs(dragX) + Math.abs(dragY);
                yaw = Mth.wrapDegrees(yaw + (float) dragX * 0.7F);
                pitch = Mth.clamp(pitch + (float) dragY * 0.7F, LEAST_PITCH, 90.0F);
            }
            case TIME -> moveTime(mouseX);
            case WORDS -> scroll = bar().scrollAt(mouseY, grabbed);
            case NOTHING -> {
                return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
            }
        }
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (held == Held.MODEL && dragged < CLICK) {
            Optional<Above.Told> node = nodeAt(mouseX, mouseY);
            node.ifPresent(told -> {
                if (libraryShows()) {
                    turnTo(Side.FORMULA);
                }
                formula.chooseNode(told.at());
                scroll = 0;
            });
            cornerAt(mouseX, mouseY).filter(spot -> node.isEmpty()).ifPresent(spot -> {
                if (libraryShows()) {
                    turnTo(Side.FORMULA);
                }
                formula.choose(spot);
                scroll = 0;
            });
        }
        held = Held.NOTHING;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (overModel(mouseX, mouseY)) {
            zoom((int) Math.signum(scrollY));
            return true;
        }
        if ((wordsShow() || libraryShows()) && mouseX >= wordsX) {
            scroll = Math.clamp(scroll - (int) Math.signum(scrollY) * 2L * LINE, 0, mostScroll());
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (getFocused() instanceof EditBox box && box.canConsumeInput() && key != GLFW.GLFW_KEY_ESCAPE && key != GLFW.GLFW_KEY_TAB) {
            if (box == tag && (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER)) {
                putTag();
            }
            // Letters are for the field, also the one that closes the screen.
            box.keyPressed(key, scanCode, modifiers);
            return true;
        }
        if (super.keyPressed(key, scanCode, modifiers)) {
            return true;
        }
        if (key == GLFW.GLFW_KEY_BACKSPACE && trail.last().isPresent()) {
            goBack();
            return true;
        }
        if (minecraft.options.keyInventory.matches(key, scanCode)) {
            onClose();
            return true;
        }
        return false;
    }

    @Override
    public void onClose() {
        minecraft.setScreen(before);
    }

    @Override
    public void removed() {
        if (effect != null) {
            turn();
        }
        model.close();
    }

    /** The ritual goes on while someone looks at it. */
    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ---- drawing

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        MathGuiTheme.fillChamfered(graphics, left, top, panelWidth, panelHeight, MathGuiTheme.INK);
        MathGuiTheme.outlineChamfered(graphics, left, top, panelWidth, panelHeight, MathGuiTheme.TEAL);
        title(graphics, mouseX, mouseY);
        if (modelShows()) {
            model(graphics, mouseX, mouseY, partialTick);
        }
        if (wordsShow()) {
            words(graphics, mouseX, mouseY);
        } else if (libraryShows()) {
            library(graphics, mouseX, mouseY);
        }
    }

    /** The name, and before it as much of the trail as there is room for. */
    private void title(GuiGraphics graphics, int mouseX, int mouseY) {
        int x = left + MARGIN + (trail.last().isPresent() ? BACK + 4 : 0);
        int room = tabsX - x - MARGIN;
        String title = name.getString();
        boolean cut = font.width(title) > room;
        String before = "";
        if (cut) {
            title = font.plainSubstrByWidth(title, room - font.width("...")).stripTrailing() + "...";
        } else {
            for (Step step : trail.steps().reversed()) {
                String longer = step.name.getString() + " > " + before;
                if (font.width(longer + title) > room) {
                    String rest = "... > " + before;
                    before = font.width(rest + title) <= room ? rest : before;
                    cut = true;
                    break;
                }
                before = longer;
            }
        }
        graphics.drawString(font, before, x, top + 8, MathGuiTheme.MUTED, false);
        graphics.drawString(font, title, x + font.width(before), top + 8, MathGuiTheme.IVORY, false);
        if (cut && mouseX >= x && mouseX < x + room && mouseY >= top + 6 && mouseY < top + 18) {
            List<Component> all = new ArrayList<>(trail.steps().stream().map(Step::name).toList());
            all.add(name);
            setTooltipForNextRenderPass(all.stream().map(Component::getVisualOrderText).toList());
        }
    }

    private void model(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        int x = left + MARGIN;
        int y = top + TOP;
        MathGuiTheme.panel(graphics, x, y, modelWidth, modelHeight());
        if (effect != null) {
            double share = share(partialTick);
            Object pointed = held == Held.NOTHING && overModel(mouseX, mouseY) ? effect.at(mouseX, mouseY, share).orElse(null) : null;
            effect.render(graphics, x + 1, y + 1, modelWidth - 2, modelHeight() - 2, yaw, pitch, zoom, share, pointed, partialTick);
            time(graphics, mouseX, mouseY, EffectWords.caption(scene.effect(), effect, share(0.0F), ""), share, scene.effect().act().phases());
            if (pointed != null) {
                setTooltipForNextRenderPass(EffectWords.about(scene.effect(), effect, pointed).stream().map(Component::getVisualOrderText).toList());
            }
            return;
        }
        Above.Told node = held == Held.NOTHING ? nodeAt(mouseX, mouseY).orElse(null) : null;
        Mark lit = held == Held.NOTHING && node == null ? symbolAt(mouseX, mouseY).orElse(null) : null;
        double now = plays ? Math.min(writing.ticks(), time + partialTick) : time;
        Spot corner = held == Held.NOTHING && node == null ? cornerAt(mouseX, mouseY).or(() -> Optional.ofNullable(lit).map(Mark::spot)).orElse(null) : null;
        boolean over = overWords(mouseX, mouseY);
        SceneModel.Lit pointed = formula.lit(over ? pageX(mouseX) : -1.0D, over ? pageY(mouseY) : -1.0D, corner);
        model.point(node != null ? node.at() : formula.node(over ? pageX(mouseX) : -1.0D, over ? pageY(mouseY) : -1.0D));
        model.render(graphics, x + 1, y + 1, modelWidth - 2, modelHeight() - 2, yaw, pitch, zoom, writing.at(now),
                new SceneModel.Lit(real(pointed.hovered()), real(pointed.chosen()), pointed.reach()), partialTick);
        time(graphics, mouseX, mouseY, caption(), writing.pieces().isEmpty() ? 1.0D : now / writing.ticks(),
                IntStream.range(0, writing.pieces().size()).mapToObj(piece -> writing.start(piece) / writing.ticks()).toList());
        if (node != null) {
            setTooltipForNextRenderPass(FormulaPanel.about(node).stream().flatMap(line -> font.split(line, 200).stream()).toList());
        } else if (lit != null) {
            setTooltipForNextRenderPass(FormulaPanel.told(FormulaPanel.name(lit), scene.gauges(), lit.spot()));
        }
    }

    private void time(GuiGraphics graphics, int mouseX, int mouseY, Component told, double share, List<Double> parts) {
        if (timeBar().render(graphics, font, mouseX, mouseY, told, share, parts)) {
            setTooltipForNextRenderPass(told);
        }
    }

    private void words(GuiGraphics graphics, int mouseX, int mouseY) {
        MathGuiTheme.panel(graphics, wordsX, top + TOP, wordsWidth, wordsHeight());
        graphics.enableScissor(wordsX + 1, top + TOP + 2, wordsX + wordsWidth - 1, top + TOP + wordsHeight() - 2);
        boolean over = overWords(mouseX, mouseY);
        double x = over ? pageX(mouseX) : -1.0D;
        double y = over ? pageY(mouseY) : -1.0D;
        formula.render(graphics, wordsX + PAGE, top + TOP + PAGE - scroll, x, y, held == Held.NOTHING ? cornerAt(mouseX, mouseY).orElse(null) : null);
        formula.tooltip(x, y).ifPresent(this::setTooltipForNextRenderPass);
        graphics.disableScissor();
        scrollbar(graphics);
    }

    private void library(GuiGraphics graphics, int mouseX, int mouseY) {
        MathGuiTheme.panel(graphics, wordsX, top + TOP, wordsWidth, wordsHeight());
        border(graphics, search, wordsWidth - 2 * PAGE, mouseX, mouseY);
        border(graphics, tag, wordsWidth - 2 * PAGE - TAG_BUTTON - 2, mouseX, mouseY);
        graphics.fill(wordsX + 1, footY() - 3, wordsX + wordsWidth - 1, footY() - 2, MathGuiTheme.GRID);
        library.renderFoot(graphics, wordsX + PAGE, footY());
        library.footTooltip(pageX(mouseX), mouseY - footY()).ifPresent(lines -> setTooltipForNextRenderPass(lines.stream().map(Component::getVisualOrderText).toList()));
        boolean over = held == Held.NOTHING && overPage(mouseX, mouseY);
        double x = over ? pageX(mouseX) : -1.0D;
        double y = over ? pageY(mouseY) : -1.0D;
        graphics.enableScissor(wordsX + 1, pageTop() + 2, wordsX + wordsWidth - 1, pageTop() + pageHeight() - 2);
        library.render(graphics, wordsX + PAGE, pageTop() + PAGE - scroll, x, y);
        graphics.disableScissor();
        List<FormattedCharSequence> told = library.tooltip(x, y);
        if (!told.isEmpty()) {
            setTooltipForNextRenderPass(told);
        }
        scrollbar(graphics);
    }

    private static void border(GuiGraphics graphics, @Nullable EditBox field, int fieldWidth, int mouseX, int mouseY) {
        if (field != null) {
            int x = field.getX() - 3;
            int y = field.getY() - 3;
            MathGuiTheme.fillChamfered(graphics, x, y, fieldWidth, 14, MathGuiTheme.SURFACE_DISABLED);
            MathGuiTheme.outlineChamfered(graphics, x, y, fieldWidth, 14, MathGuiTheme.textFieldOutline(field.isFocused(), field.isMouseOver(mouseX, mouseY)));
        }
    }

    private void scrollbar(GuiGraphics graphics) {
        ScrollbarLayout.Geometry bar = bar();
        if (bar.scrollable()) {
            graphics.fill(bar.trackX(), bar.trackY(), bar.trackX() + ScrollbarLayout.VISUAL_WIDTH, bar.trackY() + bar.trackHeight(), MathGuiTheme.SCROLL_TRACK);
            graphics.fill(bar.trackX(), bar.thumbY(), bar.trackX() + ScrollbarLayout.VISUAL_WIDTH, bar.thumbY() + bar.thumbHeight(), MathGuiTheme.TEAL);
        }
    }
}
