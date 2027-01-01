package com.mathmod.item;

import com.mathmod.block.GreatArcs;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.block.SolidPieces;
import com.mathmod.great.GreatProfile;
import com.mathmod.registry.ModBlocks;
import com.mathmod.registry.ModDataComponents;
import com.mathmod.ritual.CavalieriLathe;
import com.mathmod.solid.Node;
import com.mathmod.structure.Blueprint;
import com.mathmod.tables.Ranges;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/** Which stretch of a golden guide somebody looks at: a row of a ruler, a row of a plan with its ends, or a part of an arc. */
public final class BuilderAim {
    /** How much larger than a block its place is for the eye, and how far behind a block that is there it still counts. */
    private static final double SLACK = 0.15D;
    private static final double BEHIND = 0.3D;

    public enum Part { NODE, BAR, BLOCK }

    public record Place(BlockPos pos, Part part) {
    }

    /** What stands at a place. */
    public enum There { RIGHT, EMPTY, TAKEN, UNKNOWN }

    /** @param places in the order in which they are filled */
    public record Stretch(Guide guide, List<Place> places) {
        boolean lacks(Level level) {
            return places.stream().anyMatch(place -> there(level, place) != There.RIGHT);
        }
    }

    /** What a stretch is a part of. */
    public sealed interface Guide {
        /** True while it is still shown to this player. */
        boolean shown(Player player);
    }

    private record Row(RowGuide row) implements Guide {
        @Override
        public boolean shown(Player player) {
            Level level = player.level();
            return BarRow.guide(BarRow.shown(player)).filter(row::equals).isPresent() && Stream.of(row.from(), row.to().orElseThrow()).allMatch(end -> level.isLoaded(end) && BarRow.isEnd(level, end));
        }
    }

    private record Plan(CustomData form, BlueprintGuide guide, BlockPos middle) implements Guide {
        @Override
        public boolean shown(Player player) {
            ItemStack sheet = BlueprintSheets.shownBy(player);
            return form.equals(sheet.get(ModDataComponents.BLUEPRINT.get())) && guide.equals(BlueprintSheets.guide(sheet)) && anchor(player.level(), middle).filter(anchor -> anchor.solid().isEmpty()).isPresent();
        }
    }

    private record Arc(BlockPos middle, GreatProfile profile) implements Guide {
        @Override
        public boolean shown(Player player) {
            return anchor(player.level(), middle).flatMap(RuneAnchorBlockEntity::profile).filter(profile::equals).isPresent();
        }
    }

    private record Seen(Stretch stretch, double far, double off) {
    }

