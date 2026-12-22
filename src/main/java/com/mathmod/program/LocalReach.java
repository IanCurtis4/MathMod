package com.mathmod.program;

import com.mathmod.dimension.DimensionConstants;
import com.mathmod.dimension.RangeEnvelope;
import com.mathmod.runes.ProgramGraph;
import com.mathmod.runes.RuneRegistry;

import java.util.List;

/** A reach written in the proof and what it becomes in the dimension. It never changes the cost. */
public record LocalReach(String nodeId, String runeId, RangeEnvelope envelope, double written, double local) {
    /** Known reaches that differ here. One calculated from the world is only known during the cast. */
    public static List<LocalReach> of(ProgramGraph graph, RuneRegistry registry, DimensionConstants constants) {
        return ProgramSaturationAnalyzer.reaches(graph, registry, constants).stream()
                .filter(reach -> Double.compare(reach.written(), reach.local()) != 0)
                .toList();
    }
}
