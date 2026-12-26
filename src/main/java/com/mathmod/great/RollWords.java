package com.mathmod.great;

import com.mathmod.scene.PieceLinks;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;

/** Says who signed a Roll. */
public final class RollWords {
    public static final String KEY = GreatWords.KEY + "roll.";
    public static final String TITLE = GreatWords.KEY + "roll";

    private RollWords() {
    }

    /** One line for each person. The lines that the reader can take away are tied to their signatures. */
    public static List<Component> describe(Roll roll, ServerPlayer reader) {
        List<Component> lines = new ArrayList<>();
        lines.add(count(roll));
        for (Roll.Signature signature : roll.signatures()) {
            boolean owns = roll.owns(signature.id());
            Component line = Component.translatable(KEY + (owns ? "owner" : "signature"), signature.name());
            lines.add(roll.owns(reader.getUUID()) ? PieceLinks.signature(signature.id(), line) : line);
        }
        lines.add(Component.translatable(KEY + (roll.owns(reader.getUUID()) ? "erase_hint" : roll.has(reader.getUUID()) ? "signed_hint" : "sign_hint")));
        if (!roll.isEmpty()) {
            lines.add(Component.translatable(KEY + "use_hint"));
        }
        return lines;
    }

    public static Component count(Roll roll) {
        return roll.isEmpty() ? Component.translatable(KEY + "empty") : Component.translatable(KEY + "count", roll.signatures().size(), Roll.MOST);
    }
}