    /** The eyes of a player, and the place where a wall or the reach ends what they see. */
    private record Ray(Vec3 from, Vec3 way, double length) {
        static Ray of(Player player) {
            Level level = player.level();
            Vec3 from = player.getEyePosition();
            Vec3 way = player.getLookAngle();
            double length = 0.0D;
            // A look never loads terrain.
            while (length < Ranges.BUILDER_REACH.count() && level.isLoaded(BlockPos.containing(from.add(way.scale(length + 1.0D))))) {
                length++;
            }
            HitResult wall = level.clip(new ClipContext(from, from.add(way.scale(length)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
            return new Ray(from, way, wall.getType() == HitResult.Type.MISS ? length : wall.getLocation().distanceTo(from) + BEHIND);
        }

        /** Blocks to a place, or nothing when the look misses it. */
        Optional<Double> to(BlockPos pos) {
            AABB box = new AABB(pos).inflate(SLACK);
            return box.contains(from) ? Optional.of(0.0D) : box.clip(from, from.add(way.scale(length))).map(from::distanceTo);
        }

        double off(Vec3 point) {
            Vec3 there = point.subtract(from);
            return there.distanceTo(way.scale(there.dot(way)));
        }
    }

    private BuilderAim() {
    }

    /** The nearest one that lacks something. Where two of them meet, the one whose middle is nearer to the look. */
    public static Optional<Stretch> of(Player player) {
        Level level = player.level();
        Ray ray = Ray.of(player);
        List<Seen> seen = new ArrayList<>();
        row(player).ifPresent(stretch -> look(level, ray, stretch, seen));
        plan(player).forEach(stretch -> look(level, ray, stretch, seen));
        arcs(player).forEach(anchor -> arc(level, ray, anchor).ifPresent(seen::add));
        return seen.stream().min(Comparator.comparingDouble(Seen::far).thenComparingDouble(Seen::off)).map(Seen::stretch);
    }

    private static void look(Level level, Ray ray, Stretch stretch, List<Seen> seen) {
        stretch.places().stream().flatMap(place -> ray.to(place.pos()).stream()).min(Comparator.naturalOrder()).filter(far -> stretch.lacks(level)).ifPresent(far -> {
            Vec3 middle = stretch.places().getFirst().pos().getCenter().lerp(stretch.places().getLast().pos().getCenter(), 0.5D);
            seen.add(new Seen(stretch, far, ray.off(middle)));
        });
    }

    private static Optional<Stretch> row(Player player) {
        return BarRow.guide(BarRow.shown(player)).filter(guide -> !guide.waits()).map(Row::new).filter(row -> row.shown(player)).map(row -> {
            BlockPos from = row.row().from();
            BlockPos to = row.row().to().orElseThrow();
            return new Stretch(row, Node.between(new Node(0, 0, 0), new Node(to.getX() - from.getX(), to.getY() - from.getY(), to.getZ() - from.getZ())).stream()
                    .map(node -> new Place(SolidPieces.place(from, node), Part.BAR)).toList());
        }).filter(stretch -> !stretch.places().isEmpty());
    }

    private static List<Stretch> plan(Player player) {
        ItemStack sheet = BlueprintSheets.shownBy(player);
        BlueprintGuide guide = BlueprintSheets.guide(sheet);
        BlockPos middle = guide.anchor().filter(at -> at.dimension().equals(player.level().dimension())).map(GlobalPos::pos).orElse(null);
        Blueprint form = middle == null ? null : BlueprintSheets.shown(sheet).filter(Blueprint::isPiece).orElse(null);
        if (form == null) {
            return List.of();
        }
        Plan plan = new Plan(sheet.get(ModDataComponents.BLUEPRINT.get()), guide, middle);
        return !plan.shown(player) ? List.of() : form.edges().stream().map(edge -> new Stretch(plan, Stream.of(Stream.of(new Place(SolidPieces.place(middle, edge.from()), Part.NODE)),
                // Two rows may cross, and a node of the piece is never a bar.
                edge.row().stream().filter(bar -> !form.nodes().contains(bar)).map(bar -> new Place(SolidPieces.place(middle, bar), Part.BAR)),
                Stream.of(new Place(SolidPieces.place(middle, edge.to()), Part.NODE))).flatMap(any -> any).toList())).toList();
    }

    /** Anchors whose outline is only a guide. A red one cannot be built. */
    private static List<RuneAnchorBlockEntity> arcs(Player player) {
        List<RuneAnchorBlockEntity> found = new ArrayList<>();
        BlockPos pos = player.blockPosition();
        int reach = Ranges.BUILDER_REACH.count() + GreatProfile.MOST_ACROSS;
        for (int x = SectionPos.blockToSectionCoord(pos.getX() - reach); x <= SectionPos.blockToSectionCoord(pos.getX() + reach); x++) {
            for (int z = SectionPos.blockToSectionCoord(pos.getZ() - reach); z <= SectionPos.blockToSectionCoord(pos.getZ() + reach); z++) {
                LevelChunk chunk = player.level().getChunkSource().getChunkNow(x, z);
                if (chunk != null) {
                    chunk.getBlockEntities().values().stream().filter(RuneAnchorBlockEntity.class::isInstance).map(RuneAnchorBlockEntity.class::cast)
                            .filter(anchor -> anchor.profile().filter(profile -> !profile.stands() && profile.passes()).isPresent()).forEach(found::add);
                }
            }
        }
        return found;
    }

    /** The blocks that lack, nearest to the one that is looked at, as many as one use takes. */
    private static Optional<Seen> arc(Level level, Ray ray, RuneAnchorBlockEntity anchor) {
        GreatProfile profile = anchor.profile().orElseThrow();
        BlockPos middle = anchor.getBlockPos();
        List<BlockPos> all = profile.cells().stream().map(cell -> GreatArcs.place(middle, profile, cell)).toList();
        BlockPos at = all.stream().filter(pos -> ray.to(pos).isPresent()).min(Comparator.comparingDouble(pos -> ray.to(pos).orElseThrow())).orElse(null);
        if (at == null) {
            return Optional.empty();
        }
        List<Place> lacks = all.stream().map(pos -> new Place(pos, Part.BLOCK)).filter(place -> there(level, place) != There.RIGHT).toList();
        // On a part that is there, the look goes on to the nearest end of it, and not to both.
        BlockPos start = lacks.stream().map(Place::pos).min(Comparator.comparingDouble((BlockPos pos) -> pos.distSqr(at)).thenComparing(pos -> pos)).orElse(at);
        List<Place> places = lacks.stream()
                .sorted(Comparator.comparingDouble((Place place) -> place.pos().distSqr(start)).thenComparing(Place::pos)).limit(Ranges.BUILDER_ARC.count())
                .sorted(Comparator.comparingInt((Place place) -> place.pos().getY()).thenComparing(Place::pos)).toList();
        return places.isEmpty() ? Optional.empty() : Optional.of(new Seen(new Stretch(new Arc(middle, profile), places), ray.to(at).orElseThrow(), ray.off(at.getCenter())));
    }

    private static Optional<RuneAnchorBlockEntity> anchor(Level level, BlockPos pos) {
        return level.isLoaded(pos) && level.getBlockEntity(pos) instanceof RuneAnchorBlockEntity anchor ? Optional.of(anchor) : Optional.empty();
    }

    public static There there(Level level, Place place) {
        BlockPos pos = place.pos();
        if (!level.isLoaded(pos)) {
            return There.UNKNOWN;
        }
        BlockState state = level.getBlockState(pos);
        return switch (place.part()) {
            case NODE -> SolidPieces.isNode(state);
            // A path also takes mineral bars, and a row may be an edge of a piece that stands.
            case BAR -> state.is(ModBlocks.CHALK_BAR.get()) || state.is(ModBlocks.MINERAL_BAR.get()) || state.is(ModBlocks.SOLID_PIECE.get());
            case BLOCK -> GreatArcs.fits(level, pos, state);
        } ? There.RIGHT : CavalieriLathe.empty(level, pos) ? There.EMPTY : There.TAKEN;
    }
}
