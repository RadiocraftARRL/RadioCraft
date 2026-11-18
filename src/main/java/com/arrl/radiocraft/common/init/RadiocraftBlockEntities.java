package com.arrl.radiocraft.common.init;

import com.arrl.radiocraft.Radiocraft;
import com.arrl.radiocraft.common.blockentities.*;
import com.arrl.radiocraft.common.blockentities.radio.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

/**
 * Registry class for radiocraft BlockEntities
 */
public class RadiocraftBlockEntities {

	public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES = DeferredRegister.create(BuiltInRegistries.BLOCK_ENTITY_TYPE, Radiocraft.MOD_ID);

	public static final Supplier<BlockEntityType<?>> LARGE_BATTERY = BLOCK_ENTITY_TYPES.register("large_battery",
			() -> BlockEntityType.Builder.of(LargeBatteryBlockEntity::new, RadiocraftBlocks.LARGE_BATTERY.get()).build(null));
	public static final Supplier<BlockEntityType<?>> SOLAR_PANEL = BLOCK_ENTITY_TYPES.register("solar_panel",
			() -> BlockEntityType.Builder.of(SolarPanelBlockEntity::new, RadiocraftBlocks.SOLAR_PANEL.get()).build(null));
	public static final Supplier<BlockEntityType<?>> CHARGE_CONTROLLER = BLOCK_ENTITY_TYPES.register("charge_controller",
			() -> BlockEntityType.Builder.of(ChargeControllerBlockEntity::new, RadiocraftBlocks.CHARGE_CONTROLLER.get()).build(null));
	public static final Supplier<BlockEntityType<HFRadio10mBlockEntity>> HF_RADIO_10M = BLOCK_ENTITY_TYPES.register("hf_radio_10m",
			() -> BlockEntityType.Builder.of(HFRadio10mBlockEntity::new, RadiocraftBlocks.HF_RADIO_10M_VARIANTS.values().toArray(Block[]::new)).build(null));
	public static final Supplier<BlockEntityType<HFRadio20mBlockEntity>> HF_RADIO_20M = BLOCK_ENTITY_TYPES.register("hf_radio_20m",
			() -> BlockEntityType.Builder.of(HFRadio20mBlockEntity::new, RadiocraftBlocks.HF_RADIO_20M_VARIANTS.values().toArray(Block[]::new)).build(null));
	public static final Supplier<BlockEntityType<HFRadio40mBlockEntity>> HF_RADIO_40M = BLOCK_ENTITY_TYPES.register("hf_radio_40m",
			() -> BlockEntityType.Builder.of(HFRadio40mBlockEntity::new, RadiocraftBlocks.HF_RADIO_40M_VARIANTS.values().toArray(Block[]::new)).build(null));
	public static final Supplier<BlockEntityType<HFRadio80mBlockEntity>> HF_RADIO_80M = BLOCK_ENTITY_TYPES.register("hf_radio_80m",
			() -> BlockEntityType.Builder.of(HFRadio80mBlockEntity::new, RadiocraftBlocks.HF_RADIO_80M_VARIANTS.values().toArray(Block[]::new)).build(null));
	public static final Supplier<BlockEntityType<HFRadioAllBandBlockEntity>> HF_RADIO_ALL_BAND = BLOCK_ENTITY_TYPES.register("all_band_radio",
			() -> BlockEntityType.Builder.of(HFRadioAllBandBlockEntity::new, RadiocraftBlocks.ALL_BAND_RADIO.get()).build(null));
	public static final Supplier<BlockEntityType<HFReceiverBlockEntity>> HF_RECEIVER = BLOCK_ENTITY_TYPES.register("hf_receiver",
			() -> BlockEntityType.Builder.of(HFReceiverBlockEntity::new, RadiocraftBlocks.HF_RECEIVER.get()).build(null));
	public static final Supplier<BlockEntityType<QRPRadio20mBlockEntity>> QRP_RADIO_20M = BLOCK_ENTITY_TYPES.register("qrp_radio_20m",
			() -> BlockEntityType.Builder.of(QRPRadio20mBlockEntity::new, RadiocraftBlocks.QRP_RADIO_20M.get()).build(null));
	public static final Supplier<BlockEntityType<QRPRadio40mBlockEntity>> QRP_RADIO_40M = BLOCK_ENTITY_TYPES.register("qrp_radio_40m",
			() -> BlockEntityType.Builder.of(QRPRadio40mBlockEntity::new, RadiocraftBlocks.QRP_RADIO_40M.get()).build(null));
	public static final Supplier<BlockEntityType<VHFBaseStationBlockEntity>> VHF_BASE_STATION = BLOCK_ENTITY_TYPES.register("vhf_base_station",
			() -> BlockEntityType.Builder.of(VHFBaseStationBlockEntity::new, RadiocraftBlocks.VHF_BASE_STATION_VARIANTS.values().toArray(Block[]::new)).build(null));
	public static final Supplier<BlockEntityType<VHFReceiverBlockEntity>> VHF_RECEIVER = BLOCK_ENTITY_TYPES.register("vhf_receiver",
			() -> BlockEntityType.Builder.of(VHFReceiverBlockEntity::new, RadiocraftBlocks.VHF_RECEIVER.get()).build(null));
	/** Both commercial mobiles (the model comes from the block). */
	public static final Supplier<BlockEntityType<CommercialMobileBlockEntity>> COMMERCIAL_MOBILE = BLOCK_ENTITY_TYPES.register("commercial_mobile",
			() -> BlockEntityType.Builder.of(CommercialMobileBlockEntity::new, RadiocraftBlocks.COMMERCIAL_MOBILE.get(), RadiocraftBlocks.LOW_BAND_MOBILE.get()).build(null));
	public static final Supplier<BlockEntityType<com.arrl.radiocraft.common.blockentities.radio.CbRadioBlockEntity>> CB_RADIO = BLOCK_ENTITY_TYPES.register("cb_radio",
			() -> BlockEntityType.Builder.of(com.arrl.radiocraft.common.blockentities.radio.CbRadioBlockEntity::new, RadiocraftBlocks.CB_MOBILE_5875.get(), RadiocraftBlocks.CB_MOBILE_PC68.get()).build(null));
	public static final Supplier<BlockEntityType<com.arrl.radiocraft.common.blockentities.radio.AirbandRadioBlockEntity>> AIRBAND_RADIO = BLOCK_ENTITY_TYPES.register("airband_radio",
			() -> BlockEntityType.Builder.of(com.arrl.radiocraft.common.blockentities.radio.AirbandRadioBlockEntity::new, RadiocraftBlocks.AIRBAND_RADIO.get()).build(null));
	public static final Supplier<BlockEntityType<com.arrl.radiocraft.common.blockentities.radio.FmBroadcastTransmitterBlockEntity>> FM_BROADCAST_TRANSMITTER = BLOCK_ENTITY_TYPES.register("fm_broadcast_transmitter",
			() -> BlockEntityType.Builder.of(com.arrl.radiocraft.common.blockentities.radio.FmBroadcastTransmitterBlockEntity::new, RadiocraftBlocks.FM_BROADCAST_TRANSMITTER.get()).build(null));
	public static final Supplier<BlockEntityType<com.arrl.radiocraft.common.blockentities.radio.FmBroadcastReceiverBlockEntity>> FM_BROADCAST_RECEIVER = BLOCK_ENTITY_TYPES.register("fm_broadcast_receiver",
			() -> BlockEntityType.Builder.of(com.arrl.radiocraft.common.blockentities.radio.FmBroadcastReceiverBlockEntity::new, RadiocraftBlocks.FM_BROADCAST_RECEIVER.get()).build(null));
	public static final Supplier<BlockEntityType<MarineRadioBlockEntity>> MARINE_RADIO = BLOCK_ENTITY_TYPES.register("marine_radio",
			() -> BlockEntityType.Builder.of(MarineRadioBlockEntity::new, RadiocraftBlocks.MARINE_RADIO.get()).build(null));

