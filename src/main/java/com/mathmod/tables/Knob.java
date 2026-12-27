package com.mathmod.tables;

/** One number of a balance file. The number itself is only in the file. What is fixed here is how far a file may change it. */
public interface Knob {
    /** The group and the field, as {@code lathe.points_per_payment}. */
    String path();

    double least();

    double most();

    boolean whole();

    int ordinal();

    default String group() {
        return path().substring(0, path().indexOf('.'));
    }

    default String field() {
        return path().substring(path().indexOf('.') + 1);
    }
}
