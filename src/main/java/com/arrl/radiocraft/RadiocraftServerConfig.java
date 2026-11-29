package com.arrl.radiocraft;

import com.arrl.radiocraft.common.radio.Band;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class RadiocraftServerConfig {

	public static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();
	public static final ModConfigSpec SPEC;
	public static final ModConfigSpec.ConfigValue<Integer> MICROWAVE_DISH_RANGE;
	public static final ModConfigSpec.ConfigValue<Double> MICROWAVE_HORN_RANGE_FACTOR;
	public static final ModConfigSpec.ConfigValue<Integer> MICROWAVE_BLACKOUT_LOSS;
	public static final ModConfigSpec.ConfigValue<Double> MICROWAVE_BEAM_WIDTH;
	public static final ModConfigSpec.ConfigValue<Integer> MICROWAVE_INTERFERENCE_MHZ;
	public static final ModConfigSpec.ConfigValue<Integer> MICROWAVE_MAX_HOPS;
	public static final ModConfigSpec.ConfigValue<Integer> COMMERCIAL_STATION_RANGE;
	public static final ModConfigSpec.ConfigValue<Integer> MICROWAVE_POWER_USE;
	public static final ModConfigSpec.ConfigValue<Integer> DIRECTION_FINDER_POWER_USE;
	public static final ModConfigSpec.ConfigValue<Integer> MICROWAVE_SEARCH_SECONDS;
	public static final ModConfigSpec.ConfigValue<Integer> MANPACK_RECEIVE_USE;
	public static final ModConfigSpec.ConfigValue<Integer> MANPACK_TRANSMIT_USE;

	public static final ModConfigSpec.ConfigValue<Integer> HF_FREQUENCY_STEP;
	public static final ModConfigSpec.ConfigValue<Integer> VHF_FREQUENCY_STEP;
	public static final ModConfigSpec.ConfigValue<Integer> ANTENNA_UPDATE_DELAY;
	public static final ModConfigSpec.IntValue ANTENNA_WIRE_MAX_LENGTH;
	public static final ModConfigSpec.IntValue ANTENNA_WIRE_BLOCKS_PER_ITEM;

	public static final ModConfigSpec.ConfigValue<Double> HANDHELD_MAX_GAIN;
	public static final ModConfigSpec.ConfigValue<Double> HANDHELD_MAX_MIC_GAIN;

    public static final ModConfigSpec.ConfigValue<Boolean> CALLSIGN_PERMISSIONS_ENABLED;
	public static final ModConfigSpec.ConfigValue<Boolean> CALLSIGN_SELF_ASSIGN;
	/** How commercial frequency licenses are issued (2026-11-10). */
	public static final ModConfigSpec.EnumValue<LicensingMode> COMMERCIAL_LICENSING;
	/** Real days a satellite stays on orbit after its launch (2026-11-11, doc/SatellitePlan.md). */
	public static final ModConfigSpec.ConfigValue<Integer> SATELLITE_DECAY_DAYS;
	/** Doppler shift on satellites' frequencies (2026-11-12). */
	public static final ModConfigSpec.ConfigValue<Boolean> SATELLITE_DOPPLER;
	/** Rare night passes in the Earth's shadow on a flat battery (2026-11-12). */
	public static final ModConfigSpec.ConfigValue<Boolean> SATELLITE_ECLIPSES;

	/**
	 * VILLAGER: cartographers sell blank licenses players claim themselves; ADMIN: only operators issue them
	 * ({@code /license grant}); OFF: no licensing (no programmer prompt, the FCC app flags nothing).
	 */
	public enum LicensingMode { VILLAGER, ADMIN, OFF }
	public static final ModConfigSpec.EnumValue<CwKeying> CW_KEYING;

	/** How CW is sent from a radio's screen (proposal). Both have the keyboard key ({@code key.radiocraft.cw_key}). */
	public enum CwKeying { TRUE_MORSE, CHAT_MORSE }
	public static final ModConfigSpec.ConfigValue<String> CALLSIGN_DIGITS;
	public static final ModConfigSpec.ConfigValue<java.util.List<? extends String>> CALLSIGN_PREFIXES;
	public static final ModConfigSpec.ConfigValue<Integer> CALLSIGN_ZONE_RADIUS;
	public static final ModConfigSpec.EnumValue<com.arrl.radiocraft.common.radio.Callsigns.RepeaterMode> REPEATER_CALLSIGN_MODE;

	public static final ModConfigSpec.ConfigValue<Boolean> REDSTONE_INTERFERENCE_ENABLED;
	public static final ModConfigSpec.ConfigValue<Double> REDSTONE_INTERFERENCE_STRENGTH;
	public static final ModConfigSpec.ConfigValue<Boolean> REDSTONE_INTERFERENCE_ONLY_BAD_SWR;
	public static final ModConfigSpec.ConfigValue<Double> REDSTONE_INTERFERENCE_BAD_SWR;
	public static final ModConfigSpec.ConfigValue<Boolean> REDSTONE_INTERFERENCE_TRANSMIT_ENABLED;
	public static final ModConfigSpec.ConfigValue<Double> REDSTONE_INTERFERENCE_TRANSMIT_CHANCE;

	public static final ModConfigSpec.ConfigValue<Boolean> LIGHTNING_STATIC_ENABLED;
	public static final ModConfigSpec.ConfigValue<Boolean> WIND_ANTENNA_DAMAGE_ENABLED;
	public static final ModConfigSpec.ConfigValue<Integer> ALTERNATOR_FE_AT_256_RPM;
	public static final ModConfigSpec.ConfigValue<Boolean> TAPES_IN_WORLD;
	/** FM broadcast stations may play public internet radio streams, fetched by the server (2026-11-14, off by default). */
	public static final ModConfigSpec.ConfigValue<Boolean> FM_INTERNET_STREAMS;
	/** Streams may come from private, loopback and link-local addresses (a LAN Icecast server, say). */
	public static final ModConfigSpec.ConfigValue<Boolean> FM_STREAM_ALLOW_PRIVATE_HOSTS;
	/** The most internet streams the server fetches at once. */
	public static final ModConfigSpec.ConfigValue<Integer> FM_STREAM_MAX_STREAMS;

	/** How the moderation log keeps voice: as it arrived, or re-encoded narrowband (not available yet). */
	public enum ModerationQuality { ORIGINAL, NARROWBAND }
	public static final ModConfigSpec.ConfigValue<Boolean> MODERATION_RECORD_RADIO;
	public static final ModConfigSpec.ConfigValue<Boolean> MODERATION_RECORD_PROXIMITY;
	public static final ModConfigSpec.ConfigValue<Integer> MODERATION_RETENTION_DAYS;
	public static final ModConfigSpec.ConfigValue<Boolean> MODERATION_METADATA_ONLY;
	public static final ModConfigSpec.ConfigValue<Double> MODERATION_STORAGE_CAP_GB;
	public static final ModConfigSpec.EnumValue<ModerationQuality> MODERATION_ARCHIVE_QUALITY;
	public static final ModConfigSpec.ConfigValue<Boolean> MODERATION_NOTICE;
	public static final ModConfigSpec.ConfigValue<Integer> ALTERNATOR_STRESS_AT_256_RPM;
	public static final ModConfigSpec.ConfigValue<Boolean> SOLAR_EVENTS_ENABLED;
	public static final ModConfigSpec.ConfigValue<Double> LIGHTNING_STATIC_STRENGTH;
	public static final ModConfigSpec.ConfigValue<Integer> LIGHTNING_STATIC_RANGE;

	public static final ModConfigSpec.ConfigValue<Boolean> ANTENNA_TUNER_ENABLED;

	public static final ModConfigSpec.ConfigValue<Boolean> RADIO_POWER_REQUIRED;
	public static final ModConfigSpec.ConfigValue<Double> BARE_CONNECTOR_RANGE;
	public static final ModConfigSpec.ConfigValue<Double> LEAKY_FEEDER_RANGE;
	public static final ModConfigSpec.ConfigValue<Double> LEAKY_FEEDER_LOSS_SCALE;
	public static final ModConfigSpec.ConfigValue<Double> LEAKY_FEEDER_PASSIVE_LOSS_DB;
	/** RF through the blocks around a station, by what they are made of (2026-11-20; see {@code RfMaterial}). */
	public static final ModConfigSpec.ConfigValue<Boolean> TERRAIN_MATERIALS;
	public static final ModConfigSpec.ConfigValue<Integer> TERRAIN_MATERIAL_RANGE;
	public static final ModConfigSpec.ConfigValue<Integer> TERRAIN_MATERIAL_RANGE_CEILING;
	public static final ModConfigSpec.ConfigValue<Double> TERRAIN_MATERIAL_MAX_DB;
	public static final ModConfigSpec.ConfigValue<Double> TERRAIN_BEND_DB;
	public static final ModConfigSpec.ConfigValue<Double> RF_WOOD_DB;
	public static final ModConfigSpec.ConfigValue<Double> RF_EARTH_DB;
	public static final ModConfigSpec.ConfigValue<Double> RF_ROCK_DB;
	public static final ModConfigSpec.ConfigValue<Double> RF_WATER_DB;
	public static final ModConfigSpec.ConfigValue<Double> RF_METAL_DB;
	public static final ModConfigSpec.ConfigValue<Integer> TERRAIN_MATERIAL_PROFILES_PER_TICK;
	/** Fire alarms and SCADA (2026-11-10): how far a built-in antenna reaches, and the fire alarm mesh's hop limit. */
	public static final ModConfigSpec.ConfigValue<Double> MESH_INTERNAL_ANTENNA_RANGE;
	public static final ModConfigSpec.ConfigValue<Integer> MESH_HOP_LIMIT;
	
	public static final ModConfigSpec.ConfigValue<Double> DUMMY_LOAD_RANGE;
	public static final ModConfigSpec.ConfigValue<Double> DUMMY_LOAD_STRENGTH;

	public static final ModConfigSpec.ConfigValue<Double> TNC_MIN_SNR;
	public static final ModConfigSpec.ConfigValue<Double> TNC_MIN_SIGNAL;
	public static final ModConfigSpec.ConfigValue<Integer> TNC_DIGIPEAT_DELAY_TICKS;
	public static final ModConfigSpec.ConfigValue<Integer> TNC_DIGIPEAT_MAX_HOPS;
	public static final ModConfigSpec.ConfigValue<Integer> TNC_BEACON_INTERVAL_SECONDS;
	public static final ModConfigSpec.ConfigValue<Double> FAX_SECONDS_MAP;
	public static final ModConfigSpec.ConfigValue<Double> FAX_SECONDS_PER_PAGE;
	public static final ModConfigSpec.ConfigValue<Double> FAX_SECONDS_ENCHANTED;
	public static final ModConfigSpec.ConfigValue<Double> FAX_SECONDS_PAPER;
	public static final ModConfigSpec.ConfigValue<Double> FAX_SLOWER_10M;
	public static final ModConfigSpec.ConfigValue<Double> FAX_SLOWER_20M;
	public static final ModConfigSpec.ConfigValue<Double> FAX_SLOWER_40M;
	public static final ModConfigSpec.ConfigValue<Double> FAX_SLOWER_80M;
	public static final ModConfigSpec.ConfigValue<Double> FAX_MICROWAVE_FASTER;
	public static final ModConfigSpec.ConfigValue<Double> FAX_PACKET_LOSS;
	public static final ModConfigSpec.ConfigValue<Double> FAX_SOLID_SIGNAL;
	public static final ModConfigSpec.ConfigValue<Integer> FAX_PACKET_RETRIES;
	public static final ModConfigSpec.ConfigValue<Integer> APRS_MESSAGE_RETRY_SECONDS;
	public static final ModConfigSpec.ConfigValue<Integer> APRS_TERMINAL_POWER_USE;
	public static final ModConfigSpec.ConfigValue<Integer> PABX_POWER_USE;
	public static final ModConfigSpec.ConfigValue<Integer> PABX_MASTER_DIGITS;
	public static final ModConfigSpec.ConfigValue<Double> PHONE_POWER_USE;
	public static final ModConfigSpec.ConfigValue<Double> PHONE_PA_CALL_MULTIPLIER;
	public static final ModConfigSpec.ConfigValue<Integer> AUTOPATCH_INACTIVITY_SECONDS;
	public static final ModConfigSpec.ConfigValue<Integer> APRS_MESSAGE_RETRIES;
	public static final ModConfigSpec.ConfigValue<Boolean> APRS_BEACON_DEFAULT;
	public static final ModConfigSpec.ConfigValue<Boolean> APRS_DIGIPEAT_DEFAULT;
	public static final ModConfigSpec.ConfigValue<Integer> APRS_CONTACT_LAMP_MINUTES;
	public static final ModConfigSpec.ConfigValue<Boolean> APRS_H19_STAINED_GLASS;
	public static final ModConfigSpec.ConfigValue<Double> HANDHELD_APRS_FREQUENCY_MHZ;
	public static final ModConfigSpec.ConfigValue<Integer> HANDHELD_APRS_BEACON_SECONDS;
	public static final ModConfigSpec.ConfigValue<Double> ANTENNA_TUNER_MAX_SWR;
	public static final ModConfigSpec.ConfigValue<Integer> AUTO_TUNER_POWER_USE;
	public static final ModConfigSpec.ConfigValue<Integer> SATELLITE_TRACKER_POWER_USE;
	public static final ModConfigSpec.ConfigValue<Double> AMPLIFIER_POWER_GAIN;
	public static final ModConfigSpec.ConfigValue<Integer> AMPLIFIER_POWER_USE;
	public static final ModConfigSpec.ConfigValue<Integer> AMPLIFIER_STANDBY_POWER_USE;
	public static final ModConfigSpec.ConfigValue<Double> COAX_LOSS;
	public static final ModConfigSpec.ConfigValue<Integer> SCADA_POWER_USE;
	public static final ModConfigSpec.ConfigValue<Double> RADIO_BLOW_SWR;
	public static final ModConfigSpec.ConfigValue<Double> RADIO_BLOW_CHANCE;
	public static final ModConfigSpec.ConfigValue<Double> RADIO_EXPLODE_CHANCE;
	public static final ModConfigSpec.ConfigValue<Double> ANTENNA_TUNER_LOSS;

	public static final ModConfigSpec.ConfigValue<Boolean> VOICE_PROCESSING_ENABLED;
	public static final ModConfigSpec.ConfigValue<Integer> VOICE_BAND_LOW;
	public static final ModConfigSpec.ConfigValue<Integer> VOICE_BAND_HIGH;
	public static final ModConfigSpec.ConfigValue<Double> VOICE_DRIVE;
	public static final ModConfigSpec.ConfigValue<Double> VOICE_LEVEL_SMOOTHING;
	public static final ModConfigSpec.ConfigValue<Double> VHF_NOISE_FLOOR;
	public static final ModConfigSpec.ConfigValue<Double> SKIP_FADING_DEPTH;
	public static final ModConfigSpec.ConfigValue<Double> SKIP_MULTIPATH_DEPTH;
	public static final ModConfigSpec.ConfigValue<Double> DESENSE_RANGE;
	public static final ModConfigSpec.ConfigValue<Double> DESENSE_SEPARATION_MHZ;
	public static final ModConfigSpec.ConfigValue<Double> DESENSE_DEPTH;
	public static final ModConfigSpec.ConfigValue<Double> LOS_SOLAR_NOISE_SHARE;
	public static final ModConfigSpec.ConfigValue<Double> BLACKOUT_LOS_DISTORTION;

	public static final ModConfigSpec.ConfigValue<Boolean> TELETYPE_NEEDS_RADIO;
	public static final ModConfigSpec.ConfigValue<Boolean> WEFAX_SOLAR_ALWAYS;
	public static final ModConfigSpec.ConfigValue<Integer> IONOSPHERIC_BULLETIN_MINUTES;
	public static final ModConfigSpec.ConfigValue<Integer> SOLAR_FORECAST_MINUTES;
	public static final ModConfigSpec.ConfigValue<Boolean> WEFAX_WEATHER_ALWAYS;
	public static final ModConfigSpec.ConfigValue<Integer> WEFAX_BULLETIN_SECONDS;
	public static final ModConfigSpec.ConfigValue<Integer> AURORA_LATITUDE;
	public static final ModConfigSpec.ConfigValue<Boolean> AURORA_AT_ANY_Z;
	public static final ModConfigSpec.ConfigValue<Integer> AURORA_VHF_MIN_RANGE;
	public static final ModConfigSpec.ConfigValue<Integer> AURORA_VHF_MAX_RANGE;
	public static final ModConfigSpec.ConfigValue<Double> AURORA_VHF_STRENGTH;
	public static final ModConfigSpec.ConfigValue<Boolean> SPORADIC_E_ENABLED;
	public static final ModConfigSpec.ConfigValue<Double> SPORADIC_E_CHANCE_PER_DAY;
	public static final ModConfigSpec.ConfigValue<Integer> SPORADIC_E_MIN_RANGE;
	public static final ModConfigSpec.ConfigValue<Integer> SPORADIC_E_MAX_RANGE;
	public static final ModConfigSpec.ConfigValue<Double> SPORADIC_E_STRENGTH;
	public static final ModConfigSpec.ConfigValue<Double> AURORA_STATIC;

	public static final ModConfigSpec.ConfigValue<Double> TOWER_FOOTHOLD_BREAK_CHANCE;
	public static final ModConfigSpec.ConfigValue<Integer> DESK_MIC_TIMEOUT_SECONDS;
	public static final ModConfigSpec.ConfigValue<Boolean> WIRE_HAZARDS_ENABLED;
	public static final ModConfigSpec.ConfigValue<Double> WIRE_FAULT_DRAIN;
	public static final ModConfigSpec.ConfigValue<Integer> WIRE_SHORT_BURN_SECONDS;
	public static final ModConfigSpec.ConfigValue<Double> WIRE_WATER_DAMAGE;
	public static final ModConfigSpec.ConfigValue<Integer> WIRE_WATER_RANGE;
	public static final ModConfigSpec.ConfigValue<Double> WIRE_WATER_BATTERY_IGNITE_CHANCE;
	public static final ModConfigSpec.ConfigValue<Double> WIRE_ZAP_DAMAGE;
	public static final ModConfigSpec.ConfigValue<Integer> WIRE_ZAP_MULTIPLIER;
	public static final ModConfigSpec.ConfigValue<Boolean> BATTERY_FIRES_ENABLED;
	public static final ModConfigSpec.ConfigValue<Integer> BATTERY_BURN_SECONDS;
	public static final ModConfigSpec.ConfigValue<Integer> BATTERY_EXPLODE_GROUP;
	public static final ModConfigSpec.ConfigValue<Double> BATTERY_EXPLOSION_POWER_PER_BATTERY;
	public static final ModConfigSpec.ConfigValue<Double> BATTERY_EXPLOSION_MAX_POWER;
	public static final ModConfigSpec.ConfigValue<Integer> BATTERY_LIGHTNING_WIRE_RANGE;
	public static final ModConfigSpec.ConfigValue<Double> ANTENNA_LIGHTNING_CHANCE;
	public static final ModConfigSpec.ConfigValue<Integer> ANTENNA_LIGHTNING_RANGE;
	public static final ModConfigSpec.ConfigValue<Boolean> LIGHTNING_ANTENNA_DAMAGE;
	public static final ModConfigSpec.ConfigValue<Boolean> LIGHTNING_BREAKS_CARRIED_RADIOS;
	// Integrations with other mods (maintainer, 2026-11-29): each only works with its mod installed and its switch on.
	public static final ModConfigSpec.ConfigValue<Boolean> INTEGRATION_CURIOS;
	public static final ModConfigSpec.ConfigValue<Boolean> INTEGRATION_CREATE;
	public static final ModConfigSpec.ConfigValue<Boolean> INTEGRATION_SABLE;
	public static final ModConfigSpec.ConfigValue<Boolean> INTEGRATION_ANOTHER_WEATHER_MOD;
	public static final ModConfigSpec.ConfigValue<Boolean> INTEGRATION_TRAVELERS_BACKPACK;
	public static final ModConfigSpec.ConfigValue<Boolean> INTEGRATION_EMI;
	public static final ModConfigSpec.ConfigValue<Boolean> INTEGRATION_LOOTR;
	public static final ModConfigSpec.ConfigValue<Boolean> INTEGRATION_CC_TWEAKED;
	public static final ModConfigSpec.ConfigValue<Boolean> INTEGRATION_SOPHISTICATED_BACKPACKS;
	public static final ModConfigSpec.ConfigValue<Boolean> INTEGRATION_BLUEMAP;
	public static final ModConfigSpec.ConfigValue<Boolean> INTEGRATION_OPEN_PARTIES_AND_CLAIMS;
	public static final ModConfigSpec.ConfigValue<Double> LIGHTNING_MANPACK_EXTRA_DAMAGE;
	public static final ModConfigSpec.ConfigValue<Double> LIGHTNING_COAX_BURN_CHANCE;
	public static final ModConfigSpec.ConfigValue<Double> LIGHTNING_BATTERY_IGNITE_CHANCE;
	public static final ModConfigSpec.ConfigValue<Boolean> GUIDE_ON_FIRST_JOIN;

	public static final ModConfigSpec.ConfigValue<Boolean> TERRAIN_ENABLED;
	public static final ModConfigSpec.ConfigValue<Boolean> TERRAIN_LINE_OF_SIGHT;
	public static final ModConfigSpec.ConfigValue<Boolean> TERRAIN_SKY_VIEW;
	public static final ModConfigSpec.ConfigValue<Integer> TERRAIN_ATLAS_MAX_CHUNKS;
	public static final ModConfigSpec.ConfigValue<Integer> TERRAIN_REFRESH_CHUNKS_PER_TICK;
	public static final ModConfigSpec.ConfigValue<Boolean> TERRAIN_WORLDGEN_FILL;
	public static final ModConfigSpec.ConfigValue<Integer> TERRAIN_WORLDGEN_CHUNKS_PER_TICK;
	public static final ModConfigSpec.ConfigValue<Double> TERRAIN_RECALCULATE_SECONDS;
	public static final ModConfigSpec.ConfigValue<Integer> TERRAIN_CLIFF_RISE;
	public static final ModConfigSpec.ConfigValue<Double> TERRAIN_CLIFF_LOSS_DB;
	public static final ModConfigSpec.ConfigValue<Double> TERRAIN_CLIFF_MAX_LOSS_DB;
	public static final ModConfigSpec.ConfigValue<Double> SKIP_LAYER_HEIGHT_KM;
	public static final ModConfigSpec.ConfigValue<Boolean> TERRAIN_RADIO_HORIZON;
	public static final ModConfigSpec.ConfigValue<Double> TERRAIN_REFERENCE_HEIGHT;
	public static final ModConfigSpec.ConfigValue<Double> TERRAIN_HORIZON_MAX_SCALE;
	public static final ModConfigSpec.ConfigValue<Integer> SKIP_MAX_HOPS;
	/** NVIS, near vertical incidence skywave (2026-11-20, see {@code Nvis}). */
	public static final ModConfigSpec.ConfigValue<Boolean> NVIS_ENABLED;
	public static final ModConfigSpec.ConfigValue<Double> NVIS_RANGE;
	public static final ModConfigSpec.ConfigValue<Double> NVIS_STRENGTH;
	public static final ModConfigSpec.ConfigValue<Double> NVIS_MAX_WINDOW_START;
	/** Far-away stations on the air in every world (2026-11-20, see {@code DistantStations}). */
	public static final ModConfigSpec.ConfigValue<Boolean> BUZZER_ENABLED;
	public static final ModConfigSpec.ConfigValue<String> BUZZER_POSITION;
	public static final ModConfigSpec.ConfigValue<Boolean> W1AW_ENABLED;
	public static final ModConfigSpec.ConfigValue<String> W1AW_POSITION;
	public static final ModConfigSpec.ConfigValue<String> W1AW_PRACTICE_FILE;
	/** Each player's own log, filled in by itself (2026-11-21, see {@code PlayerLogs}). */
	public static final ModConfigSpec.ConfigValue<Boolean> AUTO_LOG;
	/** Villages on the Air (2026-11-21, see {@code Vota}). */
	public static final ModConfigSpec.ConfigValue<Boolean> VOTA_ENABLED;
	public static final ModConfigSpec.ConfigValue<Integer> VOTA_CONTACTS;
	public static final ModConfigSpec.ConfigValue<Double> SKIP_HOP_LOSS;
	public static final ModConfigSpec.ConfigValue<java.util.List<? extends String>> SKIP_MULTI_HOP_BANDS;
	public static final ModConfigSpec.ConfigValue<Double> TERRAIN_SKY_FADE;
	public static final ModConfigSpec.ConfigValue<Double> TERRAIN_INDOOR_VHF_LOSS_DB;
	public static final ModConfigSpec.ConfigValue<Double> TERRAIN_INDOOR_HF_LOSS_DB;

	public static final ModConfigSpec.ConfigValue<Double> CRYSTAL_SAND_CHANCE;
	public static final ModConfigSpec.ConfigValue<Integer> CRYSTAL_POOR_WEIGHT;
	public static final ModConfigSpec.ConfigValue<Integer> CRYSTAL_GOOD_WEIGHT;
	public static final ModConfigSpec.ConfigValue<Integer> CRYSTAL_PURE_WEIGHT;
	public static final ModConfigSpec.ConfigValue<Double> CRYSTAL_PURE_NOISE_FACTOR;
	public static final ModConfigSpec.ConfigValue<Double> CRYSTAL_POOR_EXTRA_NOISE;
	public static final ModConfigSpec.ConfigValue<Double> CRYSTAL_POOR_DRIFT_HZ;

	/** Every band's distances times this (2026-11-18): a server on a smaller or bigger map scales them all at once. */
	public static final ModConfigSpec.ConfigValue<Double> BAND_RANGE_MULTIPLIER;

	public record BandConfig(String name, ModConfigSpec.ConfigValue<Integer> losRange, ModConfigSpec.ConfigValue<Integer> minSkipDay, ModConfigSpec.ConfigValue<Integer> maxSkipDay, ModConfigSpec.ConfigValue<Integer> minSkipNight, ModConfigSpec.ConfigValue<Integer> maxSkipNight, ModConfigSpec.ConfigValue<Double> minFrequency, ModConfigSpec.ConfigValue<Double> maxFrequency) {
		public Band getBand() {
			// Doubles in the file: TOML reads every decimal back as a Double, and a Float value would fail its check and be
			// rewritten on every load (the file watcher then reloads it, forever).
			// Every distance times band_range_multiplier (2026-11-18): line of sight, the skip zone and the skip window
			// together, so they still meet where they did.
			double k = BAND_RANGE_MULTIPLIER.get();
			return new Band(name, scale(losRange.get(), k), scale(minSkipDay.get(), k), scale(maxSkipDay.get(), k), scale(minSkipNight.get(), k),
					scale(maxSkipNight.get(), k), minFrequency.get().floatValue(), maxFrequency.get().floatValue());
		}

		private static int scale(int blocks, double k) {
			return (int)Math.round(blocks * k);
		}
	}

	public static final Map<String, BandConfig> BAND_CONFIGS = new ConcurrentHashMap<>();

	public static final ModConfigSpec.ConfigValue<java.util.List<? extends String>> BAND_PLAN_SEGMENTS;
	public static final ModConfigSpec.ConfigValue<java.util.List<? extends String>> BAND_PLAN_MARKERS;
	public static final ModConfigSpec.ConfigValue<Double> MARS_MOD_SPLATTER;
	public static final ModConfigSpec.EnumValue<com.arrl.radiocraft.common.radio.MarineChannels.Region> MARINE_CHANNEL_PLAN;
		public static final ModConfigSpec.ConfigValue<Boolean> CAMERA_ENABLED;
	public static final ModConfigSpec.ConfigValue<Boolean> REPEATER_LOOP_PROTECTION;
	public static final ModConfigSpec.ConfigValue<Double> CAMERA_COOLDOWN_SECONDS;
	public static final ModConfigSpec.ConfigValue<Integer> CAMERA_PHOTO_CAP;
	public static final ModConfigSpec.ConfigValue<Integer> COMPUTER_STORAGE_KB;
	public static final ModConfigSpec.ConfigValue<Integer> COMPUTER_MAX_FILES;
	public static final ModConfigSpec.ConfigValue<Integer> COMPUTER_POWER_USE;
	public static final ModConfigSpec.ConfigValue<Integer> ADSB_FULL_RANGE_Y;
	public static final ModConfigSpec.ConfigValue<Integer> ADSB_MIN_RANGE;
	public static final ModConfigSpec.ConfigValue<Integer> ADSB_MAX_RANGE;
	public static final ModConfigSpec.ConfigValue<Integer> ADSB_BEACON_POWER_USE;
	public static final ModConfigSpec.ConfigValue<Integer> ADSB_RECEIVER_POWER_USE;
	public static final ModConfigSpec.ConfigValue<Boolean> REAL_WORLD_INTERFACE_ENABLED;
	public static final ModConfigSpec.ConfigValue<Boolean> REAL_WORLD_INTERFACE_OP_ONLY;
	public static final ModConfigSpec.ConfigValue<Boolean> REAL_WORLD_SELF_LICENCE;
	public static final ModConfigSpec.ConfigValue<Boolean> CALLSIGN_SEARCH_PUBLIC;
	public static final ModConfigSpec.ConfigValue<Boolean> REAL_WORLD_BRIDGE_STATIONS;
	public static final ModConfigSpec.ConfigValue<java.util.List<? extends String>> REAL_WORLD_INTERFACES;

	/**
	 * Config key prefix for a band's settings. The amateur bands keep their old keys ({@code 20mm_los}: the band name
	 * plus "m_"), so existing server configs still load; the commercial bands use {@code low_band_los}.
	 */
	public static String configKeyPrefix(String bandName) {
		return bandName.matches("[0-9]+c?m") ? bandName + "m_" : bandName + "_";
	}

	private static String sectionName(Band band) {
		return switch(band.name()) {
			case "2m" -> "2m band settings, also known as VHF";
			case Band.LOW_BAND -> "Commercial Low Band (30-50 MHz)";
			case Band.VHF_COMMERCIAL -> "Commercial VHF (150-174 MHz and marine)";
			case Band.CB -> "Citizens Band (26.965-27.405 MHz)";
			case Band.AIRBAND -> "Airband (118-137 MHz, AM)";
			case Band.FM_BROADCAST -> "FM broadcast (88-108 MHz)";
			default -> band.name() + " band settings";
		};
	}

	static {
		BUILDER.push("Antenna Options ( * = Restart game to take effect)");
		ANTENNA_UPDATE_DELAY = BUILDER.comment(" Delay in seconds of an antenna to recalculate it's state after being changed #default 5").defineInRange("antenna_update_delay", 5, 0, 600);
		ANTENNA_WIRE_MAX_LENGTH = BUILDER.comment(" Longest antenna wire that can be strung between two holders, in blocks (an 80m half wave is 40) #default 64")
				.defineInRange("antenna_wire_max_length", 64, 2, 512);
		ANTENNA_WIRE_BLOCKS_PER_ITEM = BUILDER.comment(" Stringing a wire uses one antenna wire item per this many blocks of it (or part), given back when it is",
				" taken down; 0 for one item per wire whatever its length #default 16").defineInRange("antenna_wire_blocks_per_item", 16, 0, 512);
		BUILDER.pop();

		BUILDER.push("Band Options ( * = Restart game to take effect)");
		HF_FREQUENCY_STEP = BUILDER.comment(" The minimum step size for a HF frequency, in Hz #default 1000").defineInRange("hf_frequency_step", 1_000, 1, 1_000_000);
		VHF_FREQUENCY_STEP = BUILDER.comment(" The channel step of VHF radios (handhelds, base stations, receivers), in Hz #default 20000").defineInRange("vhf_frequency_step", 20_000, 1, 1_000_000);
		BUILDER.pop();

		BUILDER.comment(" While name and frequency are to measures of the same principle, when we refer to a band like say 10m, we mean a range of actual frequencies that aren't exactly 10m in name");
		BUILDER.comment(" Band names like 10m are just for human convenience (so you don't have to say radio capable of 144MHz to 146MHz");

		BAND_RANGE_MULTIPLIER = BUILDER.comment(" Multiplies every band's distances below: line of sight, the skip zone and the skip window together (0.5 for",
				" half the range on a small map, 2 for twice as far)").defineInRange("band_range_multiplier", 1.0, 0.05, 20.0);

		BAND_CONFIGS.clear();
		for(Band band : Band.getAllDefaults()) {
			BUILDER.push(sectionName(band));
			String key = configKeyPrefix(band.name());
			BAND_CONFIGS.put(band.name(), new BandConfig(
					band.name(),
					BUILDER.comment(" Line of sight range for this band").define(key + "los", band.losRange()),
					BUILDER.comment(" minimum range for the skip effect during the day").define(key + "minSkipDay", band.minSkipDay()),
					BUILDER.comment(" maximum range for the skip effect during the day").define(key + "maxSkipDay", band.maxSkipDay()),
					BUILDER.comment(" minimum range for the skip effect during the night").define(key + "minSkipNight", band.minSkipNight()),
					BUILDER.comment(" maximum range for the skip effect during the night").define(key + "maxSkipNight", band.maxSkipNight()),
					BUILDER.comment(" The minimum frequency for this band").defineInRange(key + "minFrequency", (double)band.minFrequency(), 0.0D, 1.0E12D),
					BUILDER.comment(" The maximum frequency for this band").defineInRange(key + "maxFrequency", (double)band.maxFrequency(), 0.0D, 1.0E12D)
			));
			BUILDER.pop();
		}

		BUILDER.push("Band Plan");
		BUILDER.comment(" What the Band Plan sheet (and later the radio computer) shows. Edit freely; players see the change when they",
				" next open the sheet. Each segment is \"<from MHz>-<to MHz>|<use>|<colour>\", the colour one of " + String.join(", ", com.arrl.radiocraft.common.radio.bandplan.BandPlan.COLOURS) + ",",
				" and each marker is \"<MHz>|<label>\". Segments and markers are drawn on the band whose range holds them.");
		BAND_PLAN_SEGMENTS = BUILDER.comment(" Segments of the band plan").defineListAllowEmpty("band_plan_segments",
				com.arrl.radiocraft.common.radio.bandplan.BandPlan.DEFAULT_SEGMENTS, () -> "144.000-144.100|CW|cw",
				o -> o instanceof String s && com.arrl.radiocraft.common.radio.bandplan.BandPlan.parseSegment(s) != null);
		BAND_PLAN_MARKERS = BUILDER.comment(" Markers for single frequencies (a net, the APRS channel, a calling frequency)").defineListAllowEmpty("band_plan_markers",
				com.arrl.radiocraft.common.radio.bandplan.BandPlan.DEFAULT_MARKERS, () -> "146.520|National simplex calling",
				o -> o instanceof String s && com.arrl.radiocraft.common.radio.bandplan.BandPlan.parseMarker(s) != null);
		BUILDER.pop();

		BUILDER.push("MARS Mod");
		MARS_MOD_SPLATTER = BUILDER.comment(" How much further than usual a transmission outside its band splatters onto the frequencies next to it",
				" (a MARS-modded rig's filters are not made for it). 1 = no worse than in band").defineInRange("mars_mod_splatter", 2.0D, 1.0D, 5.0D);
		BUILDER.pop();

		BUILDER.push("Marine Radios");
		MARINE_CHANNEL_PLAN = BUILDER.comment(" The VHF marine channel plan the marine radios follow. US: the US plan (simplex \"A\" channels such as 22A,",
				" duplex marine operator channels 24-28 and 84-87, and the NOAA weather channels WX1-WX7, receive only).",
				" INTERNATIONAL: the ITU plan (more duplex channels, no A channels, no weather channels)").defineEnum("marine_channel_plan", com.arrl.radiocraft.common.radio.MarineChannels.Region.US);
		BUILDER.pop();

		BUILDER.push("Camera");
		CAMERA_ENABLED = BUILDER.comment(" Cameras take photos. Each photo is a 16 KB picture the player's game sends up in four small packets, only",
				" after the server has fired the shutter; off stops all of that").define("camera_enabled", true);
		CAMERA_COOLDOWN_SECONDS = BUILDER.comment(" Seconds before a camera can take the next photo (the film advance). Also how often one player can send a",
				" picture up").defineInRange("camera_cooldown_seconds", 3.0D, 1.0D, 600.0D);
		CAMERA_PHOTO_CAP = BUILDER.comment(" Most photos one player may keep in this world (each is a map file). 0: no limit. A player at the limit is",
				" offered their oldest photos to delete (/radiocraft photos); deleting one blanks it and frees a place. Players in",
				" creative mode and operators are not limited").defineInRange("camera_photo_cap", 0, 0, 100000);
		BUILDER.pop();

		BUILDER.push("Radio Computer");
		COMPUTER_STORAGE_KB = BUILDER.comment(" Disk space of each radio computer, in KB (1024 = 1 MB): documents, pictures (16 KB each), logbooks and",
				" frequency lists. Kept in the world save, one file per computer").defineInRange("computer_storage_kb", 1024, 64, 65536);
		COMPUTER_MAX_FILES = BUILDER.comment(" Most files one radio computer keeps").defineInRange("computer_max_files", 256, 16, 4096);
		COMPUTER_POWER_USE = BUILDER.comment(" Power a radio computer draws per tick from the power wire while in use (a screen open, or a program that runs",
				" in the background installed: APRS, fax, pictures); about an HF radio receiving. radios_need_power = false runs it free")
				.defineInRange("computer_power_use", 8, 0, 10000);
		BUILDER.pop();

		BUILDER.push("Satellites");
		SATELLITE_DECAY_DAYS = BUILDER.comment(" Real days a satellite stays on orbit after its contract launches it; then its orbit decays and it comes",
				" down (its licenses stay as keepsakes). SATTRACK warns in its last week").defineInRange("satellite_decay_days", 90, 1, 3650);
		SATELLITE_DOPPLER = BUILDER.comment(" Doppler shift: a satellite is heard a few kHz high as it comes up, on frequency overhead and a few kHz low",
				" as it goes (about 3.4 kHz at the ends of a pass on 2m), so FM receivers must retune to keep it; it hears its",
				" uplink shifted the same way. SATTRACK shows the shift").define("satellite_doppler", false);
		SATELLITE_ECLIPSES = BUILDER.comment(" Eclipses: now and then (a 1 in 20 chance each time round its orbit at night) a satellite is in the Earth's",
				" shadow on a flat battery and silent until it comes out; its telemetry shows the battery low for a while after")
				.define("satellite_eclipses", false);
		BUILDER.pop();

		BUILDER.push("ADS-B");
		ADSB_FULL_RANGE_Y = BUILDER.comment(" How far 1090 MHz ADS-B reaches depends on how high the aircraft flies: at or above this Y (absolute) it is",
				" heard out to adsb_max_range; below it the range falls off steeply (with the square of its height above sea level)",
				" down to adsb_min_range at sea level").defineInRange("adsb_full_range_y", 200, -64, 4096);
		ADSB_MIN_RANGE = BUILDER.comment(" How far an aircraft at sea level (or on the ground below it) is heard, blocks").defineInRange("adsb_min_range", 200, 1, 1000000);
		ADSB_MAX_RANGE = BUILDER.comment(" How far an aircraft at adsb_full_range_y or higher is heard, blocks. 0 = twice the large microwave horn's",
				" range (microwave_dish_range x microwave_horn_range_factor x 2: 18,000 blocks with the defaults)").defineInRange("adsb_max_range", 0, 0, 1000000);
		ADSB_BEACON_POWER_USE = BUILDER.comment(" Power an ADS-B beacon draws per tick while on (radios_need_power = false runs it free)").defineInRange("adsb_beacon_power_use", 2, 0, 10000);
		ADSB_RECEIVER_POWER_USE = BUILDER.comment(" Power an ADS-B receiver draws per tick while on").defineInRange("adsb_receiver_power_use", 4, 0, 10000);
		BUILDER.pop();

		BUILDER.push("Real-World Interface");
		BUILDER.comment(" LICENCE WARNING. The Real-World Interface block links the game's radios to a real radio through this server's",
				" sound card (and a serial port for PTT and COS). What players say on the air in game is then transmitted on real",
				" radio frequencies. Turn it on only if EVERY player who can talk through it holds a real amateur radio licence and",
				" uses their own real callsign, on the real radio's frequency and band, and identifies as the rules require. The",
				" server operator is the control operator of the real station and is responsible for everything it transmits",
				" (in the US, FCC Part 97: no music, no broadcasting, no obscenity, no business, no encryption, station ID every",
				" 10 minutes). Players without a licence must not be able to reach it: keep real_world_interface_op_only on.",
				" The interfaces can only be set up here, in this file; the block's screen only picks one of them by name.");
		REAL_WORLD_INTERFACE_ENABLED = BUILDER.comment(" Turn the Real-World Interface on. Off by default: no sound card or serial port is touched, and",
				" the serial library is not even loaded, while this is false").define("real_world_interface_enabled", false);
		REAL_WORLD_INTERFACE_OP_ONLY = BUILDER.comment(" Only operators (permission level 2) may pick an interface or change a Real-World Interface",
				" block's frequency, mode or Everywhere setting, or switch it on and off").define("real_world_interface_op_only", true);
		REAL_WORLD_SELF_LICENCE = BUILDER.comment(" Let players confirm their own amateur licence on a Real-World Interface's screen. Off by default:",
				" an operator confirms it (on the screen for themselves, or /radiocraft realworld licence <player> grant). In single",
				" player the world's owner always may").define("real_world_self_licence", false);
		REAL_WORLD_BRIDGE_STATIONS = BUILDER.comment(" Let transmissions with no player behind them (FM broadcast stations, beacons, repeater IDs,",
				" tapes, the weather radio's voice) go out through a Real-World Interface. Off by default: music or a recording on a",
				" real amateur frequency is against the rules").define("real_world_bridge_stations", false);
		REAL_WORLD_INTERFACES = BUILDER.comment(" The interfaces, one string each: key=value pairs separated by ;. Only name is needed:",
				"   name=Shack 2m;input=USB Audio CODEC;output=USB Audio CODEC;rate=48000;serial=COM3;ptt=RTS;trigger=VOX",
				" Keys (defaults in brackets): name (up to 24 characters, shown on the block's screen); input and output, part of",
				" the sound card's name as /radiocraft realworld devices lists it [default = the system's]; rate, the card's sample",
				" rate in Hz [48000]; serial, the port for PTT and COS such as COM3 or /dev/ttyUSB0 [none]; ptt, the line that",
				" keys the radio, RTS, DTR or NONE [RTS]; ptt_invert, low to transmit [false]; trigger, what puts the real radio's",
				" audio on the air in game, VOX (its level) or COS (the radio's squelch line on the serial port) [VOX];",
				" vox_threshold, dBFS [-35]; vox_hang, ms the VOX or COS stays open after it drops [800]; cos, CTS or DSR [CTS];",
				" cos_invert, low while receiving [false]; input_gain and output_gain [1.0]; ptt_hang, ms PTT stays keyed after the",
				" last in-game audio [300]; ptt_delay, ms of silence after keying before the audio [150]; timeout, the longest",
				" one transmission may last either way in seconds, like a repeater's time-out timer, 0 for none [180].",
				" A line that does not read is skipped and logged.")
				.defineListAllowEmpty("real_world_interfaces", java.util.List.of(), () -> "name=Shack 2m;input=default;output=default", o -> o instanceof String);
		BUILDER.pop();

		BUILDER.push("VHF Handheld Options");
		HANDHELD_MAX_GAIN = BUILDER.comment(" Maximum output gain").defineInRange("handheld_max_gain", 5.0, 1.0, 25.0);
		HANDHELD_MAX_MIC_GAIN = BUILDER.comment(" Maximum microphone gain").defineInRange("handheld_max_mic_gain", 5.0, 1.0, 25.0);
		BUILDER.pop();

        BUILDER.push("Permissions");
        CALLSIGN_PERMISSIONS_ENABLED = BUILDER.comment(" Require op for callsign configuration").define("callsign_permissions_enabled", true);
        CALLSIGN_SEARCH_PUBLIC = BUILDER.comment(" Let every player use /callsign search, which shows where a callsign's station is. Off by default:",
                " operators only").define("callsign_search_public", false);
        BUILDER.pop();

		BUILDER.push("CW");
		CW_KEYING = BUILDER.comment(" TRUE_MORSE (default since 2026-11-12): CW is keyed by hand only, with the screen's PTT button, the CW key",
				" (Space by default) or an iambic keyer. CHAT_MORSE: as well, a text box under the radio sends typed text as Morse, in time").defineEnum("cw_keying", CwKeying.TRUE_MORSE);
		BUILDER.pop();

		BUILDER.push("Callsigns");
		CALLSIGN_SELF_ASSIGN = BUILDER.comment(" Players may choose their own callsign (asked the first time they use a radio, or /callsign claim). False:",
				" only operators hand them out").define("callsign_self_assign", true);
		COMMERCIAL_LICENSING = BUILDER.comment(" Commercial frequency licenses. VILLAGER: cartographers sell blank VHF and low band licenses that",
				" players claim by right-clicking (a random free frequency and a WQ callsign). ADMIN: only operators issue them",
				" (/license grant); blank ones cannot be claimed. OFF: no licensing at all (the programmer never asks, the FCC app",
				" flags nothing)").defineEnum("commercial_licensing", LicensingMode.VILLAGER);
		CALLSIGN_DIGITS = BUILDER.comment(" Digits players may use in a callsign they choose, e.g. \"0123456789\" or \"3\"").define("callsign_digits", "0123456789");
		CALLSIGN_PREFIXES = BUILDER.comment(" Callsign prefixes players may use (real amateur prefixes: K, W, N, AA to AL, VE, G, 2E, DL, JA, VK ...). A callsign",
				" is a prefix, a digit and one to three letters. \"Choose one for me\" picks a prefix from this list")
				.defineListAllowEmpty("callsign_prefixes", com.arrl.radiocraft.common.radio.Callsigns.DEFAULT_PREFIXES, () -> "K",
						o -> o instanceof String s && s.matches("[A-Z0-9]{1,3}"));
		CALLSIGN_ZONE_RADIUS = BUILDER.comment(" Repeater callsigns (X#XX) carry a digit for how far from spawn they stand: 0 near spawn up to 9 at this many",
				" blocks (or the world border, if nearer)").defineInRange("callsign_zone_radius", 10000, 10, 30000000);
		REPEATER_CALLSIGN_MODE = BUILDER.comment(" Repeater callsigns: EITHER (made up in the X#XX form, or the owner's own callsign), AUTO (X#XX only) or OWN",
								" (the owner's callsign only). New repeaters get an X#XX one, or with OWN their placer's").defineEnum("repeater_callsign_mode", com.arrl.radiocraft.common.radio.Callsigns.RepeaterMode.EITHER);
		REPEATER_LOOP_PROTECTION = BUILDER.comment(" Two repeaters that hear each other's output (one listening where the other transmits, both ways) loop:",
				" off (default), they key each other up with a rising feedback howl until their timeout timers drop them, as real",
				" ones do (one relay a tick, so it costs no more than someone talking). On, a repeater never repeats a",
				" transmission that has already been through it, so loops never start").define("repeater_loop_protection", false);
		BUILDER.pop();

		BUILDER.push("Redstone Interference");
		BUILDER.comment(" Redstone components switching near a station's feedline or antenna add noise to that radio's static.",
				" A single switch is a small pop; a redstone clock is a steady buzz. Long HF bands hear the most, 20m half, 10m and VHF a tenth.");
		REDSTONE_INTERFERENCE_ENABLED = BUILDER.comment(" Set to false to turn redstone interference off entirely").define("redstone_interference_enabled", true);
		REDSTONE_INTERFERENCE_STRENGTH = BUILDER.comment(" Multiplier on how much noise redstone adds (1.0 = default, 0.5 = half, 2.0 = double)").defineInRange("redstone_interference_strength", 1.0, 0.0, 10.0);
		REDSTONE_INTERFERENCE_ONLY_BAD_SWR = BUILDER.comment(" If true, only stations whose antenna SWR is at or above redstone_interference_bad_swr pick up redstone noise").define("redstone_interference_only_bad_swr", false);
		REDSTONE_INTERFERENCE_BAD_SWR = BUILDER.comment(" SWR from which an antenna counts as badly matched, for the option above and for the transmit side").defineInRange("redstone_interference_bad_swr", 2.0, 1.0, 100.0);
		BUILDER.comment(" Transmit side: RF from a transmitting station induces a redstone level (4, more with a bad SWR) in dust near the antenna",
				" (2 blocks for QRP rigs, 6 for full power; with a bad SWR also 10 blocks of the radio and 5 of the coax) and can flip",
				" levers, buttons and torches there. Which blocks are hit is fixed per station until the antenna or SWR changes.");
		REDSTONE_INTERFERENCE_TRANSMIT_ENABLED = BUILDER.comment(" Set to false to stop transmitters affecting redstone").define("redstone_interference_transmit_enabled", true);
		REDSTONE_INTERFERENCE_TRANSMIT_CHANCE = BUILDER.comment(" Fraction of the redstone components in reach that a station affects").defineInRange("redstone_interference_transmit_chance", 0.35, 0.0, 1.0);
		BUILDER.pop();

		BUILDER.push("Lightning Static");
		BUILDER.comment(" A lightning strike puts a crash of static on every powered radio in the dimension, loudest close by and fading",
				" with distance. Long HF bands hear the most, 20m half, 10m and VHF a tenth, like redstone noise.");
		LIGHTNING_STATIC_ENABLED = BUILDER.comment(" Set to false to turn lightning crashes off").define("lightning_static_enabled", true);
		WIND_ANTENNA_DAMAGE_ENABLED = BUILDER.comment(" With Another Weather Mod, hurricane-force winds can blow antenna parts and wire holders down (dropped",
				" as items). Set to false to keep antennas standing").define("wind_antenna_damage_enabled", true);
		SOLAR_EVENTS_ENABLED = BUILDER.comment(" Solar weather and geomagnetic storms. Set to false to keep every dimension on average conditions (no blackouts,",
				" storms or auroras from new events)").define("solar_events_enabled", true);
		LIGHTNING_STATIC_STRENGTH = BUILDER.comment(" How much static a strike right next to the radio adds, on top of the solar noise floor (the total is capped at 1, so above 1 nearby strikes saturate and distant ones are still heard)").defineInRange("lightning_static_strength", 1.2, 0.0, 4.0);
		LIGHTNING_STATIC_RANGE = BUILDER.comment(" Distance in blocks at which a strike is no longer heard").defineInRange("lightning_static_range", 512, 16, 8192);
		BUILDER.pop();

		BUILDER.push("Power");
		BUILDER.comment(" With Create installed (and not Create Crafts & Additions, which has its own), the alternator turns rotation",
				" into Forge Energy for batteries and the power network. Its numbers follow Crafts & Additions' defaults.");
		ALTERNATOR_FE_AT_256_RPM = BUILDER.comment(" FE per tick the alternator makes at 256 RPM (in proportion at other speeds)")
				.defineInRange("alternator_fe_at_256_rpm", 360, 0, 1000000);
		ALTERNATOR_STRESS_AT_256_RPM = BUILDER.comment(" Stress the alternator puts on its network at 256 RPM, in SU (takes effect on restart)")
				.defineInRange("alternator_stress_at_256_rpm", 16384, 0, 1000000);
		BUILDER.comment(" Block radios draw power from the wire network they are on (batteries, charge controllers): the per-radio",
				" receive and transmit draw per tick is in the common config. A radio that cannot get its draw browns out:",
				" it stays silent and its panel cycles on / PWR / dark until the power comes back.");
		RADIO_POWER_REQUIRED = BUILDER.comment(" Set to false to let block radios run without any power (the pre-2026-10-21 behaviour)").define("radios_need_power", true);
		BUILDER.pop();

		BUILDER.push("Tapes");
		TAPES_IN_WORLD = BUILDER.comment(" Where the server's tape recordings (.ogg files) are: false for config/radiocraft/tapes, shared by every world;",
				" true for <world>/radiocraft/tapes, kept with the world. A 'numbers' folder inside holds what numbers stations read out")
				.define("tapes_in_world", false);
		BUILDER.pop();

		BUILDER.push("FM Broadcast Streams");
		FM_INTERNET_STREAMS = BUILDER.comment(" Lets players point FM broadcast transmitters at public internet radio streams (a direct MP3 or Ogg Vorbis",
				" stream, or an .m3u/.pls playlist that points to one), which the server then fetches and puts on the air for",
				" everyone in range. Off by default: the server downloads whatever URL a station's owner enters, and plays it to",
				" players. Only http and https; private network addresses are refused unless the setting below allows them")
				.define("fm_internet_streams", false);
		FM_STREAM_ALLOW_PRIVATE_HOSTS = BUILDER.comment(" Allow streams from loopback, link-local and private network addresses (10.x, 172.16-31.x, 192.168.x,",
				" fc00::/7): a stream server on the same LAN as this server. Leave off on a public server")
				.define("fm_stream_allow_private_hosts", false);
		FM_STREAM_MAX_STREAMS = BUILDER.comment(" The most internet streams the server fetches at once (one per playing station)")
				.defineInRange("fm_stream_max_streams", 8, 0, 64);
		BUILDER.pop();

		BUILDER.push("No Antenna");
		BARE_CONNECTOR_RANGE = BUILDER.comment(" A radio with nothing on its coax still sends and hears a little through the bare connector: the",
				" distance in blocks at which that fades to nothing, both ways").defineInRange("bare_connector_range", 8.0D, 1.0D, 64.0D);
		BUILDER.pop();

		BUILDER.push("Leaky Feeder");
		LEAKY_FEEDER_RANGE = BUILDER.comment(" Radiating coax (the leaky feeder) couples handhelds this many blocks from it on VHF: fully within 3 blocks,",
				" fading to nothing here. Around a corner it still reaches 6 blocks, weakly").defineInRange("leaky_feeder_range", 12.0D, 4.0D, 32.0D);
		LEAKY_FEEDER_LOSS_SCALE = BUILDER.comment(" Radiating coax loses this many times what plain coax does along its length (at the standard coax loss, 3 =",
				" 6 dB per 100 blocks on VHF), so a run reaches about 200 blocks").defineInRange("leaky_feeder_loss_scale", 3.0D, 0.0D, 20.0D);
		LEAKY_FEEDER_PASSIVE_LOSS_DB = BUILDER.comment(" Extra loss in dB when a feeder has no radio on its coax and only passes signals between an antenna and the",
				" handhelds along it").defineInRange("leaky_feeder_passive_loss_db", 15.0D, 0.0D, 60.0D);
		BUILDER.pop();

		BUILDER.push("Fire Alarms and SCADA");
		MESH_INTERNAL_ANTENNA_RANGE = BUILDER.comment(" A fire alarm box, controller, RTU or SCADA master with nothing on its coax uses its built-in antenna,",
				" which reaches this share of the band's line of sight (an antenna on the coax reaches all of it). Two devices",
				" hear each other out to the band's range times the square root of their two shares").defineInRange("mesh_internal_antenna_range", 0.25D, 0.01D, 1.0D);
		MESH_HOP_LIMIT = BUILDER.comment(" Fire alarm boxes or SCADA RTUs a message may be relayed through on its way (and the answer on its way back).",
				" How often a SCADA master polls is set on the master itself, 1 to 3 seconds an RTU")
				.defineInRange("mesh_hop_limit", 8, 0, 16);
		BUILDER.pop();

		BUILDER.push("Dummy Load");
		DUMMY_LOAD_RANGE = BUILDER.comment(" A dummy load is a perfect match on every band but radiates almost nothing: the distance in blocks",
				" at which its signal fades to nothing, both ways. No skip, no solar weather").defineInRange("dummy_load_range", 10.0D, 1.0D, 64.0D);
		DUMMY_LOAD_STRENGTH = BUILDER.comment(" Strength a dummy load sends at right next to it, 0 to 1, falling to nothing at its range")
				.defineInRange("dummy_load_strength", 0.6D, 0.0D, 1.0D);
		BUILDER.pop();

		BUILDER.push("Digital Interface (TNC)");
		TNC_MIN_SNR = BUILDER.comment(" A packet decodes when its signal is at least this many times the receiver's noise floor; weaker ones are lost whole")
				.defineInRange("tnc_min_snr", 1.0D, 0.0D, 10.0D);
		TNC_MIN_SIGNAL = BUILDER.comment(" Weakest signal a packet decodes at even with no noise at all, 0 to 1").defineInRange("tnc_min_signal", 0.02D, 0.0D, 1.0D);
		TNC_DIGIPEAT_DELAY_TICKS = BUILDER.comment(" Ticks a digipeating radio interface waits before repeating a packet it heard")
				.defineInRange("tnc_digipeat_delay_ticks", 20, 1, 200);
		TNC_DIGIPEAT_MAX_HOPS = BUILDER.comment(" Digipeaters a packet may go through; one that has been through this many is not repeated again")
				.defineInRange("tnc_digipeat_max_hops", 8, 0, 16);
		TNC_BEACON_INTERVAL_SECONDS = BUILDER.comment(" Seconds between automatic beacons from an APRS terminal with beaconing enabled")
				.defineInRange("tnc_beacon_interval_seconds", 600, 30, 86400);
		FAX_SECONDS_MAP = BUILDER.comment(" Seconds a radio fax takes to send a map on VHF").defineInRange("fax_seconds_map", 20.0D, 1.0D, 3600.0D);
		FAX_SECONDS_PER_PAGE = BUILDER.comment(" Seconds a radio fax takes for each page of a book on VHF").defineInRange("fax_seconds_per_page", 10.0D, 1.0D, 3600.0D);
		FAX_SECONDS_ENCHANTED = BUILDER.comment(" Seconds a radio fax takes to send an enchanted book on VHF (the book is used up)").defineInRange("fax_seconds_enchanted", 40.0D, 1.0D, 3600.0D);
		FAX_SECONDS_PAPER = BUILDER.comment(" Seconds a radio fax takes to send a sheet of paper on VHF").defineInRange("fax_seconds_paper", 10.0D, 1.0D, 3600.0D);
		FAX_SLOWER_10M = BUILDER.comment(" How many times slower than VHF a radio fax is on 10m").defineInRange("fax_slower_10m", 2.0D, 0.1D, 100.0D);
		FAX_SLOWER_20M = BUILDER.comment(" How many times slower than VHF a radio fax is on 20m").defineInRange("fax_slower_20m", 4.0D, 0.1D, 100.0D);
		FAX_SLOWER_40M = BUILDER.comment(" How many times slower than VHF a radio fax is on 40m").defineInRange("fax_slower_40m", 6.0D, 0.1D, 100.0D);
		FAX_SLOWER_80M = BUILDER.comment(" How many times slower than VHF a radio fax is on 80m").defineInRange("fax_slower_80m", 8.0D, 0.1D, 100.0D);
		FAX_MICROWAVE_FASTER = BUILDER.comment(" How many times faster than VHF a radio fax is over a microwave link").defineInRange("fax_microwave_faster", 10.0D, 0.1D, 1000.0D);
		FAX_PACKET_LOSS = BUILDER.comment(" Share of fax packets lost at the weakest signal that still decodes, 0 to 1; none at fax_solid_signal and above")
				.defineInRange("fax_packet_loss", 0.5D, 0.0D, 1.0D);
		FAX_SOLID_SIGNAL = BUILDER.comment(" Signal strength (0 to 1) at and above which a radio fax loses no packets").defineInRange("fax_solid_signal", 0.5D, 0.0D, 1.0D);
		FAX_PACKET_RETRIES = BUILDER.comment(" Times one fax packet is sent again without an ack before the fax fails").defineInRange("fax_packet_retries", 15, 0, 100);
		APRS_TERMINAL_POWER_USE = BUILDER.comment(" Power the H19 terminal draws per tick from a power wire run to it; without one it runs off its station when it touches it (the radio interface beside a powered radio)").defineInRange("aprs_terminal_power_use", 3, 0, 10000);
		PABX_POWER_USE = BUILDER.comment(" Power a phone PABX draws per tick, always: no calls through it without (radios_need_power = false runs it free)").defineInRange("pabx_power_use", 2, 0, 10000);
		PHONE_POWER_USE = BUILDER.comment(" Power each phone or Phone PA draws per tick, through its PABX and on top of the PABX's own: 20 phones match an HF receiver").defineInRange("phone_power_use", 0.4, 0.0, 1000.0);
		PHONE_PA_CALL_MULTIPLIER = BUILDER.comment(" How many times a phone's power a Phone PA draws while a call plays through it").defineInRange("phone_pa_call_multiplier", 3.0, 0.0, 1000.0);
		AUTOPATCH_INACTIVITY_SECONDS = BUILDER.comment(" Seconds a repeater autopatch call stays up with nothing heard from the radio side before it hangs up (0: never)").defineInRange("autopatch_inactivity_seconds", 180, 0, 3600);
		PABX_MASTER_DIGITS = BUILDER.comment(" Digits in a phone PABX's master number (dialed before an extension to reach it from another PABX); a PABX may also have none")
				.defineInRange("pabx_master_digits", 3, 1, 6);
		APRS_MESSAGE_RETRY_SECONDS = BUILDER.comment(" Seconds an APRS message waits for its ack before it is sent again")
				.defineInRange("aprs_message_retry_seconds", 20, 2, 600);
		APRS_MESSAGE_RETRIES = BUILDER.comment(" Times an APRS message is sent again without an ack before it shows FAILED")
				.defineInRange("aprs_message_retries", 5, 0, 20);
		APRS_BEACON_DEFAULT = BUILDER.comment(" Whether a newly placed H19 APRS terminal beacons on a timer until someone switches it off")
				.define("aprs_beacon_default", true);
		APRS_DIGIPEAT_DEFAULT = BUILDER.comment(" Whether a newly placed radio interface digipeats until someone switches it off")
				.define("aprs_digipeat_default", true);
		APRS_CONTACT_LAMP_MINUTES = BUILDER.comment(" Minutes an APRS terminal's CONTACT light stays on after a new station is heard, unless someone opens it first; 0 keeps it on until opened")
				.defineInRange("aprs_contact_lamp_minutes", 10, 0, 1440);
		APRS_H19_STAINED_GLASS = BUILDER.comment(" Allow stained glass for the H19 APRS terminal's screen in its recipe, as well as tinted glass")
				.define("allow_stained_glass_for_h19_aprs", false);
		HANDHELD_APRS_FREQUENCY_MHZ = BUILDER.comment(" Frequency in MHz the APRS module in a VHF handheld sends and listens on, whatever the handheld's own dial says (its second receiver)")
				.defineInRange("handheld_aprs_frequency_mhz", 144.390D, 144.0D, 148.0D);
		HANDHELD_APRS_BEACON_SECONDS = BUILDER.comment(" Shortest time in seconds between position beacons from a VHF handheld's APRS module; holders pick their interval on the handheld, and a shorter one waits this long")
				.defineInRange("handheld_aprs_min_beacon_seconds", 30, 10, 3600);
		BUILDER.pop();

		BUILDER.push("Antenna Tuner");
		BUILDER.comment(" An antenna tuner anywhere on the coax between a radio and its antenna matches an antenna that is off resonance.",
				" The manual tuner's three dials each have a setting that matches the antenna at the radio's frequency; the",
				" automatic tuner finds it by itself on power. Matched, the radio sees SWR 1 and most of the power a mismatch would",
				" reflect reaches the antenna instead. The further off resonance the antenna is, the more is still lost in the tuner.");
		ANTENNA_TUNER_ENABLED = BUILDER.comment(" Set to false to make tuners decorative again").define("antenna_tuner_enabled", true);
		ANTENNA_TUNER_MAX_SWR = BUILDER.comment(" Highest antenna SWR a tuner can bring to 1:1 (a dipole 12 blocks off in total is SWR 7). Past it a manual",
				" tuner can still take this much minus 1 off (SWR 9 tunes down to 3), and the automatic tuner gives up (TUNE FAIL)").defineInRange("antenna_tuner_max_swr", 7.0, 1.0, 100.0);
		ANTENNA_TUNER_LOSS = BUILDER.comment(" Share of the mismatch loss a tuner cannot recover: 0 = perfect tuner, 1 = tuner only quiets the radio").defineInRange("antenna_tuner_loss", 0.25, 0.0, 1.0);
		AUTO_TUNER_POWER_USE = BUILDER.comment(" Power the automatic tuner draws per tick; without it, it is just a piece of coax (radios_need_power = false runs it free)")
				.defineInRange("auto_tuner_power_use", 4, 0, 1000);
		SATELLITE_TRACKER_POWER_USE = BUILDER.comment(" Power the satellite tracking antenna's mount draws per tick while it tracks or slews (radios_need_power = false runs it free)")
				.defineInRange("satellite_tracker_power_use", 8, 0, 1000);
		AMPLIFIER_POWER_GAIN = BUILDER.comment(" How much stronger an HF signal leaves a linear amplifier in OPERATE (strength is still capped at full scale, so",
				" a band's reach hardly moves: the signal is louder, not further). 1 = amplifiers do nothing").defineInRange("amplifier_power_gain", 1.5, 1.0, 10.0);
		AMPLIFIER_POWER_USE = BUILDER.comment(" Power a linear amplifier draws per tick while its radio transmits through it (about four HF radios'",
				" worth); without it, it passes the signal through unamplified (radios_need_power = false runs it free)").defineInRange("amplifier_power_use", 100, 0, 10000);
		AMPLIFIER_STANDBY_POWER_USE = BUILDER.comment(" Power a linear amplifier in OPERATE draws per tick while idle (its tubes warm)")
				.defineInRange("amplifier_standby_power_use", 2, 0, 1000);
		COAX_LOSS = BUILDER.comment(" Coax loss: 1 = the standard light loss (per 100 blocks between radio and antenna: about 0.25 dB on 80m, 0.5 on",
				" 20m, 0.75 on 10m and CB, 2 on VHF), applied both ways. 0 = lossless coax, 2 = twice as lossy").defineInRange("coax_loss", 1.0, 0.0, 10.0);
		SCADA_POWER_USE = BUILDER.comment(" Power a SCADA RTU or master draws per tick from a power wire; without it, it goes dark: no polls, no replies,",
				" its outputs drop (radios_need_power = false runs them free)").defineInRange("scada_power_use", 2, 0, 1000);
		BUILDER.pop();

		BUILDER.push("Blown Radios");
		BUILDER.comment(" Transmitting into a badly matched antenna (the SWR the radio sees, after any tuner) can burn out the radio's",
				" transmitter. A blown radio still receives, but keying it only puts loud static out of its own speaker. Broken, it",
				" gives back the parts it was crafted from, except its crystal. The repeater is protected and never blows.");
		RADIO_BLOW_SWR = BUILDER.comment(" Lowest SWR that can blow a radio").defineInRange("radio_blow_swr", 3.0, 1.0, 100.0);
		RADIO_BLOW_CHANCE = BUILDER.comment(" Chance per second of transmitting into SWR 10 (more than one antenna on the coax); worse matches between",
				" radio_blow_swr and 10 follow the reflected power (about 0.4 of this at SWR 3). 0 = radios never blow").defineInRange("radio_blow_chance", 0.05, 0.0, 1.0);
		RADIO_EXPLODE_CHANCE = BUILDER.comment(" Chance that a radio with a poor crystal goes up like TNT when it blows, instead of just burning out. 0 = never")
				.defineInRange("radio_explode_chance", 0.1, 0.0, 1.0);
		BUILDER.pop();

		BUILDER.push("Receiver Audio");
		BUILDER.comment(" How received voice is shaped before it plays from the radio, and how it sits against the static. The",
				" receiver's AGC balances signal against noise: a strong signal ducks the static, a weak one stays under it.");
		VOICE_PROCESSING_ENABLED = BUILDER.comment(" Set to false to play received voice clean (only its level follows the signal)").define("voice_processing_enabled", true);
		VOICE_BAND_LOW = BUILDER.comment(" Lowest voice frequency the radio passes, in Hz").defineInRange("voice_band_low", 300, 20, 4000);
		VOICE_BAND_HIGH = BUILDER.comment(" Highest voice frequency the radio passes, in Hz").defineInRange("voice_band_high", 2700, 500, 20000);
		VOICE_DRIVE = BUILDER.comment(" Speaker overdrive on voice peaks: 1 is barely there, 3 is crunchy").defineInRange("voice_drive", 1.6, 0.1, 10.0);
		VOICE_LEVEL_SMOOTHING = BUILDER.comment(" Seconds a received signal's volume and FM hiss take to follow a change in its strength, so",
				" walking into a weak spot fades into static instead of stepping. 0 follows every change at once").defineInRange("voice_level_smoothing", 0.15, 0.0, 2.0);
		VHF_NOISE_FLOOR = BUILDER.comment(" Receiver noise on VHF (FM), which has no solar noise: how far a weak VHF signal is pushed down").defineInRange("vhf_noise_floor", 0.15, 0.0, 1.0);
		SKIP_FADING_DEPTH = BUILDER.comment(" How deep skip signals fade in and out (QSB): 0 steady, 1 fades to nothing").defineInRange("skip_fading_depth", 0.5, 0.0, 1.0);
		SKIP_MULTIPATH_DEPTH = BUILDER.comment(" How hollow and watery HF skip voice sounds from a second sky path arriving a moment late: 0 clean, 1 at its deepest").defineInRange("skip_multipath_depth", 0.6, 0.0, 1.0);
		DESENSE_RANGE = BUILDER.comment(" Blocks within which a transmitting antenna desenses a receiving one, even on another frequency").defineInRange("desense_range", 5.0, 0.0, 32.0);
		DESENSE_SEPARATION_MHZ = BUILDER.comment(" Frequency separation, MHz, at which a nearby transmitter no longer desenses a receiver; it scales down to this").defineInRange("desense_separation_mhz", 2.0, 0.001, 100.0);
		DESENSE_DEPTH = BUILDER.comment(" Most of a received signal's strength a transmitter right beside the antenna on its frequency can take: 0 no desense, 1 all of it").defineInRange("desense_depth", 0.75, 0.0, 1.0);
		LOS_SOLAR_NOISE_SHARE = BUILDER.comment(" Share of the solar noise a line of sight (local) signal is copied against: 0.5 keeps local contacts working at half range in a blackout, 1 makes a blackout silence them too").defineInRange("los_solar_noise_share", 0.5, 0.0, 1.0);
		BLACKOUT_LOS_DISTORTION = BUILDER.comment(" How rough a line of sight HF voice sounds in a blackout: 0 clean, 1 a heavy flutter (the solar noise above poor sets how much of it)").defineInRange("blackout_los_distortion", 0.4, 0.0, 1.0);
		BUILDER.pop();

		BUILDER.push("Solar Weather Station");
		TELETYPE_NEEDS_RADIO = BUILDER.comment(" The station only reports (and drives a comparator) with a radio of any kind next to it that has a real",
				" antenna on its coax; a dummy load does not count").define("solar_weather_station_needs_radio", true);
		BUILDER.pop();

		BUILDER.push("Ionospheric Processor");
		IONOSPHERIC_BULLETIN_MINUTES = BUILDER.comment(" Minutes between the solar bulletins of an Ionospheric Processor with timed bulletins switched on (it",
				" also sends one when the solar weather changes and when its ionosonde comes online); 0 sends only those").defineInRange("ionospheric_bulletin_minutes", 5, 0, 1440);
		SOLAR_FORECAST_MINUTES = BUILDER.comment(" How many minutes before the solar weather changes the next event is known: processors with blackout",
				" alerts on warn of a blackout this far ahead, and reports say one is expected").defineInRange("solar_forecast_minutes", 5, 1, 60);
		BUILDER.pop();

		BUILDER.push("WEFAX Receiver");
		WEFAX_SOLAR_ALWAYS = BUILDER.comment(" The WEFAX receiver prints the local solar weather report (SOLR WX) without having heard an Ionospheric Processor")
				.define("wefax_solar_report_always_works", false);
		WEFAX_WEATHER_ALWAYS = BUILDER.comment(" The WEFAX receiver prints the weather charts (WX REPT and AUTO) without a radio beside it")
				.define("wefax_weather_report_always_works", false);
		WEFAX_BULLETIN_SECONDS = BUILDER.comment(" Seconds an Ionospheric Processor's solar bulletin takes to go out over the air, as fax tones (a WEFAX asking for one waits for it)").defineInRange("wefax_bulletin_seconds", 20, 1, 120);
		BUILDER.pop();

		BUILDER.push("Aurora");
		BUILDER.comment(" An aurora can follow a solar blackout (chance and timing are in the solar event data). It only reaches",
				" stations far from the equator (Z = 0): there VHF gains a long skip off the aurora, and every HF band drops one",
				" condition step (good to fair, ...) and picks up extra static.");
		AURORA_LATITUDE = BUILDER.comment(" Distance from Z = 0, north or south, from which a station is under the aurora").defineInRange("aurora_latitude", 10000, 0, 30000000);
		AURORA_AT_ANY_Z = BUILDER.comment(" Put every station under an aurora when one comes, whatever its Z, instead of only past aurora_latitude")
				.define("allow_aurora_at_any_z_coordinate", false);
		AURORA_VHF_MIN_RANGE = BUILDER.comment(" Shortest VHF path the aurora carries, in blocks").defineInRange("aurora_vhf_min_range", 500, 0, 1000000);
		AURORA_VHF_MAX_RANGE = BUILDER.comment(" Longest VHF path the aurora carries, in blocks").defineInRange("aurora_vhf_max_range", 4000, 1, 1000000);
		AURORA_VHF_STRENGTH = BUILDER.comment(" Strength (0 to 1) of a VHF signal carried by the aurora").defineInRange("aurora_vhf_strength", 0.8, 0.0, 1.0);
		SPORADIC_E_ENABLED = BUILDER.comment(" Sporadic E: in good or great solar conditions VHF now and then opens for long-range contacts, for a",
				" quarter of a day to a day, everywhere in the dimension").define("sporadic_e_enabled", true);
		SPORADIC_E_CHANCE_PER_DAY = BUILDER.comment(" Chance per in-game day of good or great conditions that sporadic E opens").defineInRange("sporadic_e_chance_per_day", 0.05, 0.0, 1.0);
		SPORADIC_E_MIN_RANGE = BUILDER.comment(" Shortest VHF path sporadic E carries, in blocks").defineInRange("sporadic_e_min_range", 600, 0, 1000000);
		SPORADIC_E_MAX_RANGE = BUILDER.comment(" Longest VHF path sporadic E carries, in blocks").defineInRange("sporadic_e_max_range", 3000, 1, 1000000);
		SPORADIC_E_STRENGTH = BUILDER.comment(" Strength (0 to 1) of a VHF signal carried by sporadic E").defineInRange("sporadic_e_strength", 0.6, 0.0, 1.0);
		AURORA_STATIC = BUILDER.comment(" Extra static on HF radios under the aurora, on top of the solar noise floor").defineInRange("aurora_static", 0.25, 0.0, 1.0);
		BUILDER.pop();

		BUILDER.push("Desk Microphone");
		DESK_MIC_TIMEOUT_SECONDS = BUILDER.comment(" Seconds a desk microphone keeps its radio keyed (held or locked) before it lets go by itself. 0 = never")
				.defineInRange("desk_mic_timeout_seconds", 30, 0, 3600);
		BUILDER.pop();

		BUILDER.push("Electrical Hazards");
		WIRE_HAZARDS_ENABLED = BUILDER.comment(" Bare power wire with power behind it: a wire joined back to itself shorts (smokes, catches fire, burns",
				" through), plain wire touching water electrocutes what is in the water, and an open end of plain wire in the rain",
				" sparks and zaps whatever touches it. Waterproof wire does not get wet or spark, but can short").define("wire_hazards_enabled", true);
		WIRE_FAULT_DRAIN = BUILDER.comment(" Share of the stored energy behind a short or a wet wire drained every second").defineInRange("wire_fault_drain", 0.25, 0.0, 1.0);
		WIRE_SHORT_BURN_SECONDS = BUILDER.comment(" Seconds a powered short burns before the wire burns through").defineInRange("wire_short_burn_seconds", 4, 1, 600);
		WIRE_WATER_DAMAGE = BUILDER.comment(" Damage per second to anything in the water near a wet wire (6 = 3 hearts)").defineInRange("wire_water_damage", 6.0, 0.0, 100.0);
		WIRE_WATER_RANGE = BUILDER.comment(" Blocks from a wet wire that the water is electrified").defineInRange("wire_water_range", 6, 0, 32);
		WIRE_WATER_BATTERY_IGNITE_CHANCE = BUILDER.comment(" Chance per second that a wet wire sets the batteries behind it alight (see Battery Fires)")
				.defineInRange("wire_water_battery_ignite_chance", 0.01, 0.0, 1.0);
		WIRE_ZAP_DAMAGE = BUILDER.comment(" Damage a sparking wire end does to whatever touches it (4 = 2 hearts)").defineInRange("wire_zap_damage", 4.0, 0.0, 100.0);
		WIRE_ZAP_MULTIPLIER = BUILDER.comment(" A sparking end draws as much as a transmitting 20m HF radio; a zap draws this many times that for a second")
				.defineInRange("wire_zap_multiplier", 6, 1, 100);
		BUILDER.pop();

		BUILDER.push("Battery Fires");
		BATTERY_FIRES_ENABLED = BUILDER.comment(" Large batteries catch fire from fire or lava beside them, a flint and steel, or lightning on power wire",
				" running to them, and burn until consumed: water only holds the flames down. Groups explode").define("battery_fires_enabled", true);
		BATTERY_BURN_SECONDS = BUILDER.comment(" Seconds a burning battery lasts before it is consumed").defineInRange("battery_burn_seconds", 45, 1, 3600);
		BATTERY_EXPLODE_GROUP = BUILDER.comment(" A battery consumed in a group of at least this many touching batteries explodes").defineInRange("battery_explode_group", 4, 1, 64);
		BATTERY_EXPLOSION_POWER_PER_BATTERY = BUILDER.comment(" Explosion power per battery in the group (TNT is 4)").defineInRange("battery_explosion_power_per_battery", 1.0, 0.0, 10.0);
		BATTERY_EXPLOSION_MAX_POWER = BUILDER.comment(" Largest battery explosion").defineInRange("battery_explosion_max_power", 8.0, 0.0, 20.0);
		BATTERY_LIGHTNING_WIRE_RANGE = BUILDER.comment(" Lightning within this many blocks of power wire sets the batteries on that wire alight. 0 = never")
				.defineInRange("battery_lightning_wire_range", 3, 0, 16);
		BUILDER.pop();

		BUILDER.push("Antenna Lightning");
		ANTENNA_LIGHTNING_CHANCE = BUILDER.comment(" Antennas draw lightning like a weak lightning rod: the chance a strike no lightning rod claimed lands on the",
				" highest antenna nearby instead. 0 turns it off").defineInRange("antenna_lightning_chance", 0.25, 0.0, 1.0);
		ANTENNA_LIGHTNING_RANGE = BUILDER.comment(" Blocks an antenna draws lightning from (a lightning rod: 128)").defineInRange("antenna_lightning_range", 32, 0, 128);
		LIGHTNING_ANTENNA_DAMAGE = BUILDER.comment(" A strike on an antenna surges down the coax: it blows every radio on the run and burns out coax").define("lightning_antenna_damage", true);
		LIGHTNING_BREAKS_CARRIED_RADIOS = BUILDER.comment(" Lightning striking a player breaks the handheld and manpack radios they carry (into salvage)")
				.define("lightning_breaks_carried_radios", true);
		LIGHTNING_MANPACK_EXTRA_DAMAGE = BUILDER.comment(" Extra damage (half hearts) a player takes when struck wearing or holding a manpack that is switched on")
				.defineInRange("lightning_manpack_extra_damage", 6.0, 0.0, 100.0);
		LIGHTNING_COAX_BURN_CHANCE = BUILDER.comment(" Chance each coax block on a struck antenna's run burns out (the one at the antenna always does)")
				.defineInRange("lightning_coax_burn_chance", 0.3, 0.0, 1.0);
		LIGHTNING_BATTERY_IGNITE_CHANCE = BUILDER.comment(" Chance a strike on an antenna also sets the batteries its radios run on alight")
				.defineInRange("lightning_battery_ignite_chance", 0.1, 0.0, 1.0);
		BUILDER.pop();

		BUILDER.push("Towers");
		TOWER_FOOTHOLD_BREAK_CHANCE = BUILDER.comment(" Chance an old tower foothold (found in structures) gives way each time a player climbs onto it or steps on it.",
				" Crafted footholds never break. 0.0005 = 0.05%").defineInRange("tower_foothold_break_chance", 0.0005, 0.0, 1.0);
		BUILDER.pop();

		BUILDER.push("Guide Book");
		GUIDE_ON_FIRST_JOIN = BUILDER.comment(" Give each player the ARRL Radiocraft Handbook (the guide book) the first time they join (needs Patchouli). /radiocraft guide",
				" (or /radio guide) gives another any time").define("guide_on_first_join", true);
		BUILDER.pop();

		BUILDER.push("Terrain");
		BUILDER.comment(" Hills, cliffs and valleys shape propagation. Line of sight: ground poking into the straight line between two",
				" antennas weakens the signal by knife-edge diffraction, which hurts VHF most and 80m least; HF also loses some at each",
				" cliff on the way. Skip: a station sees the sky over its horizon, and a band whose signal leaves low (10m, 20m) is cut",
				" by hills and valley walls in that direction, while 80m goes up nearly straight. A handheld under a roof loses some too.",
				" Terrain comes from a coarse map of every chunk ever loaded, saved with the world; terrain nobody has loaded counts as clear.");
		TERRAIN_ENABLED = BUILDER.comment(" Master switch. False turns all of it off for low-performance servers: no terrain map is kept and nothing is",
				" computed, exactly as before terrain existed").define("terrain_enabled", true);
		TERRAIN_LINE_OF_SIGHT = BUILDER.comment(" Terrain blocks line of sight (needs terrain_enabled)").define("terrain_line_of_sight", true);
		TERRAIN_SKY_VIEW = BUILDER.comment(" A station's horizon cuts skip at low angles (needs terrain_enabled)").define("terrain_sky_view", true);
		TERRAIN_ATLAS_MAX_CHUNKS = BUILDER.comment(" Most chunks the terrain map remembers per dimension, about 190 bytes each (100000 is about 19 MB). Past it the",
				" oldest are forgotten and count as clear until they load again").defineInRange("terrain_atlas_max_chunks", 100_000, 1_000, 10_000_000);
		TERRAIN_REFRESH_CHUNKS_PER_TICK = BUILDER.comment(" Loaded chunks re-read per tick, so building and digging shows up while they stay loaded").defineInRange("terrain_refresh_chunks_per_tick", 8, 0, 1000);
		TERRAIN_WORLDGEN_FILL = BUILDER.comment(" Chunks nobody has loaded, on a path a signal takes, get their terrain from the world generator (natural ground only, no",
				" trees or buildings) instead of counting as flat; the real terrain replaces it when the chunk loads").define("terrain_worldgen_fill", true);
		TERRAIN_WORLDGEN_CHUNKS_PER_TICK = BUILDER.comment(" Chunks estimated from the world generator per tick (each costs well under a millisecond)").defineInRange("terrain_worldgen_chunks_per_tick", 4, 0, 256);
		TERRAIN_RECALCULATE_SECONDS = BUILDER.comment(" How long a path's terrain loss and a station's horizon are kept before they are worked out again. Moving",
				" stations are looked up by 4 block cell, so walking still updates them. 0 works it out for every voice packet")
				.defineInRange("terrain_recalculate_seconds", 2.0, 0.0, 600.0);
		TERRAIN_CLIFF_RISE = BUILDER.comment(" Height change over 4 blocks along a path that counts as a cliff for HF ground wave").defineInRange("terrain_cliff_rise", 8, 1, 512);
		TERRAIN_CLIFF_LOSS_DB = BUILDER.comment(" Loss in dB per cliff on 10m; longer bands lose less (80m about a third)").defineInRange("terrain_cliff_loss_db", 6.0, 0.0, 100.0);
		TERRAIN_CLIFF_MAX_LOSS_DB = BUILDER.comment(" Most the cliffs on one path can cost together, in dB").defineInRange("terrain_cliff_max_loss_db", 18.0, 0.0, 100.0);
		SKIP_LAYER_HEIGHT_KM = BUILDER.comment(" Height of the layer skip bounces off, in real km (the skip ranges are 2 blocks a km). Each hop leaves at the angle",
				" that reaches it half way along: a short hop nearly straight up, the longest at the horizon. The terrain around",
				" each station must not block that angle").defineInRange("skip_layer_height_km", 300.0, 50.0, 1000.0);
		TERRAIN_RADIO_HORIZON = BUILDER.comment(" Line of sight reaches further from high ground: its range grows with the square root of each antenna's",
				" height above the terrain around it, as a real radio horizon does").define("terrain_radio_horizon", true);
		TERRAIN_REFERENCE_HEIGHT = BUILDER.comment(" Height above the surrounding terrain, in blocks, at which both antennas get exactly a band's line of sight range").defineInRange("terrain_reference_height", 6.0, 0.5, 256.0);
		TERRAIN_HORIZON_MAX_SCALE = BUILDER.comment(" Most the radio horizon can stretch line of sight (and least is half)").defineInRange("terrain_horizon_max_scale", 8.0, 1.0, 64.0);
		TERRAIN_SKY_FADE = BUILDER.comment(" Degrees the horizon must rise above the takeoff angle to cut skip completely").defineInRange("terrain_sky_fade", 10.0, 0.1, 90.0);
		TERRAIN_INDOOR_VHF_LOSS_DB = BUILDER.comment(" Loss in dB for a handheld with no sky above it (a roof, a cave), on VHF").defineInRange("terrain_indoor_vhf_loss_db", 10.0, 0.0, 100.0);
		TERRAIN_INDOOR_HF_LOSS_DB = BUILDER.comment(" The same on HF line of sight; skip loses twice this").defineInRange("terrain_indoor_hf_loss_db", 3.0, 0.0, 100.0);
		TERRAIN_MATERIALS = BUILDER.comment(" Blocks near a station cost signal by what they are made of: planks, glass, wool and leaves nothing, logs a",
				" little, earth and rock more, metal most. Rays from each station through the blocks around it; the signal takes",
				" the easiest way out, bending round corners and over hills at a cost. Replaces the flat indoor loss. Works in",
				" the Nether too. Datapacks can move blocks between classes with the radiocraft:rf_transparent, rf_wood, rf_earth,",
				" rf_rock and rf_metal block tags").define("terrain_materials", true);
		TERRAIN_MATERIAL_RANGE = BUILDER.comment(" How far the rays from a station look, blocks; past it the terrain map's hills count").defineInRange("terrain_material_range", 24, 4, 64);
		TERRAIN_MATERIAL_RANGE_CEILING = BUILDER.comment(" The same in dimensions with a ceiling (the Nether), which have no terrain map").defineInRange("terrain_material_range_ceiling", 48, 4, 96);
		TERRAIN_MATERIAL_MAX_DB = BUILDER.comment(" Most the blocks round one end of a path can cost, dB (deep underground)").defineInRange("terrain_material_max_db", 60.0, 0.0, 200.0);
		TERRAIN_BEND_DB = BUILDER.comment(" Cost in dB on 2m of the signal bending 15 degrees round a corner, through a doorway or over a hill; lower",
				" bands bend more easily").defineInRange("terrain_bend_db", 3.0, 0.0, 50.0);
		RF_WOOD_DB = BUILDER.comment(" Loss in dB per block of logs, on 2m. HF loses less: times the square root of its frequency over 2m's").defineInRange("rf_wood_db", 1.5, 0.0, 100.0);
		RF_EARTH_DB = BUILDER.comment(" Per block of dirt, sand, gravel, clay or snow, on 2m").defineInRange("rf_earth_db", 3.0, 0.0, 100.0);
		RF_ROCK_DB = BUILDER.comment(" Per block of stone, bricks, concrete, terracotta, netherrack or obsidian, on 2m; also blocks no class knows").defineInRange("rf_rock_db", 4.0, 0.0, 100.0);
		RF_WATER_DB = BUILDER.comment(" Per block of water, on 2m").defineInRange("rf_water_db", 5.0, 0.0, 100.0);
		RF_METAL_DB = BUILDER.comment(" Per block of metal (iron, gold, copper, netherite blocks, iron doors and bars, anvils), on every band").defineInRange("rf_metal_db", 25.0, 0.0, 200.0);
		TERRAIN_MATERIAL_PROFILES_PER_TICK = BUILDER.comment(" Station ray profiles worked out per tick at most (each well under a millisecond)").defineInRange("terrain_material_profiles_per_tick", 8, 1, 1000);
		BUILDER.pop();

		BUILDER.push("Distant Stations");
		BUZZER_ENABLED = BUILDER.comment(" The Buzzer on 4625 kHz (AM): a buzz about 25 times a minute, day and night, and now and then a voice message").define("buzzer_enabled", true);
		BUZZER_POSITION = BUILDER.comment(" Where the Buzzer is, \"x,z\"; empty for 3000 blocks east of the world spawn").define("buzzer_position", "");
		W1AW_ENABLED = BUILDER.comment(" W1AW, the ARRL's station: Morse code practice on 80, 40, 20 and 10m at set times of the day (see the guide)").define("w1aw_enabled", true);
		W1AW_POSITION = BUILDER.comment(" Where W1AW is, \"x,z\"; empty for 2500 blocks west of the world spawn").define("w1aw_position", "");
		W1AW_PRACTICE_FILE = BUILDER.comment(" A text file in the config folder with the server's own practice texts, one line per run sent in turn",
				" (lines starting with # are skipped); W1AW uses its own when the file is missing or empty").define("w1aw_practice_file", "radiocraft/w1aw_practice.txt");
		BUILDER.pop();

		BUILDER.push("Logbook");
		AUTO_LOG = BUILDER.comment(" Verified two-way contacts go in each player's log by themselves (call, frequency, mode, reports, grid);",
				" off, players log by hand (the Logbook item and the LOGBOOK program), as before").define("auto_log", true);
		VOTA_ENABLED = BUILDER.comment(" Villages on the Air: every village has a VOTA reference, activated by making contacts from inside it").define("vota_enabled", true);
		VOTA_CONTACTS = BUILDER.comment(" Verified contacts from inside a village, in one game day, that activate it").defineInRange("vota_contacts", 2, 1, 100);
		BUILDER.pop();

		BUILDER.push("Skip");
		NVIS_ENABLED = BUILDER.comment(" NVIS (near vertical incidence skywave): a low wire antenna on 80m, or 40m by day, sends signal straight up and the",
				" sky returns it all round, so close stations hear it over hills that block line of sight. Verticals and whips do",
				" little of it, a wire too high less").define("nvis_enabled", true);
		NVIS_RANGE = BUILDER.comment(" How far NVIS reaches, blocks; it fades over the last quarter").defineInRange("nvis_range", 600.0, 0.0, 10000.0);
		NVIS_STRENGTH = BUILDER.comment(" NVIS strength between two ideal antennas, as a share of a clear skip hop's best").defineInRange("nvis_strength", 0.5, 0.0, 1.0);
		NVIS_MAX_WINDOW_START = BUILDER.comment(" A band does NVIS only while its skip window starts this close, blocks (the sky returns it straight down:",
				" 80m day and night, 40m by day)").defineInRange("nvis_max_window_start", 200.0, 0.0, 10000.0);
		SKIP_MAX_HOPS = BUILDER.comment(" Most hops a skip signal takes, bouncing off the ground between, on the bands below while they are fair or",
				" better (1 turns multi-hop off)").defineInRange("skip_max_hops", 3, 1, 8);
		SKIP_HOP_LOSS = BUILDER.comment(" What each hop past the first leaves of the signal (a ground bounce and two more trips through the absorbing",
				" lower layer: real paths lose about 6-10 dB a hop)").defineInRange("skip_hop_loss", 0.5, 0.0, 1.0);
		SKIP_MULTI_HOP_BANDS = BUILDER.comment(" Bands whose skip can take more than one hop (and the bands that follow them, as CB follows 10m)")
				.defineListAllowEmpty("skip_multi_hop_bands", java.util.List.of("10m", "20m", "40m"), () -> "20m", o -> o instanceof String);
		BUILDER.pop();

		BUILDER.push("Crystals");
		BUILDER.comment(" Quartz crystals turn up when digging sand. Radios are built with a pure, good or poor one: good is the",
				" baseline, pure is a little quieter, poor a little noisier and drifts off frequency (QRP radios excepted).");
		CRYSTAL_SAND_CHANCE = BUILDER.comment(" Chance that digging a sand block also drops a crystal (gravel drops flint 10% of the time)").defineInRange("crystal_sand_chance", 0.0125, 0.0, 1.0);
		CRYSTAL_POOR_WEIGHT = BUILDER.comment(" How often a crystal found in sand is poor, against the two weights below").defineInRange("crystal_poor_weight", 80, 0, 10000);
		CRYSTAL_GOOD_WEIGHT = BUILDER.comment(" How often a crystal found in sand is good").defineInRange("crystal_good_weight", 18, 0, 10000);
		CRYSTAL_PURE_WEIGHT = BUILDER.comment(" How often a crystal found in sand is pure").defineInRange("crystal_pure_weight", 2, 0, 10000);
		CRYSTAL_PURE_NOISE_FACTOR = BUILDER.comment(" Multiplier on the noise a radio with a pure crystal hears (0.95 = 5% quieter)").defineInRange("crystal_pure_noise_factor", 0.95, 0.0, 1.0);
		CRYSTAL_POOR_EXTRA_NOISE = BUILDER.comment(" Noise a poor crystal adds on top of the noise floor (0 to 1)").defineInRange("crystal_poor_extra_noise", 0.05, 0.0, 1.0);
		CRYSTAL_POOR_DRIFT_HZ = BUILDER.comment(" Furthest a poor crystal drifts off frequency, in Hz, wandering over a few minutes (SSB hears 500 Hz off as on frequency)").defineInRange("crystal_poor_drift_hz", 1000.0, 0.0, 10000.0);
		BUILDER.pop();

		BUILDER.push("Microwave");
		BUILDER.comment(" Microwave links are lined up like real ones. Two dishes read each other's signal (RSSI, dBm) once each points",
				" within 90 degrees of the other, nothing in the terrain blocks the straight line between them, and they are close",
				" enough; peak one end then the other on the radio's ALIGN page. Past -90 dBm the far end decodes and a link can",
				" come up; past -75 it is clean. Range is the geometric mean of the two ends: dish to dish the dish range, horn to",
				" horn the horn's.");
		MICROWAVE_DISH_RANGE = BUILDER.comment(" Range of the small microwave dish, in blocks").defineInRange("microwave_dish_range", 1500, 16, 100000);
		MICROWAVE_HORN_RANGE_FACTOR = BUILDER.comment(" The large horn's range against the dish's").defineInRange("microwave_horn_range_factor", 6.0, 1.0, 100.0);
		MICROWAVE_BLACKOUT_LOSS = BUILDER.comment(" Blocks a radio blackout takes off every microwave link's range").defineInRange("microwave_blackout_loss", 20, 0, 100000);
		MICROWAVE_BEAM_WIDTH = BUILDER.comment(" A dish's beam width, degrees: pointing half this far off costs 3 dB at that end, the full width 12 dB, down",
				" to 30 dB on its sidelobes. Wider is more forgiving to aim; it also sets how far off a stray dish interferes",
				" (an existing world keeps the value it saved)").defineInRange("microwave_beam_width", 45.0, 1.0, 180.0);
		MICROWAVE_MAX_HOPS = BUILDER.comment(" Most microwave links a call, fax, APRS packet or bearing is relayed over. Radios at one site (touching, or on",
				" one power wire) join their links into one network, so a chain of sites relays end to end").defineInRange("microwave_max_hops", 8, 1, 64);
		MICROWAVE_INTERFERENCE_MHZ = BUILDER.comment(" Another dish in view on a frequency this close (MHz) spoils a link").defineInRange("microwave_interference_mhz", 30, 0, 1200);
		MICROWAVE_POWER_USE = BUILDER.comment(" Power a microwave radio draws per tick while on (a 20m radio transmitting draws 26)").defineInRange("microwave_power_use", 26, 0, 10000);
		DIRECTION_FINDER_POWER_USE = BUILDER.comment(" Power a direction finder draws per tick while on, from a wire to it or to any of its modules (radios_need_power = false runs it free)").defineInRange("direction_finder_power_use", 6, 0, 10000);
		MICROWAVE_SEARCH_SECONDS = BUILDER.comment(" About how long one sweep for a master link takes, in seconds").defineInRange("microwave_search_seconds", 12, 1, 600);
		BUILDER.pop();

		BUILDER.push("HF Manpack");
		MANPACK_RECEIVE_USE = BUILDER.comment(" Energy per tick while it is on and listening").defineInRange("manpack_receive_use", 2, 0, 10000);
		MANPACK_TRANSMIT_USE = BUILDER.comment(" Energy per tick while it transmits (QRP)").defineInRange("manpack_transmit_use", 13, 0, 10000);
		BUILDER.pop();

		BUILDER.push("Commercial Stations");
		COMMERCIAL_STATION_RANGE = BUILDER.comment(" Commercial radio modules stay on the air with their chunks unloaded. A radio site with a module nobody has",
				" been near yet is on the air too, once a player comes within this many blocks of where it will be (0: only",
				" sites already generated are)").defineInRange("commercial_station_range", 6000, 0, 100000);
		BUILDER.pop();

		BUILDER.push("Moderation");
		BUILDER.comment(" A log of radio traffic for server moderators, kept in <world>/radiocraft/moderation: each transmission once, at",
				" its source, with who heard it. Off by default. Consent laws (two-party US states, GDPR) apply to a server that",
				" turns it on.");
		MODERATION_RECORD_RADIO = BUILDER.comment(" Log transmissions over radios: player voice as it arrived, data, CW, and notes for the rest").define("moderation_record_radio", false);
		MODERATION_RECORD_PROXIMITY = BUILDER.comment(" Also log plain Simple Voice Chat (no radio), separately").define("moderation_record_proximity", false);
		MODERATION_RETENTION_DAYS = BUILDER.comment(" Days the log is kept; whole hours of audio and whole days of the index are deleted after that.",
				" Flagged transmissions are kept until unflagged").defineInRange("moderation_retention_days", 7, 1, 3650);
		MODERATION_METADATA_ONLY = BUILDER.comment(" Keep who, when, where, frequency, hearers, data and notes, but no audio").define("moderation_metadata_only", false);
		MODERATION_STORAGE_CAP_GB = BUILDER.comment(" Most disk the log's audio may use, in GB; the oldest hours go first past it").defineInRange("moderation_storage_cap_gb", 5.0, 0.01, 10000.0);
		MODERATION_ARCHIVE_QUALITY = BUILDER.comment(" ORIGINAL keeps voice as it arrived (about 11-14 MB an hour of speech). NARROWBAND would re-encode it at",
				" 8-12 kbps; not available yet (the voice chat's server side has no bitrate setting), so it keeps ORIGINAL").defineEnum("moderation_archive_quality", ModerationQuality.ORIGINAL);
		MODERATION_NOTICE = BUILDER.comment(" Tell each player as they join that voice may be recorded, while any recording is on").define("moderation_notice", true);
		BUILDER.pop();

		BUILDER.push("Integrations");
		BUILDER.comment(" RadioCraft's support for other mods. Each one only does anything with that mod installed; turn one off and",
				" RadioCraft behaves as if the mod were not there (its items stay registered but do nothing).");
		INTEGRATION_CURIOS = BUILDER.comment(" Curios: handhelds on the belt, the manpack and CB portable on the back, the FCC badge").define("curios", true);
		INTEGRATION_CREATE = BUILDER.comment(" Create: the alternator turns rotation into power").define("create", true);
		INTEGRATION_SABLE = BUILDER.comment(" Sable: radios, antennas and wires on moving ships and airships").define("sable", true);
		INTEGRATION_ANOTHER_WEATHER_MOD = BUILDER.comment(" Another Weather Mod: its storms, wind and pressure drive weather stations, alerts and wind damage")
				.define("another_weather_mod", true);
		INTEGRATION_TRAVELERS_BACKPACK = BUILDER.comment(" Traveler's Backpack: the Manpack Radio Upgrade makes a worn backpack an HF manpack")
				.define("travelers_backpack", true);
		INTEGRATION_EMI = BUILDER.comment(" EMI: its lists kept off radio panels and the computer, the MARS mod hidden, the special recipes shown",
				" (read when EMI reloads, as a world is joined)").define("emi", true);
		INTEGRATION_LOOTR = BUILDER.comment(" Lootr: each player gets their own loot in RadioCraft's structure chests. Off, chests in newly generated",
				" RadioCraft structures stay ordinary chests").define("lootr", true);
		INTEGRATION_CC_TWEAKED = BUILDER.comment(" CC: Tweaked: radios and Headless APRS TNCs are peripherals that computers can work from Lua")
				.define("cc_tweaked", true);
		INTEGRATION_SOPHISTICATED_BACKPACKS = BUILDER.comment(" Sophisticated Backpacks: the Manpack Radio Upgrade makes a worn backpack an HF manpack")
				.define("sophisticated_backpacks", true);
		INTEGRATION_BLUEMAP = BUILDER.comment(" BlueMap: repeaters and satellite footprints as marker sets on the web map").define("bluemap", true);
		INTEGRATION_OPEN_PARTIES_AND_CLAIMS = BUILDER.comment(" Open Parties and Claims: a party is a ham club with a club callsign, club stations in its claims",
				" and a shared club log").define("open_parties_and_claims", true);
		BUILDER.pop();

		SPEC = BUILDER.build();
	}

}
