package com.mathmod.errand;

import com.mathmod.MathMod;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.energy.EnergyStorage;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class RefinerGameTests {
    private RefinerGameTests() {
    }

    /** No block of the game holds energy, so two batteries stand for those of other mods. One gives only a little at a time. */
    @GameTest(template = "empty")
    public static void aDiscBurnsEnergy(GameTestHelper helper) {
        EnergyStorage slow = new EnergyStorage(60_000, 1_000, 1_000, 60_000);
        EnergyStorage other = new EnergyStorage(60_000, 60_000, 60_000, 10_000);
        List<Vessel> both = List.of(new Vessel.Battery(slow), new Vessel.Battery(other));
        helper.assertTrue(Refiner.burn(both, 64_000, true) && slow.getEnergyStored() == 60_000, "asking takes nothing");
        helper.assertTrue(Refiner.burn(both, 64_000, false) && slow.getEnergyStored() + other.getEnergyStored() == 6_000, "both pay together: " + slow.getEnergyStored());
        helper.assertTrue(!Refiner.burn(both, 64_000, true) && !Refiner.burn(both, 64_000, false), "there is too little left");
        helper.assertTrue(slow.getEnergyStored() + other.getEnergyStored() == 6_000, "and what there is stays: " + other.getEnergyStored());
        helper.assertTrue(!Refiner.burn(List.of(), 64_000, true), "without a battery there is no heat");
        helper.succeed();
    }
}
