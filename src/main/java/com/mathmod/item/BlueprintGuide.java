package com.mathmod.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.GlobalPos;

import java.util.Optional;

/**
 * How a sheet with a form shows it.
 *
 * @param anchor   where, or nothing while it is rolled up
 * @param quarters quarter turns, clockwise from above
 * @param times    how many times as large as the work it was taken from
 */
public record BlueprintGuide(Optional<GlobalPos> anchor, int quarters, int times) {
    public static final BlueprintGuide NONE = new BlueprintGuide(Optional.empty(), 0, 1);
    public static final Codec<BlueprintGuide> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            GlobalPos.CODEC.optionalFieldOf("anchor").forGetter(BlueprintGuide::anchor),
            Codec.intRange(0, 3).optionalFieldOf("quarters", 0).forGetter(BlueprintGuide::quarters),
            Codec.intRange(1, 8).optionalFieldOf("times", 1).forGetter(BlueprintGuide::times)).apply(instance, BlueprintGuide::new));

    public boolean isAt(GlobalPos pos) {
        return anchor.filter(pos::equals).isPresent();
    }

    BlueprintGuide at(GlobalPos pos) {
        return new BlueprintGuide(Optional.of(pos), isAt(pos) ? (quarters + 1) % 4 : quarters, times);
    }

    BlueprintGuide times(int next) {
        return new BlueprintGuide(anchor, quarters, next);
    }

    BlueprintGuide rolledUp() {
        return new BlueprintGuide(Optional.empty(), quarters, times);
    }
}