	public static final Supplier<BlockEntityType<PassthroughBlockEntity>> PASSTHROUGH = BLOCK_ENTITY_TYPES.register("passthrough",
			() -> BlockEntityType.Builder.of(PassthroughBlockEntity::new, RadiocraftBlocks.PASSTHROUGH.get()).build(null));
	/** A lone dyed wire's colour, on the plain power wire, data wire or coax (1.14: the dyed blocks have no states of their own). */
	public static final Supplier<BlockEntityType<com.arrl.radiocraft.common.blockentities.WireColourBlockEntity>> WIRE_COLOUR = BLOCK_ENTITY_TYPES.register("wire_colour",
			() -> BlockEntityType.Builder.of(com.arrl.radiocraft.common.blockentities.WireColourBlockEntity::new,
					RadiocraftBlocks.WIRE.get(), RadiocraftBlocks.DATA_WIRE.get(), RadiocraftBlocks.COAX_WIRE.get()).build(null));
	public static final Supplier<BlockEntityType<com.arrl.radiocraft.common.blockentities.WireBundleBlockEntity>> WIRE_BUNDLE = BLOCK_ENTITY_TYPES.register("wire_bundle",
			() -> BlockEntityType.Builder.of(com.arrl.radiocraft.common.blockentities.WireBundleBlockEntity::new, RadiocraftBlocks.WIRE_BUNDLE.get()).build(null));

