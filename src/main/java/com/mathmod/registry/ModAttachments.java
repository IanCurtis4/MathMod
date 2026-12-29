package com.mathmod.registry;

import com.mathmod.cipher.CipherBook;
import com.mathmod.MathMod;
import com.mathmod.block.GnomonClock;
import com.mathmod.item.ChalkPieces;
import com.mathmod.item.LearnedShapes;
import com.mathmod.knowledge.Notebook;
import com.mathmod.knowledge.PlayerKnowledge;
import com.mathmod.library.RitualTags;
import com.mathmod.program.CatalystWear;
import com.mojang.serialization.Codec;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class ModAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, MathMod.MOD_ID);

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<PlayerKnowledge>> PLAYER_KNOWLEDGE =
            ATTACHMENTS.register("player_knowledge", () -> AttachmentType.builder(PlayerKnowledge::empty)
                    .serialize(PlayerKnowledge.CODEC)
                    .copyOnDeath()
                    .sync(
                            (holder, receivingPlayer) -> holder == receivingPlayer,
                            ByteBufCodecs.fromCodecWithRegistries(PlayerKnowledge.CODEC)
                    )
                    .build());

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<CatalystWear>> CATALYST_WEAR =
            ATTACHMENTS.register("catalyst_wear", () -> AttachmentType.builder(CatalystWear::empty)
                    .serialize(CatalystWear.CODEC)
                    .copyOnDeath()
                    .sync(
                            (holder, receivingPlayer) -> holder == receivingPlayer,
                            ByteBufCodecs.fromCodecWithRegistries(CatalystWear.CODEC)
                    )
                    .build());

    /** The figures that the compass of this player draws at once. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<LearnedShapes>> LEARNED_SHAPES =
            ATTACHMENTS.register("learned_shapes", () -> AttachmentType.builder(() -> LearnedShapes.NONE)
                    .serialize(LearnedShapes.CODEC)
                    .copyOnDeath()
                    .sync(
                            (holder, receivingPlayer) -> holder == receivingPlayer,
                            ByteBufCodecs.fromCodecWithRegistries(LearnedShapes.CODEC)
                    )
                    .build());

    /** What a player tried with circles, and what that showed. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Notebook>> NOTEBOOK =
            ATTACHMENTS.register("notebook", () -> AttachmentType.builder(() -> Notebook.EMPTY)
                    .serialize(Notebook.CODEC)
                    .copyOnDeath()
                    .sync(
                            (holder, receivingPlayer) -> holder == receivingPlayer,
                            ByteBufCodecs.fromCodecWithRegistries(Notebook.SHOWN)
                    )
                    .build());

    /** What the window of the chalk has learned from this player. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<ChalkPieces>> CHALK_PIECES =
            ATTACHMENTS.register("chalk_pieces", () -> AttachmentType.builder(ChalkPieces::atFirst)
                    .serialize(ChalkPieces.CODEC)
                    .copyOnDeath()
                    .sync(
                            (holder, receivingPlayer) -> holder == receivingPlayer,
                            ByteBufCodecs.fromCodecWithRegistries(ChalkPieces.CODEC)
                    )
                    .build());

    /** The Ciphers that this player made or learned. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<CipherBook>> CIPHERS =
            ATTACHMENTS.register("ciphers", () -> AttachmentType.builder(() -> CipherBook.NONE)
                    .serialize(CipherBook.CODEC)
                    .copyOnDeath()
                    .sync(
                            (holder, receivingPlayer) -> holder == receivingPlayer,
                            ByteBufCodecs.fromCodecWithRegistries(CipherBook.CODEC)
                    )
                    .build());

    /** Only its owner ever gets it. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<RitualTags>> RITUAL_TAGS =
            ATTACHMENTS.register("ritual_tags", () -> AttachmentType.builder(() -> RitualTags.NONE)
                    .serialize(RitualTags.CODEC)
                    .copyOnDeath()
                    .sync(
                            (holder, receivingPlayer) -> holder == receivingPlayer,
                            ByteBufCodecs.fromCodecWithRegistries(RitualTags.CODEC)
                    )
                    .build());

    /** True for somebody who does not want to read what Anchors call. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Boolean>> CALLS_OFF =
            ATTACHMENTS.register("calls_off", () -> AttachmentType.builder(() -> false)
                    .serialize(Codec.BOOL)
                    .copyOnDeath()
                    .build());

    /** Kept by the chunk, so the Gnomon rate does not depend on how many blocks work in it. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<GnomonClock>> GNOMON_CLOCK =
            ATTACHMENTS.register("gnomon_clock", () -> AttachmentType.builder(GnomonClock::empty)
                    .serialize(GnomonClock.CODEC)
                    .build());

    private ModAttachments() {
    }

    public static void register(IEventBus modEventBus) {
        ATTACHMENTS.register(modEventBus);
    }
}
