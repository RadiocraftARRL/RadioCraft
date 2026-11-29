package com.arrl.radiocraft.common.network;

import com.arrl.radiocraft.common.network.serverbound.SHandheldRadioUpdatePacket;
import com.arrl.radiocraft.common.network.clientbound.CAuroraPacket;
import com.arrl.radiocraft.common.network.clientbound.CCWBufferPacket;
import com.arrl.radiocraft.common.network.clientbound.CInterferencePacket;
import com.arrl.radiocraft.common.network.clientbound.CNoisePacket;
import com.arrl.radiocraft.common.network.serverbound.SCWBufferPacket;
import com.arrl.radiocraft.common.network.clientbound.CWireEndPosUpdatePacket;
import com.arrl.radiocraft.common.network.serverbound.SBlockRadioControlPacket;
import com.arrl.radiocraft.common.network.serverbound.SStationPacket;
import com.arrl.radiocraft.common.network.serverbound.SPlayerClickHoldUpdate;
import com.arrl.radiocraft.common.network.serverbound.SWornPttPacket;
import com.arrl.radiocraft.common.network.serverbound.SAntennaTunerDialPacket;
import com.arrl.radiocraft.common.network.serverbound.SDuplexerScrewPacket;
import com.arrl.radiocraft.common.network.serverbound.SChargeControllerTogglePacket;
import com.arrl.radiocraft.common.network.serverbound.SRepeaterSettingsPacket;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public class RadiocraftNetworking {

    //For consistency, this should probably be it's own class in init, but since there doesn't seem to be an available differedRegistry for this anyways, I'll forgo the clutter
    public static void register(PayloadRegistrar registrar) {
        registrar.playToServer(com.arrl.radiocraft.common.network.serverbound.SDiagnosticsPacket.TYPE, com.arrl.radiocraft.common.network.serverbound.SDiagnosticsPacket.STREAM_CODEC, com.arrl.radiocraft.common.network.serverbound.SDiagnosticsPacket::handle);
        registrar.playToClient(com.arrl.radiocraft.common.network.clientbound.CDiagnosticsPacket.TYPE, com.arrl.radiocraft.common.network.clientbound.CDiagnosticsPacket.STREAM_CODEC, com.arrl.radiocraft.common.network.clientbound.CDiagnosticsPacket::handle);
        registrar.playToServer(SHandheldRadioUpdatePacket.TYPE, SHandheldRadioUpdatePacket.STREAM_CODEC, SHandheldRadioUpdatePacket::handle);
        registrar.playToServer(com.arrl.radiocraft.common.network.serverbound.SHandheldDtmfPacket.TYPE, com.arrl.radiocraft.common.network.serverbound.SHandheldDtmfPacket.STREAM_CODEC, com.arrl.radiocraft.common.network.serverbound.SHandheldDtmfPacket::handle);
        registrar.playToServer(com.arrl.radiocraft.common.network.serverbound.SHandheldMemoryPacket.TYPE, com.arrl.radiocraft.common.network.serverbound.SHandheldMemoryPacket.STREAM_CODEC, com.arrl.radiocraft.common.network.serverbound.SHandheldMemoryPacket::handle);
        registrar.playToServer(com.arrl.radiocraft.common.network.serverbound.SHandheldAprsPacket.TYPE, com.arrl.radiocraft.common.network.serverbound.SHandheldAprsPacket.STREAM_CODEC, com.arrl.radiocraft.common.network.serverbound.SHandheldAprsPacket::handle);
        registrar.playToServer(com.arrl.radiocraft.common.network.serverbound.SHandheldAprsSettingsPacket.TYPE, com.arrl.radiocraft.common.network.serverbound.SHandheldAprsSettingsPacket.STREAM_CODEC, com.arrl.radiocraft.common.network.serverbound.SHandheldAprsSettingsPacket::handle);
        registrar.playToServer(com.arrl.radiocraft.common.network.serverbound.SRadioScrollTunePacket.TYPE, com.arrl.radiocraft.common.network.serverbound.SRadioScrollTunePacket.STREAM_CODEC, com.arrl.radiocraft.common.network.serverbound.SRadioScrollTunePacket::handle);
        registrar.playToServer(SBlockRadioControlPacket.TYPE, SBlockRadioControlPacket.STREAM_CODEC, SBlockRadioControlPacket::handle);
        registrar.playToServer(com.arrl.radiocraft.common.network.serverbound.SCommercialRadioPacket.TYPE, com.arrl.radiocraft.common.network.serverbound.SCommercialRadioPacket.STREAM_CODEC, com.arrl.radiocraft.common.network.serverbound.SCommercialRadioPacket::handle);
        registrar.playToServer(com.arrl.radiocraft.common.network.serverbound.SCbRadioPacket.TYPE, com.arrl.radiocraft.common.network.serverbound.SCbRadioPacket.STREAM_CODEC, com.arrl.radiocraft.common.network.serverbound.SCbRadioPacket::handle);
        registrar.playToServer(com.arrl.radiocraft.common.network.serverbound.SMarineRadioPacket.TYPE, com.arrl.radiocraft.common.network.serverbound.SMarineRadioPacket.STREAM_CODEC, com.arrl.radiocraft.common.network.serverbound.SMarineRadioPacket::handle);
        registrar.playToClient(CWireEndPosUpdatePacket.TYPE, CWireEndPosUpdatePacket.STREAM_CODEC, CWireEndPosUpdatePacket::handle);
        registrar.playToClient(CNoisePacket.TYPE, CNoisePacket.STREAM_CODEC, CNoisePacket::handle);
        registrar.playToServer(SPlayerClickHoldUpdate.TYPE, SPlayerClickHoldUpdate.STREAM_CODEC, SPlayerClickHoldUpdate::handle);
        registrar.playToServer(SWornPttPacket.TYPE, SWornPttPacket.STREAM_CODEC, SWornPttPacket::handle);
        registrar.playToServer(com.arrl.radiocraft.common.network.serverbound.SCameraShutterPacket.TYPE, com.arrl.radiocraft.common.network.serverbound.SCameraShutterPacket.STREAM_CODEC, com.arrl.radiocraft.common.network.serverbound.SCameraShutterPacket::handle);
        registrar.playToServer(SCWBufferPacket.TYPE, SCWBufferPacket.STREAM_CODEC, SCWBufferPacket::handle);
        registrar.playToServer(com.arrl.radiocraft.common.network.serverbound.SKeyerPacket.TYPE, com.arrl.radiocraft.common.network.serverbound.SKeyerPacket.STREAM_CODEC,
                com.arrl.radiocraft.common.network.serverbound.SKeyerPacket::handle); // The iambic keyer's panel (2026-11-12).
        registrar.playToServer(com.arrl.radiocraft.common.network.serverbound.SClaimCallsignPacket.TYPE, com.arrl.radiocraft.common.network.serverbound.SClaimCallsignPacket.STREAM_CODEC, com.arrl.radiocraft.common.network.serverbound.SClaimCallsignPacket::handle);
        registrar.playToClient(com.arrl.radiocraft.common.network.clientbound.CCallsignPromptPacket.TYPE, com.arrl.radiocraft.common.network.clientbound.CCallsignPromptPacket.STREAM_CODEC, com.arrl.radiocraft.common.network.clientbound.CCallsignPromptPacket::handle);
        registrar.playToClient(CCWBufferPacket.TYPE, CCWBufferPacket.STREAM_CODEC, CCWBufferPacket::handle);
        registrar.playToClient(CAuroraPacket.TYPE, CAuroraPacket.STREAM_CODEC, CAuroraPacket::handle);
        registrar.playToClient(com.arrl.radiocraft.common.network.clientbound.CSatellitesPacket.TYPE, com.arrl.radiocraft.common.network.clientbound.CSatellitesPacket.STREAM_CODEC, com.arrl.radiocraft.common.network.clientbound.CSatellitesPacket::handle); // Satellites in the sky (2026-11-11).
        registrar.playToClient(com.arrl.radiocraft.common.network.clientbound.CSatelliteBurnoutPacket.TYPE, com.arrl.radiocraft.common.network.clientbound.CSatelliteBurnoutPacket.STREAM_CODEC, com.arrl.radiocraft.common.network.clientbound.CSatelliteBurnoutPacket::handle); // A satellite burning up (2026-11-12).
        registrar.playToClient(CInterferencePacket.TYPE, CInterferencePacket.STREAM_CODEC, CInterferencePacket::handle);
        registrar.playToServer(SRepeaterSettingsPacket.TYPE, SRepeaterSettingsPacket.STREAM_CODEC, SRepeaterSettingsPacket::handle);
        registrar.playToServer(SStationPacket.TYPE, SStationPacket.STREAM_CODEC, SStationPacket::handle);
        registrar.playToServer(com.arrl.radiocraft.common.network.serverbound.SFmStationPacket.TYPE, com.arrl.radiocraft.common.network.serverbound.SFmStationPacket.STREAM_CODEC,
                com.arrl.radiocraft.common.network.serverbound.SFmStationPacket::handle); // An FM station's panel (2026-11-14).
        registrar.playToClient(com.arrl.radiocraft.common.network.clientbound.CModerationPacket.TYPE, com.arrl.radiocraft.common.network.clientbound.CModerationPacket.STREAM_CODEC, com.arrl.radiocraft.common.network.clientbound.CModerationPacket::handle);
        registrar.playToClient(com.arrl.radiocraft.common.network.clientbound.CComputerPacket.TYPE, com.arrl.radiocraft.common.network.clientbound.CComputerPacket.STREAM_CODEC, com.arrl.radiocraft.common.network.clientbound.CComputerPacket::handle);
        registrar.playToServer(com.arrl.radiocraft.common.network.serverbound.SManpackPacket.TYPE, com.arrl.radiocraft.common.network.serverbound.SManpackPacket.STREAM_CODEC, com.arrl.radiocraft.common.network.serverbound.SManpackPacket::handle);
        registrar.playToServer(com.arrl.radiocraft.common.network.serverbound.SManpackCWPacket.TYPE, com.arrl.radiocraft.common.network.serverbound.SManpackCWPacket.STREAM_CODEC, com.arrl.radiocraft.common.network.serverbound.SManpackCWPacket::handle);
        registrar.playToClient(com.arrl.radiocraft.common.network.clientbound.CManpackPacket.TYPE, com.arrl.radiocraft.common.network.clientbound.CManpackPacket.STREAM_CODEC, com.arrl.radiocraft.common.network.clientbound.CManpackPacket::handle);
        registrar.playToClient(com.arrl.radiocraft.common.network.clientbound.CManpackCWPacket.TYPE, com.arrl.radiocraft.common.network.clientbound.CManpackCWPacket.STREAM_CODEC, com.arrl.radiocraft.common.network.clientbound.CManpackCWPacket::handle);
        registrar.playToServer(com.arrl.radiocraft.common.network.serverbound.SHandheldDfFrequencyPacket.TYPE, com.arrl.radiocraft.common.network.serverbound.SHandheldDfFrequencyPacket.STREAM_CODEC, com.arrl.radiocraft.common.network.serverbound.SHandheldDfFrequencyPacket::handle);
        registrar.playToClient(com.arrl.radiocraft.common.network.clientbound.CHandheldDfPacket.TYPE, com.arrl.radiocraft.common.network.clientbound.CHandheldDfPacket.STREAM_CODEC, com.arrl.radiocraft.common.network.clientbound.CHandheldDfPacket::handle);
        registrar.playToClient(com.arrl.radiocraft.common.network.clientbound.CMeshScreenPacket.TYPE, com.arrl.radiocraft.common.network.clientbound.CMeshScreenPacket.STREAM_CODEC, com.arrl.radiocraft.common.network.clientbound.CMeshScreenPacket::handle);
        registrar.playToServer(com.arrl.radiocraft.common.network.serverbound.SFireStationNamePacket.TYPE, com.arrl.radiocraft.common.network.serverbound.SFireStationNamePacket.STREAM_CODEC, com.arrl.radiocraft.common.network.serverbound.SFireStationNamePacket::handle);
        registrar.playToServer(com.arrl.radiocraft.common.network.serverbound.SMeshSetupPacket.TYPE, com.arrl.radiocraft.common.network.serverbound.SMeshSetupPacket.STREAM_CODEC, com.arrl.radiocraft.common.network.serverbound.SMeshSetupPacket::handle);
        registrar.playToClient(com.arrl.radiocraft.common.network.clientbound.CAdsbPacket.TYPE, com.arrl.radiocraft.common.network.clientbound.CAdsbPacket.STREAM_CODEC, com.arrl.radiocraft.common.network.clientbound.CAdsbPacket::handle);
        registrar.playToClient(com.arrl.radiocraft.common.network.clientbound.CCallerIdPacket.TYPE, com.arrl.radiocraft.common.network.clientbound.CCallerIdPacket.STREAM_CODEC, com.arrl.radiocraft.common.network.clientbound.CCallerIdPacket::handle);
        // The Real-World Interface (1.12 step 11).
        registrar.playToClient(com.arrl.radiocraft.common.network.clientbound.CRealWorldInterfacePacket.TYPE, com.arrl.radiocraft.common.network.clientbound.CRealWorldInterfacePacket.STREAM_CODEC, com.arrl.radiocraft.common.network.clientbound.CRealWorldInterfacePacket::handle);
        registrar.playToServer(com.arrl.radiocraft.common.network.serverbound.SRealWorldInterfacePacket.TYPE, com.arrl.radiocraft.common.network.serverbound.SRealWorldInterfacePacket.STREAM_CODEC, com.arrl.radiocraft.common.network.serverbound.SRealWorldInterfacePacket::handle);
        registrar.playToServer(SAntennaTunerDialPacket.TYPE, SAntennaTunerDialPacket.STREAM_CODEC, SAntennaTunerDialPacket::handle);
        registrar.playToServer(SDuplexerScrewPacket.TYPE, SDuplexerScrewPacket.STREAM_CODEC, SDuplexerScrewPacket::handle);
        registrar.playToServer(com.arrl.radiocraft.common.network.serverbound.SVHFReceiverPacket.TYPE, com.arrl.radiocraft.common.network.serverbound.SVHFReceiverPacket.STREAM_CODEC, com.arrl.radiocraft.common.network.serverbound.SVHFReceiverPacket::handle); // Memories, scan and mute (2026-11-09).
        registrar.playToServer(SChargeControllerTogglePacket.TYPE, SChargeControllerTogglePacket.STREAM_CODEC, SChargeControllerTogglePacket::handle);
        registrar.playToClient(com.arrl.radiocraft.common.network.clientbound.CPhotoShutterPacket.TYPE, com.arrl.radiocraft.common.network.clientbound.CPhotoShutterPacket.STREAM_CODEC, com.arrl.radiocraft.common.network.clientbound.CPhotoShutterPacket::handle);
        // QSL cards (computer batch 3C): writing on a card, taking one out of an album.
        registrar.playToServer(com.arrl.radiocraft.common.network.serverbound.SQslCardPacket.TYPE, com.arrl.radiocraft.common.network.serverbound.SQslCardPacket.STREAM_CODEC, com.arrl.radiocraft.common.network.serverbound.SQslCardPacket::handle);
        registrar.playToServer(com.arrl.radiocraft.common.network.serverbound.SLogbookPacket.TYPE, com.arrl.radiocraft.common.network.serverbound.SLogbookPacket.STREAM_CODEC, com.arrl.radiocraft.common.network.serverbound.SLogbookPacket::handle); // 2026-11-21.
        registrar.playToClient(com.arrl.radiocraft.common.network.clientbound.CLogbookPacket.TYPE, com.arrl.radiocraft.common.network.clientbound.CLogbookPacket.STREAM_CODEC, com.arrl.radiocraft.common.network.clientbound.CLogbookPacket::handle);
        registrar.playToServer(com.arrl.radiocraft.common.network.serverbound.SQslAlbumPacket.TYPE, com.arrl.radiocraft.common.network.serverbound.SQslAlbumPacket.STREAM_CODEC, com.arrl.radiocraft.common.network.serverbound.SQslAlbumPacket::handle);
        registrar.playToClient(com.arrl.radiocraft.common.network.clientbound.CCrtMonitorPacket.TYPE, com.arrl.radiocraft.common.network.clientbound.CCrtMonitorPacket.STREAM_CODEC, com.arrl.radiocraft.common.network.clientbound.CCrtMonitorPacket::handle); // External CRT Monitor pictures (2026-11-12).
        registrar.playToClient(com.arrl.radiocraft.common.network.clientbound.CCrtWaterfallPacket.TYPE, com.arrl.radiocraft.common.network.clientbound.CCrtWaterfallPacket.STREAM_CODEC, com.arrl.radiocraft.common.network.clientbound.CCrtWaterfallPacket::handle); // External CRT Monitor waterfall rows (2026-11-12).
        registrar.playToServer(com.arrl.radiocraft.common.network.serverbound.SPhotoChunkPacket.TYPE, com.arrl.radiocraft.common.network.serverbound.SPhotoChunkPacket.STREAM_CODEC, com.arrl.radiocraft.common.network.serverbound.SPhotoChunkPacket::handle);
    }
}