	public static final Supplier<BlockEntityType<ParrotControllerBlockEntity>> PARROT_CONTROLLER = BLOCK_ENTITY_TYPES.register("parrot_controller",
			() -> BlockEntityType.Builder.of(ParrotControllerBlockEntity::new, RadiocraftBlocks.PARROT_CONTROLLER.get()).build(null));

	public static final Supplier<BlockEntityType<TeletypeBlockEntity>> TELETYPE = BLOCK_ENTITY_TYPES.register("teletype",
			() -> BlockEntityType.Builder.of(TeletypeBlockEntity::new, RadiocraftBlocks.TELETYPE.get()).build(null));

	public static final Supplier<BlockEntityType<?>> RADIO_INTERFACE = BLOCK_ENTITY_TYPES.register("radio_interface",
			() -> BlockEntityType.Builder.of(com.arrl.radiocraft.common.blockentities.RadioInterfaceBlockEntity::new, RadiocraftBlocks.RADIO_INTERFACE.get()).build(null));
	public static final Supplier<BlockEntityType<com.arrl.radiocraft.common.blockentities.DtmfDecoderBlockEntity>> DTMF_DECODER = BLOCK_ENTITY_TYPES.register("dtmf_decoder",
			() -> BlockEntityType.Builder.of(com.arrl.radiocraft.common.blockentities.DtmfDecoderBlockEntity::new, RadiocraftBlocks.DTMF_DECODER.get()).build(null));
	public static final Supplier<BlockEntityType<com.arrl.radiocraft.common.blockentities.DtmfEncoderBlockEntity>> DTMF_ENCODER = BLOCK_ENTITY_TYPES.register("dtmf_encoder",
			() -> BlockEntityType.Builder.of(com.arrl.radiocraft.common.blockentities.DtmfEncoderBlockEntity::new, RadiocraftBlocks.DTMF_ENCODER.get()).build(null));
	public static final Supplier<BlockEntityType<?>> APRS_TERMINAL = BLOCK_ENTITY_TYPES.register("aprs_h19",
			() -> BlockEntityType.Builder.of(com.arrl.radiocraft.common.blockentities.AprsTerminalBlockEntity::new, RadiocraftBlocks.APRS_TERMINAL.get()).build(null));
	public static final Supplier<BlockEntityType<?>> RADIO_FAX = BLOCK_ENTITY_TYPES.register("radio_fax",
			() -> BlockEntityType.Builder.of(com.arrl.radiocraft.common.blockentities.RadioFaxBlockEntity::new,
					RadiocraftBlocks.RADIO_FAXES.values().stream().map(net.neoforged.neoforge.registries.DeferredHolder::get).toArray(Block[]::new)).build(null));
	public static final Supplier<BlockEntityType<com.arrl.radiocraft.common.blockentities.WireJunctionBlockEntity>> WIRE_JUNCTION = BLOCK_ENTITY_TYPES.register("wire_junction",
			() -> BlockEntityType.Builder.of(com.arrl.radiocraft.common.blockentities.WireJunctionBlockEntity::new, RadiocraftBlocks.WIRE_JUNCTION.get()).build(null));
	public static final Supplier<BlockEntityType<com.arrl.radiocraft.common.blockentities.PowerSwitchBlockEntity>> POWER_SWITCH = BLOCK_ENTITY_TYPES.register("power_switch",
			() -> BlockEntityType.Builder.of(com.arrl.radiocraft.common.blockentities.PowerSwitchBlockEntity::new,
					RadiocraftBlocks.POWER_SWITCH_ON_OFF.get(), RadiocraftBlocks.POWER_SWITCH_LEFT_RIGHT.get()).build(null));
	public static final Supplier<BlockEntityType<com.arrl.radiocraft.common.blockentities.StableChemicalBatteryBlockEntity>> STABLE_CHEMICAL_BATTERY = BLOCK_ENTITY_TYPES.register("stable_chemical_battery",
			() -> BlockEntityType.Builder.of(com.arrl.radiocraft.common.blockentities.StableChemicalBatteryBlockEntity::new, RadiocraftBlocks.STABLE_CHEMICAL_BATTERY.get()).build(null));
	public static final Supplier<BlockEntityType<com.arrl.radiocraft.common.blockentities.BatteryMeterBlockEntity>> BATTERY_METER = BLOCK_ENTITY_TYPES.register("battery_meter",
			() -> BlockEntityType.Builder.of(com.arrl.radiocraft.common.blockentities.BatteryMeterBlockEntity::new, RadiocraftBlocks.BATTERY_METER.get()).build(null));
	public static final Supplier<BlockEntityType<com.arrl.radiocraft.common.blockentities.GroundRodBlockEntity>> GROUND_ROD = BLOCK_ENTITY_TYPES.register("ground_rod",
			() -> BlockEntityType.Builder.of(com.arrl.radiocraft.common.blockentities.GroundRodBlockEntity::new, RadiocraftBlocks.GROUND_ROD.get()).build(null));
	public static final Supplier<BlockEntityType<com.arrl.radiocraft.common.blockentities.LightningArrestorBlockEntity>> LIGHTNING_ARRESTOR = BLOCK_ENTITY_TYPES.register("lightning_arrestor",
			() -> BlockEntityType.Builder.of(com.arrl.radiocraft.common.blockentities.LightningArrestorBlockEntity::new, RadiocraftBlocks.LIGHTNING_ARRESTOR.get()).build(null));
	public static final Supplier<BlockEntityType<com.arrl.radiocraft.common.blockentities.AntennaSwitchBlockEntity>> ANTENNA_SWITCH = BLOCK_ENTITY_TYPES.register("antenna_switch",
			() -> BlockEntityType.Builder.of(com.arrl.radiocraft.common.blockentities.AntennaSwitchBlockEntity::new, RadiocraftBlocks.ANTENNA_SWITCH.get()).build(null));
	public static final Supplier<BlockEntityType<com.arrl.radiocraft.common.blockentities.AntennaSplitterBlockEntity>> ANTENNA_SPLITTER = BLOCK_ENTITY_TYPES.register("antenna_splitter",
			() -> BlockEntityType.Builder.of(com.arrl.radiocraft.common.blockentities.AntennaSplitterBlockEntity::new, RadiocraftBlocks.ANTENNA_SPLITTER.get()).build(null));
	public static final Supplier<BlockEntityType<?>> DUPLEXER = BLOCK_ENTITY_TYPES.register("duplexer",
			() -> BlockEntityType.Builder.of(com.arrl.radiocraft.common.blockentities.DuplexerBlockEntity::new, RadiocraftBlocks.DUPLEXER.get()).build(null));
	public static final Supplier<BlockEntityType<?>> ANTENNA_TUNER = BLOCK_ENTITY_TYPES.register("antenna_tuner",
			() -> BlockEntityType.Builder.of(com.arrl.radiocraft.common.blockentities.AntennaTunerBlockEntity::new, RadiocraftBlocks.ANTENNA_TUNER.get()).build(null));
	public static final Supplier<BlockEntityType<com.arrl.radiocraft.common.blockentities.AutoTunerBlockEntity>> AUTO_TUNER = BLOCK_ENTITY_TYPES.register("auto_tuner",
			() -> BlockEntityType.Builder.of(com.arrl.radiocraft.common.blockentities.AutoTunerBlockEntity::new, RadiocraftBlocks.AUTO_TUNER.get()).build(null));
	public static final Supplier<BlockEntityType<com.arrl.radiocraft.common.blockentities.WefaxReceiverBlockEntity>> WEFAX_RECEIVER = BLOCK_ENTITY_TYPES.register("wefax_receiver",
			() -> BlockEntityType.Builder.of(com.arrl.radiocraft.common.blockentities.WefaxReceiverBlockEntity::new, RadiocraftBlocks.WEFAX_RECEIVER.get()).build(null));
	public static final Supplier<BlockEntityType<com.arrl.radiocraft.common.blockentities.TapePlayerBlockEntity>> TAPE_PLAYER = BLOCK_ENTITY_TYPES.register("tape_player",
			() -> BlockEntityType.Builder.of(com.arrl.radiocraft.common.blockentities.TapePlayerBlockEntity::new, RadiocraftBlocks.TAPE_PLAYER.get()).build(null));
	public static final Supplier<BlockEntityType<com.arrl.radiocraft.common.blockentities.CommercialRadioModuleBlockEntity>> COMMERCIAL_RADIO_MODULE = BLOCK_ENTITY_TYPES.register("commercial_radio_module",
			() -> BlockEntityType.Builder.of(com.arrl.radiocraft.common.blockentities.CommercialRadioModuleBlockEntity::new, RadiocraftBlocks.COMMERCIAL_RADIO_MODULE.get()).build(null));
	public static final Supplier<BlockEntityType<com.arrl.radiocraft.common.blockentities.CommercialRepeaterBlockEntity>> COMMERCIAL_REPEATER = BLOCK_ENTITY_TYPES.register("commercial_repeater",
			() -> BlockEntityType.Builder.of(com.arrl.radiocraft.common.blockentities.CommercialRepeaterBlockEntity::new, RadiocraftBlocks.COMMERCIAL_REPEATER.get()).build(null));
	public static final Supplier<BlockEntityType<com.arrl.radiocraft.common.blockentities.VHFRepeaterBlockEntity>> VHF_REPEATER = BLOCK_ENTITY_TYPES.register("vhf_repeater",
			() -> BlockEntityType.Builder.of(com.arrl.radiocraft.common.blockentities.VHFRepeaterBlockEntity::new, RadiocraftBlocks.VHF_REPEATER.get()).build(null));

