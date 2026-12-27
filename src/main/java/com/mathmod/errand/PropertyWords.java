package com.mathmod.errand;

import com.mathmod.program.ProgramMessageComponents;
import com.mathmod.tables.Property;
import com.mathmod.tables.PropertyTable;
import net.minecraft.network.chat.Component;

/** A property in words, from what its file says. */
public final class PropertyWords {
    private static final String KEY = "property.mathmod.way.";
    private static final double MINUTE = 60.0D;

    private PropertyWords() {
    }

    /** Its id for one that is gone. */
    public static Component name(String id) {
        return PropertyTable.find(id).map(PropertyWords::name).orElseGet(() -> Component.literal(id));
    }

    public static Component name(Property property) {
        return Component.translatable(property.name());
    }

    /** What the most of it does. */
    public static Component does(Property property) {
        Component does = Component.translatable(KEY + property.way().id(), ProgramMessageComponents.number(property.way() == Property.Way.GROWTH ? property.most() / MINUTE : property.most()));
        return property.harms() ? Component.translatable("property.mathmod.harms", does) : does;
    }

    /** What it reads, for a list. */
    public static Component reads(Property property) {
        return Component.translatable(KEY + property.way().id() + ".read");
    }

    /** What an amount of one that happens at once is. */
    public static Component amount(Property property, double amount) {
        return Component.translatable(KEY + property.way().id() + ".amount", ProgramMessageComponents.number(property.way() == Property.Way.GROWTH ? amount / MINUTE : amount));
    }
}
