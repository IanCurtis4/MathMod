package com.mathmod.item;

import com.mathmod.drawing.Shape;
import com.mathmod.registry.ModAttachments;
import com.mojang.serialization.Codec;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** The figures that a player has built side by side with the ruler, and that the compass now draws at once for them. */
public record LearnedShapes(List<Shape> shapes) {
    public static final LearnedShapes NONE = new LearnedShapes(List.of());
    /** A figure that this version does not know is left out. */
    public static final Codec<LearnedShapes> CODEC = Codec.STRING.listOf().xmap(
            ids -> new LearnedShapes(ids.stream().map(Shape::fromId).flatMap(Optional::stream).toList()),
            learned -> learned.shapes.stream().map(Shape::id).toList());

    public LearnedShapes {
        shapes = Shape.ALL.stream().filter(shapes::contains).toList();
    }

    public static LearnedShapes of(Player player) {
        return player.getData(ModAttachments.LEARNED_SHAPES);
    }

    /** False when the player knew it. */
    public static boolean learn(Player player, Shape shape) {
        LearnedShapes known = of(player);
        if (known.shapes.contains(shape)) {
            return false;
        }
        List<Shape> next = new ArrayList<>(known.shapes);
        next.add(shape);
        player.setData(ModAttachments.LEARNED_SHAPES, new LearnedShapes(next));
        return true;
    }

    /** The one after a figure, or empty after the last one. {@code null} is the circle, which comes before all of them. */
    Optional<Shape> after(@Nullable Shape shape) {
        int next = shape == null ? 0 : shapes.indexOf(shape) + 1;
        return next < shapes.size() ? Optional.of(shapes.get(next)) : Optional.empty();
    }
}
