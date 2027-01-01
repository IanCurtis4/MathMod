package com.mathmod.client;

import java.util.ArrayList;
import java.util.List;

public final class PatchouliPreviewMatrix {
    private static final List<Target> TARGETS = buildTargets();

    private PatchouliPreviewMatrix() {
    }

    public static List<Target> targets() {
        return TARGETS;
    }

    private static List<Target> buildTargets() {
        List<Target> targets = new ArrayList<>();
        addEntry(targets, "basics/can_i_make_spell", 10);
        addEntry(targets, "basics/current_state", 2);
        addEntry(targets, "basics/documentation_track", 1);
        addEntry(targets, "basics/field_ledger", 5);
        addEntry(targets, "basics/world_anchors", 7);
        addEntry(targets, "lore/convergence", 2);
        addEntry(targets, "lore/bound_measure", 2);
        addEntry(targets, "lore/cartographer_chests", 2);
        addEntry(targets, "lore/field_fragments", 4);
        addEntry(targets, "lore/four_witnesses", 2);
        addEntry(targets, "lore/ledger_of_remainders", 2);
        addEntry(targets, "lore/mathemagician", 6);
        addEntry(targets, "lore/parallel_proofs", 2);
        addEntry(targets, "lore/three_sides", 2);
        addEntry(targets, "lore/divided_string", 2);
        addEntry(targets, "lore/well_at_noon", 2);
        addEntry(targets, "lore/slice_by_slice", 2);
        addEntry(targets, "lore/small_ruins", 3);
        addEntry(targets, "lore/great_ruins", 4);
        addEntry(targets, "lore/runes_and_types", 2);
        addEntry(targets, "lore/rotated_horizon", 2);
        addEntry(targets, "lore/weighted_gathering", 2);
        addEntry(targets, "lore/witnesses", 6);
        addEntry(targets, "programming/beta_theorems", 8);
        addEntry(targets, "programming/budget", 2);
        addEntry(targets, "programming/alchemical_effects", 18);
        addEntry(targets, "programming/coordinate_frames", 3);
        addEntry(targets, "programming/custom_programmer", 8);
        addEntry(targets, "programming/kubejs", 15);
        addEntry(targets, "programming/mathematical_runes", 10);
        addEntry(targets, "programming/metamagic", 10);
        addEntry(targets, "programming/movement_raycast", 2);
        addEntry(targets, "programming/regions", 4);
        addEntry(targets, "programming/constructs", 6);
        addEntry(targets, "programming/undoing_blocks", 5);
        addEntry(targets, "programming/sealing_blocks", 9);
        addEntry(targets, "programming/physical_profiles", 6);
        addEntry(targets, "programming/resource_costs", 9);
        addEntry(targets, "programming/safety", 2);
        addEntry(targets, "programming/serialization", 1);
        addEntry(targets, "programming/target_queries", 4);
        addEntry(targets, "programming/typed_graphs", 4);
        addEntry(targets, "programming/inspector", 4);
        addEntry(targets, "environment/correspondence", 5);
        addEntry(targets, "environment/local_constants", 6);
        addEntry(targets, "environment/remainder", 7);
        addEntry(targets, "environment/chalk_lines", 19);
        addEntry(targets, "environment/chalk_window", 7);
        addEntry(targets, "environment/ciphers", 12);
        addEntry(targets, "environment/constructions", 26);
        addEntry(targets, "environment/solids", 44);
        addEntry(targets, "environment/solid_choir", 6);
        addEntry(targets, "environment/paths", 12);
        addEntry(targets, "environment/circles", 22);
        addEntry(targets, "environment/order", 6);
        addEntry(targets, "environment/luck", 6);
        addEntry(targets, "environment/experiments", 20);
        addEntry(targets, "environment/pocket_instruments", 10);
        addEntry(targets, "environment/dyed_chalk", 10);
        addEntry(targets, "environment/plans", 6);
        addEntry(targets, "environment/plotter", 8);
        addEntry(targets, "environment/tracer", 10);
        addEntry(targets, "environment/builder", 6);
        addEntry(targets, "environment/altar", 8);
        addEntry(targets, "rituals/ritual_scene", 14);
        addEntry(targets, "rituals/correspondence_altar", 8);
        addEntry(targets, "rituals/triangulation", 8);
        addEntry(targets, "rituals/harmonic_choir", 8);
        addEntry(targets, "rituals/eratosthenes_gnomon", 8);
        addEntry(targets, "rituals/cavalieri_lathe", 10);
        addEntry(targets, "rituals/network_center", 10);
        addEntry(targets, "rituals/network_logic", 17);
        addEntry(targets, "rituals/network_recipes", 5);
        addEntry(targets, "rituals/network_blocks", 9);
        addEntry(targets, "rituals/magic_house", 5);
        addEntry(targets, "rituals/network_senses", 8);
        addEntry(targets, "rituals/network_union", 4);
        addEntry(targets, "rituals/block_haul", 6);
        addEntry(targets, "rituals/block_turn", 6);
        addEntry(targets, "rituals/folded_sheet", 6);
        addEntry(targets, "rituals/hour_of_day", 4);
        addEntry(targets, "rituals/disc", 8);
        addEntry(targets, "rituals/melting", 10);
        addEntry(targets, "rituals/engine", 7);
        addEntry(targets, "rituals/heat_and_light", 7);
        addEntry(targets, "rituals/great_figures", 16);
        addEntry(targets, "rituals/chambers", 8);
        addEntry(targets, "rituals/drill", 6);
        addEntry(targets, "rituals/descent", 6);
        addEntry(targets, "roadmap/epics", 2);
        return List.copyOf(targets);
    }

    private static void addEntry(List<Target> targets, String entryId, int pageCount) {
        for (int page = 0; page < pageCount; page += 2) {
            targets.add(new Target(
                    entryId,
                    page,
                    "patchouli-matrix-" + entryId.replace('/', '-') + "-p" + page
            ));
        }
    }

    public record Target(String entryId, int page, String screenshotId) {
        public Target {
            if (entryId == null || entryId.isBlank()) {
                throw new IllegalArgumentException("Patchouli entry id cannot be blank");
            }
            if (page < 0 || page % 2 != 0) {
                throw new IllegalArgumentException("Patchouli preview pages must begin a spread");
            }
            if (screenshotId == null || screenshotId.isBlank()) {
                throw new IllegalArgumentException("Patchouli screenshot id cannot be blank");
            }
        }
    }
}
