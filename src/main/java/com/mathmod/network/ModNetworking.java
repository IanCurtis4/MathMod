package com.mathmod.network;

import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class ModNetworking {
    private ModNetworking() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToServer(ApplyCustomSpellInvocationPayload.TYPE, ApplyCustomSpellInvocationPayload.STREAM_CODEC, ApplyCustomSpellInvocationPayload::handle);
        registrar.playToServer(InscribeFormulaPayload.TYPE, InscribeFormulaPayload.STREAM_CODEC, InscribeFormulaPayload::handle);
        registrar.playToServer(SpellEffectRequestPayload.TYPE, SpellEffectRequestPayload.STREAM_CODEC, SpellEffectRequestPayload::handle);
        registrar.playToClient(SpellEffectPayload.TYPE, SpellEffectPayload.STREAM_CODEC, SpellEffectPayload::handle);
        registrar.playToServer(UpdateCustomSpellNamePayload.TYPE, UpdateCustomSpellNamePayload.STREAM_CODEC, UpdateCustomSpellNamePayload::handle);
        registrar.playToServer(OpenProgrammerHelpPayload.TYPE, OpenProgrammerHelpPayload.STREAM_CODEC, OpenProgrammerHelpPayload::handle);
        registrar.playToServer(OpenResourceHelpPayload.TYPE, OpenResourceHelpPayload.STREAM_CODEC, OpenResourceHelpPayload::handle);
        registrar.playToServer(OpenManuscriptManualPayload.TYPE, OpenManuscriptManualPayload.STREAM_CODEC, OpenManuscriptManualPayload::handle);
        registrar.playToServer(DrawSignPayload.TYPE, DrawSignPayload.STREAM_CODEC, DrawSignPayload::handle);
        registrar.playToServer(InscribeAnchorPayload.TYPE, InscribeAnchorPayload.STREAM_CODEC, InscribeAnchorPayload::handle);
        registrar.playToServer(MarkLinePayload.TYPE, MarkLinePayload.STREAM_CODEC, MarkLinePayload::handle);
        registrar.playToServer(NetworkBoardRequestPayload.TYPE, NetworkBoardRequestPayload.STREAM_CODEC, NetworkBoardRequestPayload::handle);
        registrar.playToClient(NetworkBoardPayload.TYPE, NetworkBoardPayload.STREAM_CODEC, NetworkBoardPayload::handle);
        registrar.playToServer(RitualSceneRequestPayload.TYPE, RitualSceneRequestPayload.STREAM_CODEC, RitualSceneRequestPayload::handle);
        registrar.playToServer(RitualMarkPayload.TYPE, RitualMarkPayload.STREAM_CODEC, RitualMarkPayload::handle);
        registrar.playToServer(RollErasePayload.TYPE, RollErasePayload.STREAM_CODEC, RollErasePayload::handle);
        registrar.playToServer(RitualReachPayload.TYPE, RitualReachPayload.STREAM_CODEC, RitualReachPayload::handle);
        registrar.playToClient(RitualStatePayload.TYPE, RitualStatePayload.STREAM_CODEC, RitualStatePayload::handle);
        registrar.playToClient(RitualScenePayload.TYPE, RitualScenePayload.STREAM_CODEC, RitualScenePayload::handle);
        registrar.playToServer(RitualTagPayload.TYPE, RitualTagPayload.STREAM_CODEC, RitualTagPayload::handle);
        registrar.playToClient(LibraryPayload.TYPE, LibraryPayload.STREAM_CODEC, LibraryPayload::handle);
        registrar.playToClient(OpenNodePayload.TYPE, OpenNodePayload.STREAM_CODEC, OpenNodePayload::handle);
        registrar.playToClient(LensPayload.TYPE, LensPayload.STREAM_CODEC, LensPayload::handle);
        registrar.playToClient(PacePayload.TYPE, PacePayload.STREAM_CODEC, PacePayload::handle);
        registrar.playToServer(DrawNodePayload.TYPE, DrawNodePayload.STREAM_CODEC, DrawNodePayload::handle);
        registrar.playToClient(OpenSignsPayload.TYPE, OpenSignsPayload.STREAM_CODEC, OpenSignsPayload::handle);
        registrar.playToClient(OpenFunctionPayload.TYPE, OpenFunctionPayload.STREAM_CODEC, OpenFunctionPayload::handle);
        registrar.playToServer(WriteFunctionPayload.TYPE, WriteFunctionPayload.STREAM_CODEC, WriteFunctionPayload::handle);
        registrar.playToClient(OpenPlaceValuesPayload.TYPE, OpenPlaceValuesPayload.STREAM_CODEC, OpenPlaceValuesPayload::handle);
        registrar.playToServer(WritePlaceValuePayload.TYPE, WritePlaceValuePayload.STREAM_CODEC, WritePlaceValuePayload::handle);
        registrar.playToServer(ErasePlaceValuePayload.TYPE, ErasePlaceValuePayload.STREAM_CODEC, ErasePlaceValuePayload::handle);
        registrar.playToClient(OpenLinePayload.TYPE, OpenLinePayload.STREAM_CODEC, OpenLinePayload::handle);
        registrar.playToClient(DescentPayload.TYPE, DescentPayload.STREAM_CODEC, DescentPayload::handle);
        registrar.playToClient(GalleryPayload.TYPE, GalleryPayload.STREAM_CODEC, GalleryPayload::handle);
        registrar.playToClient(CipherLimitsPayload.TYPE, CipherLimitsPayload.STREAM_CODEC, CipherLimitsPayload::handle);
        registrar.playToServer(KeepCipherPayload.TYPE, KeepCipherPayload.STREAM_CODEC, KeepCipherPayload::handle);
        registrar.playToServer(WriteCipherPayload.TYPE, WriteCipherPayload.STREAM_CODEC, WriteCipherPayload::handle);
        registrar.playToClient(OpenGapsPayload.TYPE, OpenGapsPayload.STREAM_CODEC, OpenGapsPayload::handle);
        registrar.playToServer(FillGapsPayload.TYPE, FillGapsPayload.STREAM_CODEC, FillGapsPayload::handle);
        registrar.playToServer(DrawCipherPayload.TYPE, DrawCipherPayload.STREAM_CODEC, DrawCipherPayload::handle);
        registrar.playToServer(InscribeCipherPayload.TYPE, InscribeCipherPayload.STREAM_CODEC, InscribeCipherPayload::handle);
        registrar.playToClient(OpenSheetPayload.TYPE, OpenSheetPayload.STREAM_CODEC, OpenSheetPayload::handle);
        registrar.playToServer(WriteSheetPayload.TYPE, WriteSheetPayload.STREAM_CODEC, WriteSheetPayload::handle);
        registrar.playToServer(ForgetCipherPayload.TYPE, ForgetCipherPayload.STREAM_CODEC, ForgetCipherPayload::handle);
        registrar.playToClient(HandBonusPayload.TYPE, HandBonusPayload.STREAM_CODEC, HandBonusPayload::handle);
        registrar.playToClient(ManuscriptTitlesPayload.TYPE, ManuscriptTitlesPayload.STREAM_CODEC, ManuscriptTitlesPayload::handle);
        registrar.playToClient(MagicTablesPayload.TYPE, MagicTablesPayload.STREAM_CODEC, MagicTablesPayload::handle);
        registrar.playToClient(BalancePayload.TYPE, BalancePayload.STREAM_CODEC, BalancePayload::handle);
        registrar.playToClient(PropertiesPayload.TYPE, PropertiesPayload.STREAM_CODEC, PropertiesPayload::handle);
        registrar.playToClient(RitualsPayload.TYPE, RitualsPayload.STREAM_CODEC, RitualsPayload::handle);
        registrar.playToClient(TheoremsPayload.TYPE, TheoremsPayload.STREAM_CODEC, TheoremsPayload::handle);
        registrar.playToServer(PickMaterialPayload.TYPE, PickMaterialPayload.STREAM_CODEC, PickMaterialPayload::handle);
        registrar.playToClient(DimensionConstantsPayload.TYPE, DimensionConstantsPayload.STREAM_CODEC, DimensionConstantsPayload::handle);
    }
}
