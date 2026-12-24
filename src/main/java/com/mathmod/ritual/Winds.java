package com.mathmod.ritual;

/** The eight directions of the map, by the names that the messages give them. */
final class Winds {
    private static final String[] CLOCKWISE = {"north", "northeast", "east", "southeast", "south", "southwest", "west", "northwest"};

    private Winds() {
    }

    static String of(double east, double south) {
        double turn = Math.toDegrees(Math.atan2(east, -south));
        return CLOCKWISE[Math.floorMod(Math.round((float) turn / 45.0F), CLOCKWISE.length)];
    }
}
