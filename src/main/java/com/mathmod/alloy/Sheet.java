package com.mathmod.alloy;

import com.mathmod.runes.RuneAspect;

import java.util.Optional;

/**
 * What a material is like. It says nothing about what a material pays: only the list of materials does.
 *
 * @param density     how heavy, as iron is 7.8
 * @param strength    how much it takes before it gives way, as iron is 8
 * @param brittleness from 0 to 1
 * @param elasticity  from 0 to 1
 * @param heat        how hot it may get
 * @param magic       how much magic it takes
 * @param aspect      the kind of magic that is at home in it
 * @param color       of the metal, without alpha
 */
public record Sheet(double density, double strength, double brittleness, double elasticity, double heat, double magic, Optional<RuneAspect> aspect, int color) {
    public static final double MOST = 64.0D;

    public Sheet {
        if (!within(density, MOST) || !within(strength, MOST) || !within(brittleness, 1.0D) || !within(elasticity, 1.0D) || !within(heat, MOST) || !within(magic, MOST)) {
            throw new IllegalArgumentException("A sheet goes from 0 to " + MOST + ", or to 1 for brittleness and elasticity");
        }
        color &= 0xFFFFFF;
    }

    private static boolean within(double value, double most) {
        return value >= 0.0D && value <= most;
    }
}