	public static final Supplier<BlockEntityType<?>> ANTENNA = BLOCK_ENTITY_TYPES.register("antenna",
			() -> BlockEntityType.Builder.of(AntennaBlockEntity::new,
					RadiocraftBlocks.VERTICAL_ANTENNA_BASE.get(), // 2026-11-18.
					RadiocraftBlocks.BALUN_ONE_TO_ONE.get(),
					RadiocraftBlocks.BALUN_FOUR_TO_ONE.get(), RadiocraftBlocks.BALUN_TWO_TO_ONE.get(),
					RadiocraftBlocks.BALUN_NINE_TO_ONE.get(),
					RadiocraftBlocks.SLIM_JIM_ANTENNA.get(),
					RadiocraftBlocks.J_POLE_ANTENNA.get(),
					RadiocraftBlocks.AIRBAND_ANTENNA.get(),
					RadiocraftBlocks.AIRBAND_GROUND_PLANE.get(),
					RadiocraftBlocks.FM_BROADCAST_ANTENNA.get(),
					RadiocraftBlocks.EGGBEATER_ANTENNA.get(),
					RadiocraftBlocks.RINGO_ANTENNA.get(),
					RadiocraftBlocks.FOLDED_DIPOLE_ANTENNA.get(),
					RadiocraftBlocks.IONOSONDE.get(),
					RadiocraftBlocks.FIVE_BTV_ANTENNA.get(),
					RadiocraftBlocks.CB_GROUND_PLANE_ANTENNA.get(),
					RadiocraftBlocks.DUMMY_LOAD.get(),
					RadiocraftBlocks.YAGI_ANTENNA.get()
			).build(null));

