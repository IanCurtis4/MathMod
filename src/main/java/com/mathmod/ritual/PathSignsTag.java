package com.mathmod.ritual;

import com.mathmod.figure.ChalkFigure.Cell;
import com.mathmod.drawing.Sign;
import com.mathmod.path.PathSigns;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** How the symbols of a path are saved. */
final class PathSignsTag {
    private PathSignsTag() {
    }

    static CompoundTag save(PathSigns signs) {
        CompoundTag tag = new CompoundTag();
        tag.putIntArray("here", numbers(List.of(signs.here())));
        if (signs.refined() != null) {
            tag.putIntArray("refined", numbers(List.of(signs.refined())));
        }
        tag.putIntArray("first", numbers(signs.first()));
        ListTag gates = new ListTag();
        signs.gates().forEach((cell, sign) -> {
            CompoundTag one = new CompoundTag();
            one.putIntArray("at", numbers(List.of(cell)));
            one.putString("sign", sign.id());
            gates.add(one);
        });
        tag.put("gates", gates);
        tag.putIntArray("circle", numbers(signs.circle()));
        tag.putDouble("radius", signs.radius());
        return tag;
    }

    static PathSigns load(CompoundTag tag) {
        Map<Cell, Sign> gates = new HashMap<>();
        for (Tag any : tag.getList("gates", Tag.TAG_COMPOUND)) {
            CompoundTag one = (CompoundTag) any;
            Sign.fromId(one.getString("sign")).ifPresent(sign -> cells(one.getIntArray("at")).forEach(cell -> gates.put(cell, sign)));
        }
        return new PathSigns(cells(tag.getIntArray("here")).stream().findFirst().orElse(new Cell(0, 0)), cells(tag.getIntArray("refined")).stream().findFirst().orElse(null),
                cells(tag.getIntArray("first")), gates, cells(tag.getIntArray("circle")), tag.getDouble("radius"));
    }

    private static int[] numbers(Collection<Cell> cells) {
        return cells.stream().flatMapToInt(cell -> java.util.stream.IntStream.of(cell.x(), cell.z())).toArray();
    }

    private static Set<Cell> cells(int[] numbers) {
        return java.util.stream.IntStream.range(0, numbers.length / 2).mapToObj(i -> new Cell(numbers[2 * i], numbers[2 * i + 1])).collect(Collectors.toSet());
    }
}
