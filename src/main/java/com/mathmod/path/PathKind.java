package com.mathmod.path;

/** What goes along a line out of a circle. */
public enum PathKind {
    /** The pushes of the circle, which a touch on its Anchor starts. */
    PUSH,
    /** The states that an altar around the Anchor keeps, while that altar is lit. */
    STATE,
    /** Nothing goes along it, but a network, or a circle that counts, takes the whole line for <em>here</em>. */
    PLACE
}