	public static final Supplier<BlockEntityType<?>> DESK_CHARGER = BLOCK_ENTITY_TYPES.register("desk_charger",
			() -> BlockEntityType.Builder.of(com.arrl.radiocraft.common.blockentities.DeskChargerBlockEntity::new, RadiocraftBlocks.DESK_CHARGER.get()).build(null));

	public static final Supplier<BlockEntityType<WiredSpeakerBlockEntity>> WIRED_SPEAKER = BLOCK_ENTITY_TYPES.register("wired_speaker",
			() -> BlockEntityType.Builder.of(WiredSpeakerBlockEntity::new, RadiocraftBlocks.WALL_SPEAKER.get(), RadiocraftBlocks.LOUDSPEAKER.get()).build(null));
	public static final Supplier<BlockEntityType<DirectionFinderBlockEntity>> DIRECTION_FINDER = BLOCK_ENTITY_TYPES.register("direction_finder",
			() -> BlockEntityType.Builder.of(DirectionFinderBlockEntity::new, RadiocraftBlocks.DIRECTION_FINDER.get(), RadiocraftBlocks.MAP_DIRECTION_FINDER.get()).build(null));
	public static final Supplier<BlockEntityType<DirectionFinderModuleBlockEntity>> DIRECTION_FINDER_MODULE = BLOCK_ENTITY_TYPES.register("direction_finder_module",
			() -> BlockEntityType.Builder.of(DirectionFinderModuleBlockEntity::new, RadiocraftBlocks.DIRECTION_FINDER_MODULE.get()).build(null));

