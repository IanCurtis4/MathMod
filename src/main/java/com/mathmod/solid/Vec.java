package com.mathmod.solid;

/** An arrow in space. */
public record Vec(double x, double y, double z) {
    static final Vec ZERO = new Vec(0.0D, 0.0D, 0.0D);

    Vec plus(Vec other) {
        return new Vec(x + other.x, y + other.y, z + other.z);
    }

    Vec minus(Vec other) {
        return plus(other.times(-1.0D));
    }

    Vec times(double by) {
        return new Vec(x * by, y * by, z * by);
    }

    double dot(Vec other) {
        return x * other.x + y * other.y + z * other.z;
    }

    Vec cross(Vec other) {
        return new Vec(y * other.z - z * other.y, z * other.x - x * other.z, x * other.y - y * other.x);
    }

    public double length() {
        return Math.sqrt(dot(this));
    }

    Vec unit() {
        double length = length();
        return length < 1.0E-9D ? ZERO : times(1.0D / length);
    }

    double angleTo(Vec other) {
        return Math.acos(Math.clamp(unit().dot(other.unit()), -1.0D, 1.0D));
    }
}
