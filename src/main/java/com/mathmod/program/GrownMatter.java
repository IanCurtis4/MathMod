package com.mathmod.program;

import com.mathmod.runes.ProgramGraph;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** The regions that a talisman turns into blocks, larger because it is cast inside of a Lathe. */
final class GrownMatter {
    /** The most blocks that one proof shapes, however large it gets. */
    static final int MAX_BLOCKS = 128;
    private static final Set<String> SHAPERS = Set.of("mathmod:materialize_construct", "mathmod:fill_region");

    private GrownMatter() {
    }

    static boolean shapedBy(ProgramGraph graph) {
        return graph.nodes().stream().anyMatch(node -> SHAPERS.contains(node.runeId()));
    }

    /** The region in every size that may be tried, the largest first and the one that the proof says last. */
    static List<SpatialRegion> sizes(SpatialRegion region, double times) {
        List<SpatialRegion> sizes = new ArrayList<>();
        for (double size = times; size > 1.0D; size = Math.ceil(size) - 1.0D) {
            sizes.add(new GrownSpatialRegion(region, region.bounds().getCenter(), size));
        }
        sizes.add(region);
        return sizes;
    }
}

/** A region that is some times larger in every direction, around its middle. */
record GrownSpatialRegion(SpatialRegion region, Vec3 middle, double times) implements SpatialRegion {
    @Override
    public boolean contains(Vec3 position) {
        return region.contains(middle.add(position.subtract(middle).scale(1.0D / times)));
    }

    @Override
    public AABB bounds() {
        AABB bounds = region.bounds();
        return new AABB(grown(new Vec3(bounds.minX, bounds.minY, bounds.minZ)), grown(new Vec3(bounds.maxX, bounds.maxY, bounds.maxZ)));
    }

    private Vec3 grown(Vec3 corner) {
        return middle.add(corner.subtract(middle).scale(times));
    }
}