	public static final Supplier<BlockEntityType<MicrowaveRadioBlockEntity>> MICROWAVE_RADIO = BLOCK_ENTITY_TYPES.register("microwave_radio",
			() -> BlockEntityType.Builder.of(MicrowaveRadioBlockEntity::new, RadiocraftBlocks.MICROWAVE_RADIO.get()).build(null));
	public static final Supplier<BlockEntityType<com.arrl.radiocraft.common.blockentities.WeatherStationBlockEntity>> WEATHER_STATION = BLOCK_ENTITY_TYPES.register("weather_station",
			() -> BlockEntityType.Builder.of(com.arrl.radiocraft.common.blockentities.WeatherStationBlockEntity::new, RadiocraftBlocks.WEATHER_STATION.get()).build(null));
	public static final Supplier<BlockEntityType<com.arrl.radiocraft.common.blockentities.IonosphericProcessorBlockEntity>> IONOSPHERIC_PROCESSOR = BLOCK_ENTITY_TYPES.register("ionospheric_processor",
			() -> BlockEntityType.Builder.of(com.arrl.radiocraft.common.blockentities.IonosphericProcessorBlockEntity::new, RadiocraftBlocks.IONOSPHERIC_PROCESSOR.get()).build(null));
	public static final Supplier<BlockEntityType<com.arrl.radiocraft.common.blockentities.PabxBlockEntity>> PABX = BLOCK_ENTITY_TYPES.register("pabx",
			() -> BlockEntityType.Builder.of(com.arrl.radiocraft.common.blockentities.PabxBlockEntity::new, RadiocraftBlocks.PABX.get()).build(null));
	public static final Supplier<BlockEntityType<com.arrl.radiocraft.common.blockentities.PhonePaBlockEntity>> PHONE_PA = BLOCK_ENTITY_TYPES.register("phone_pa",
			() -> BlockEntityType.Builder.of(com.arrl.radiocraft.common.blockentities.PhonePaBlockEntity::new, RadiocraftBlocks.PHONE_PA.get()).build(null));
	public static final Supplier<BlockEntityType<com.arrl.radiocraft.common.blockentities.ModerationComputerBlockEntity>> MODERATION_COMPUTER = BLOCK_ENTITY_TYPES.register("moderation_computer",
			() -> BlockEntityType.Builder.of(com.arrl.radiocraft.common.blockentities.ModerationComputerBlockEntity::new, RadiocraftBlocks.MODERATION_COMPUTER.get()).build(null));
	public static final Supplier<BlockEntityType<com.arrl.radiocraft.common.blockentities.RadioComputerBlockEntity>> RADIO_COMPUTER = BLOCK_ENTITY_TYPES.register("radio_computer",
			() -> BlockEntityType.Builder.of(com.arrl.radiocraft.common.blockentities.RadioComputerBlockEntity::new, RadiocraftBlocks.RADIO_COMPUTER.get()).build(null));
	public static final Supplier<BlockEntityType<com.arrl.radiocraft.common.blockentities.ComputerMonitorBlockEntity>> COMPUTER_MONITOR = BLOCK_ENTITY_TYPES.register("computer_monitor",
			() -> BlockEntityType.Builder.of(com.arrl.radiocraft.common.blockentities.ComputerMonitorBlockEntity::new, RadiocraftBlocks.COMPUTER_MONITOR.get()).build(null));
	public static final Supplier<BlockEntityType<com.arrl.radiocraft.common.blockentities.CrtMonitorBlockEntity>> EXTERNAL_CRT_MONITOR = BLOCK_ENTITY_TYPES.register("external_crt_monitor",
			() -> BlockEntityType.Builder.of(com.arrl.radiocraft.common.blockentities.CrtMonitorBlockEntity::new, RadiocraftBlocks.EXTERNAL_CRT_MONITOR.get()).build(null));
	public static final Supplier<BlockEntityType<com.arrl.radiocraft.common.blockentities.ScannerBlockEntity>> SCANNER = BLOCK_ENTITY_TYPES.register("scanner",
			() -> BlockEntityType.Builder.of(com.arrl.radiocraft.common.blockentities.ScannerBlockEntity::new, RadiocraftBlocks.SCANNER.get()).build(null));
	public static final Supplier<BlockEntityType<com.arrl.radiocraft.common.blockentities.adsb.AdsbBeaconBlockEntity>> ADSB_BEACON = BLOCK_ENTITY_TYPES.register("adsb_beacon",
			() -> BlockEntityType.Builder.of(com.arrl.radiocraft.common.blockentities.adsb.AdsbBeaconBlockEntity::new, RadiocraftBlocks.ADSB_BEACON.get()).build(null));
	public static final Supplier<BlockEntityType<com.arrl.radiocraft.common.blockentities.adsb.AdsbReceiverBlockEntity>> ADSB_RECEIVER = BLOCK_ENTITY_TYPES.register("adsb_receiver",
			() -> BlockEntityType.Builder.of(com.arrl.radiocraft.common.blockentities.adsb.AdsbReceiverBlockEntity::new, RadiocraftBlocks.ADSB_RECEIVER.get()).build(null));
	public static final Supplier<BlockEntityType<com.arrl.radiocraft.common.blockentities.adsb.AdsbAntennaBlockEntity>> ADSB_ANTENNA = BLOCK_ENTITY_TYPES.register("adsb_antenna",
			() -> BlockEntityType.Builder.of(com.arrl.radiocraft.common.blockentities.adsb.AdsbAntennaBlockEntity::new, RadiocraftBlocks.ADSB_ANTENNA.get()).build(null));
	public static final Supplier<BlockEntityType<com.arrl.radiocraft.common.blockentities.WeatherAlertGeneratorBlockEntity>> WEATHER_ALERT_GENERATOR = BLOCK_ENTITY_TYPES.register("weather_alert_generator",
			() -> BlockEntityType.Builder.of(com.arrl.radiocraft.common.blockentities.WeatherAlertGeneratorBlockEntity::new, RadiocraftBlocks.WEATHER_ALERT_GENERATOR.get()).build(null));
	public static final Supplier<BlockEntityType<com.arrl.radiocraft.common.blockentities.WeatherAlertReceiverBlockEntity>> WEATHER_ALERT_RECEIVER = BLOCK_ENTITY_TYPES.register("weather_alert_receiver",
			() -> BlockEntityType.Builder.of(com.arrl.radiocraft.common.blockentities.WeatherAlertReceiverBlockEntity::new, RadiocraftBlocks.WEATHER_ALERT_RECEIVER.get()).build(null));
	public static final Supplier<BlockEntityType<com.arrl.radiocraft.common.blockentities.HeadlessTncBlockEntity>> HEADLESS_TNC = BLOCK_ENTITY_TYPES.register("headless_tnc",
			() -> BlockEntityType.Builder.of(com.arrl.radiocraft.common.blockentities.HeadlessTncBlockEntity::new, RadiocraftBlocks.HEADLESS_TNC.get()).build(null));
	public static final Supplier<BlockEntityType<com.arrl.radiocraft.common.blockentities.WeatherDisplayBlockEntity>> WEATHER_DISPLAY = BLOCK_ENTITY_TYPES.register("weather_display",
			() -> BlockEntityType.Builder.of(com.arrl.radiocraft.common.blockentities.WeatherDisplayBlockEntity::new, RadiocraftBlocks.WEATHER_DISPLAY.get()).build(null));
	public static final Supplier<BlockEntityType<com.arrl.radiocraft.common.blockentities.WeatherObserverBlockEntity>> WEATHER_OBSERVER = BLOCK_ENTITY_TYPES.register("weather_observer",
			() -> BlockEntityType.Builder.of(com.arrl.radiocraft.common.blockentities.WeatherObserverBlockEntity::new, RadiocraftBlocks.WEATHER_OBSERVER.get()).build(null));
	public static final Supplier<BlockEntityType<com.arrl.radiocraft.common.blockentities.radio.RealWorldInterfaceBlockEntity>> REAL_WORLD_INTERFACE = BLOCK_ENTITY_TYPES.register("real_world_interface",
			() -> BlockEntityType.Builder.of(com.arrl.radiocraft.common.blockentities.radio.RealWorldInterfaceBlockEntity::new, RadiocraftBlocks.REAL_WORLD_INTERFACE.get()).build(null));
	public static final Supplier<BlockEntityType<com.arrl.radiocraft.common.blockentities.RepeaterAutopatchBlockEntity>> REPEATER_AUTOPATCH = BLOCK_ENTITY_TYPES.register("repeater_autopatch",
			() -> BlockEntityType.Builder.of(com.arrl.radiocraft.common.blockentities.RepeaterAutopatchBlockEntity::new, RadiocraftBlocks.REPEATER_AUTOPATCH.get()).build(null));
	public static final Supplier<BlockEntityType<com.arrl.radiocraft.common.blockentities.FieldPhoneBlockEntity>> FIELD_PHONE = BLOCK_ENTITY_TYPES.register("field_phone",
			() -> BlockEntityType.Builder.of(com.arrl.radiocraft.common.blockentities.FieldPhoneBlockEntity::new, RadiocraftBlocks.FIELD_PHONE.get()).build(null));
	public static final Supplier<BlockEntityType<TelephoneBlockEntity>> TELEPHONE = BLOCK_ENTITY_TYPES.register("telephone",
			() -> BlockEntityType.Builder.of(TelephoneBlockEntity::new, RadiocraftBlocks.TELEPHONE.get()).build(null));
	public static final Supplier<BlockEntityType<MicrowaveDishBlockEntity>> MICROWAVE_HORN = BLOCK_ENTITY_TYPES.register("microwave_horn",
			() -> BlockEntityType.Builder.of(MicrowaveDishBlockEntity::horn, RadiocraftBlocks.MICROWAVE_HORN.get()).build(null));

