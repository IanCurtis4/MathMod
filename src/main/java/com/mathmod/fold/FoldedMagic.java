package com.mathmod.fold;

import com.mathmod.cipher.Cipher;
import com.mathmod.cipher.FunctionCodec;
import com.mathmod.drawing.ChalkFunction;
import com.mathmod.drawing.CircleReading;
import com.mathmod.registry.ModDataComponents;
import com.mathmod.registry.ModItems;
import com.mathmod.ritual.FoldedSolid;
import com.mathmod.ritual.Ritual;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * What a folded sheet carries: a magic that a place has already paid, to be cast once and anywhere. What it says is kept as a
 * Cipher keeps it. The rest is what only the place could give.
 *
 * @param ritual   the ritual around the Anchor, or nothing for a circle by itself
 * @param cipher   the one that stood there, with what it said then
 * @param function what the circle said, when it was no Cipher
 * @param gain     how many times stronger a choir makes the waves, or 1
 * @param home     the corner that a triangulation goes back to
 * @param solid    what a Lathe puts up, which has no words
 */
public record FoldedMagic(Optional<Ritual> ritual, Optional<Cipher> cipher, Optional<ChalkFunction> function, double gain, Optional<GlobalPos> home, Optional<FoldedSolid> solid) {
    private static final Codec<Integer> KNOWN_VERSION = Codec.INT.validate(version -> version == 1 ? DataResult.success(version) : DataResult.error(() -> "A folded sheet of version " + version));
    private static final Codec<Ritual> RITUAL = Codec.STRING.comapFlatMap(name -> Arrays.stream(Ritual.values()).filter(ritual -> id(ritual).equals(name)).findFirst()
            .map(DataResult::success).orElseGet(() -> DataResult.error(() -> "Unknown ritual: " + name)), FoldedMagic::id);
    private static final Codec<FoldedMagic> CODEC = RecordCodecBuilder.<FoldedMagic>create(magic -> magic.group(
            KNOWN_VERSION.fieldOf("version").forGetter(any -> 1),
            RITUAL.optionalFieldOf("ritual").forGetter(FoldedMagic::ritual),
            Cipher.CODEC.optionalFieldOf("cipher").forGetter(FoldedMagic::cipher),
            FunctionCodec.CODEC.optionalFieldOf("function").forGetter(FoldedMagic::function),
            Codec.doubleRange(1.0D, 16.0D).optionalFieldOf("gain", 1.0D).forGetter(FoldedMagic::gain),
            GlobalPos.CODEC.optionalFieldOf("home").forGetter(FoldedMagic::home),
            FoldedSolid.CODEC.optionalFieldOf("solid").forGetter(FoldedMagic::solid)
    ).apply(magic, (version, ritual, cipher, function, gain, home, solid) -> new FoldedMagic(ritual, cipher, function, gain, home, solid)))
            .validate(magic -> magic.isWhole() ? DataResult.success(magic) : DataResult.error(() -> "A folded sheet that says nothing"));

    private static final int KEPT = 64;
    /** A tooltip reads the same sheet at every frame. */
    private static final Map<CustomData, Optional<FoldedMagic>> READ = new LinkedHashMap<>(16, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<CustomData, Optional<FoldedMagic>> eldest) {
            return size() > KEPT;
        }
    };

    private static String id(Ritual ritual) {
        return ritual.name().toLowerCase(Locale.ROOT);
    }

    private boolean isWhole() {
        return is(Ritual.LATHE) ? solid.isPresent() : (cipher.isPresent() || function.isPresent()) && (home.isPresent() || !is(Ritual.TRIANGULATION));
    }

    public boolean is(Ritual one) {
        return ritual.filter(one::equals).isPresent();
    }

    /** What it says, as the Anchor read it. Empty for a solid. */
    public Optional<CircleReading> reading() {
        // The reader of a Cipher keeps all that a function says, and nobody sees this one.
        return cipher.or(() -> function.map(said -> new Cipher("folded", "folded", "", Optional.empty(), List.of(), said))).map(said -> said.reading(false));
    }

    // ---- on a sheet

    /** A Cipher that nobody folded at an Anchor, as a villager sells it. What it asks has the answers that it came with. */
    public static Optional<ItemStack> sheet(Cipher cipher) {
        ItemStack sheet = new ItemStack(ModItems.RITUAL_SHEET.get());
        Cipher closed = new Cipher(cipher.id(), cipher.name(), cipher.author(), cipher.drawn(), List.of(), cipher.function());
        return new FoldedMagic(Optional.empty(), Optional.of(closed), Optional.empty(), 1.0D, Optional.empty(), Optional.empty()).write(sheet)
                ? Optional.of(sheet) : Optional.empty();
    }

    /** True for a sheet with a magic, also for one that this version cannot read. */
    public static boolean isOn(ItemStack stack) {
        return stack.has(ModDataComponents.FOLDED_MAGIC.get());
    }

    public static Optional<FoldedMagic> on(ItemStack stack) {
        CustomData saved = stack.get(ModDataComponents.FOLDED_MAGIC.get());
        if (saved == null) {
            return Optional.empty();
        }
        synchronized (READ) {
            Optional<FoldedMagic> known = READ.get(saved);
            if (known != null) {
                return known;
            }
        }
        Optional<FoldedMagic> magic = CODEC.parse(NbtOps.INSTANCE, saved.copyTag()).result();
        synchronized (READ) {
            READ.put(saved, magic);
        }
        return magic;
    }

    /** Writes it on a sheet. False when it does not come back as it was, so nobody pays for something that is lost. */
    boolean write(ItemStack sheet) {
        CompoundTag tag = CODEC.encodeStart(NbtOps.INSTANCE, this).result().filter(CompoundTag.class::isInstance).map(CompoundTag.class::cast).orElse(null);
        if (tag == null) {
            return false;
        }
        sheet.set(ModDataComponents.FOLDED_MAGIC.get(), CustomData.of(tag));
        return on(sheet).filter(this::equals).isPresent();
    }
}