	public static final Supplier<BlockEntityType<?>> SATELLITE_DISH = BLOCK_ENTITY_TYPES.register("satellite_dish",
			() -> BlockEntityType.Builder.of(com.arrl.radiocraft.common.blockentities.SatelliteDishBlockEntity::new, RadiocraftBlocks.SATELLITE_DISH.get()).build(null));
	public static final Supplier<BlockEntityType<com.arrl.radiocraft.common.blockentities.SatelliteTrackerBlockEntity>> SATELLITE_TRACKER = BLOCK_ENTITY_TYPES.register("satellite_tracker",
			() -> BlockEntityType.Builder.of(com.arrl.radiocraft.common.blockentities.SatelliteTrackerBlockEntity::new, RadiocraftBlocks.SATELLITE_TRACKER.get()).build(null));

	public static final Supplier<BlockEntityType<com.arrl.radiocraft.common.blockentities.ComputerRedstoneBlockEntity>> COMPUTER_REDSTONE = BLOCK_ENTITY_TYPES.register("computer_redstone",
			() -> BlockEntityType.Builder.of(com.arrl.radiocraft.common.blockentities.ComputerRedstoneBlockEntity::new, RadiocraftBlocks.COMPUTER_REDSTONE.get()).build(null));
	public static final Supplier<BlockEntityType<com.arrl.radiocraft.common.blockentities.LinearAmplifierBlockEntity>> LINEAR_AMPLIFIER = BLOCK_ENTITY_TYPES.register("linear_amplifier",
			() -> BlockEntityType.Builder.of(com.arrl.radiocraft.common.blockentities.LinearAmplifierBlockEntity::new, RadiocraftBlocks.LINEAR_AMPLIFIER.get()).build(null));
	/** Fire alarms and SCADA on the radio mesh (2026-11-10). */
	public static final Supplier<BlockEntityType<com.arrl.radiocraft.common.blockentities.mesh.FireAlarmBoxBlockEntity>> FIRE_ALARM_BOX = BLOCK_ENTITY_TYPES.register("fire_alarm_box",
			() -> BlockEntityType.Builder.of(com.arrl.radiocraft.common.blockentities.mesh.FireAlarmBoxBlockEntity::new, RadiocraftBlocks.FIRE_ALARM_BOX.get()).build(null));
	public static final Supplier<BlockEntityType<com.arrl.radiocraft.common.blockentities.mesh.PullStationBlockEntity>> PULL_STATION = BLOCK_ENTITY_TYPES.register("pull_station",
			() -> BlockEntityType.Builder.of(com.arrl.radiocraft.common.blockentities.mesh.PullStationBlockEntity::new, RadiocraftBlocks.PULL_STATION.get(), RadiocraftBlocks.OUTDOOR_PULL_BOX.get(), RadiocraftBlocks.PANIC_BUTTON.get(),
					RadiocraftBlocks.YELLOW_PULL_STATION.get(), RadiocraftBlocks.WHITE_PULL_STATION.get(),
					RadiocraftBlocks.YELLOW_OUTDOOR_PULL_BOX.get(), RadiocraftBlocks.WHITE_OUTDOOR_PULL_BOX.get()).build(null));
	public static final Supplier<BlockEntityType<com.arrl.radiocraft.common.blockentities.mesh.FireAlarmControllerBlockEntity>> FIRE_ALARM_CONTROLLER = BLOCK_ENTITY_TYPES.register("fire_alarm_controller",
			() -> BlockEntityType.Builder.of(com.arrl.radiocraft.common.blockentities.mesh.FireAlarmControllerBlockEntity::new, RadiocraftBlocks.FIRE_ALARM_CONTROLLER.get()).build(null));
	public static final Supplier<BlockEntityType<com.arrl.radiocraft.common.blockentities.mesh.ScadaRtuBlockEntity>> SCADA_RTU = BLOCK_ENTITY_TYPES.register("scada_rtu",
			() -> BlockEntityType.Builder.of(com.arrl.radiocraft.common.blockentities.mesh.ScadaRtuBlockEntity::new, RadiocraftBlocks.SCADA_RTU.get()).build(null));
	public static final Supplier<BlockEntityType<com.arrl.radiocraft.common.blockentities.mesh.ScadaMasterBlockEntity>> SCADA_MASTER = BLOCK_ENTITY_TYPES.register("scada_master",
			() -> BlockEntityType.Builder.of(com.arrl.radiocraft.common.blockentities.mesh.ScadaMasterBlockEntity::new, RadiocraftBlocks.SCADA_MASTER.get()).build(null));

}
