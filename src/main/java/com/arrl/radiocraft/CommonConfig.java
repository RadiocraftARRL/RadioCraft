package com.arrl.radiocraft;

import net.neoforged.neoforge.common.ModConfigSpec;

public class CommonConfig {

	public static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();
	public static final ModConfigSpec SPEC;

	public static final ModConfigSpec.ConfigValue<Integer> LARGE_BATTERY_CAPACITY;
	public static final ModConfigSpec.ConfigValue<Integer> LARGE_BATTERY_OUTPUT;
	public static final ModConfigSpec.ConfigValue<Integer> SMALL_BATTERY_CAPACITY;
	public static final ModConfigSpec.ConfigValue<Integer> CHARGE_CONTROLLER_TICK;
	public static final ModConfigSpec.ConfigValue<Integer> SOLAR_PANEL_MAX_OUTPUT;
	public static final ModConfigSpec.ConfigValue<Double> SOLAR_PANEL_RAIN_MULTIPLIER;
	public static final ModConfigSpec.ConfigValue<Double> SOLAR_PANEL_SEVERE_MULTIPLIER;

	public static final ModConfigSpec.ConfigValue<Integer> HF_RADIO_10M_RECEIVE_TICK;
	public static final ModConfigSpec.ConfigValue<Integer> HF_RADIO_10M_TRANSMIT_TICK;
	public static final ModConfigSpec.ConfigValue<Integer> CB_RADIO_RECEIVE_TICK;
	public static final ModConfigSpec.ConfigValue<Integer> CB_RADIO_TRANSMIT_TICK;
	public static final ModConfigSpec.ConfigValue<Integer> HF_RADIO_20M_RECEIVE_TICK;
	public static final ModConfigSpec.ConfigValue<Integer> HF_RADIO_20M_TRANSMIT_TICK;
	public static final ModConfigSpec.ConfigValue<Integer> HF_RADIO_40M_RECEIVE_TICK;
	public static final ModConfigSpec.ConfigValue<Integer> HF_RADIO_40M_TRANSMIT_TICK;
	public static final ModConfigSpec.ConfigValue<Integer> HF_RADIO_80M_RECEIVE_TICK;
	public static final ModConfigSpec.ConfigValue<Integer> HF_RADIO_80M_TRANSMIT_TICK;
	public static final ModConfigSpec.ConfigValue<Integer> HF_RADIO_ALL_BAND_TRANSMIT_TICK;
	public static final ModConfigSpec.ConfigValue<Integer> HF_RADIO_ALL_BAND_RECEIVE_TICK;
	public static final ModConfigSpec.ConfigValue<Integer> HF_RECEIVER_TICK;
	public static final ModConfigSpec.ConfigValue<Integer> VHF_BASE_STATION_RECEIVE_TICK;
	public static final ModConfigSpec.ConfigValue<Integer> VHF_BASE_STATION_TRANSMIT_TICK;
	public static final ModConfigSpec.ConfigValue<Integer> VHF_RECEIVER_TICK;
	public static final ModConfigSpec.ConfigValue<Integer> VHF_REPEATER_RECEIVE_TICK;
	public static final ModConfigSpec.ConfigValue<Integer> VHF_REPEATER_TRANSMIT_TICK;
	public static final ModConfigSpec.ConfigValue<Integer> COMMERCIAL_REPEATER_BATTERY;
	public static final ModConfigSpec.ConfigValue<Integer> COMMERCIAL_REPEATER_CHARGE_RATE;
	public static final ModConfigSpec.ConfigValue<Integer> QRP_RADIO_20M_RECEIVE_TICK;
	public static final ModConfigSpec.ConfigValue<Integer> QRP_RADIO_20M_TRANSMIT_TICK;
	public static final ModConfigSpec.ConfigValue<Integer> QRP_RADIO_40M_RECEIVE_TICK;
	public static final ModConfigSpec.ConfigValue<Integer> QRP_RADIO_40M_TRANSMIT_TICK;




	static {
		BUILDER.push("Power Options ( * = Restart game to take effect)");
		BUILDER.comment(" Power is Forge Energy (FE), so other mods' generators and cables can charge a large battery. Balanced",
				" (2026-10-23) so one large Create water wheel (geared up to 8 RPM), or two small ones on one shaft, driving a",
				" Create: Crafts & Additions alternator (about 11 FE/t) just keeps up with a VHF base station transmitting 80% of",
				" the time (2 FE/t listening, 13 transmitting).");
		LARGE_BATTERY_CAPACITY = BUILDER.comment("*Energy capacity of large batteries. #default 260000 integer").defineInRange("large_battery_capacity", 260000, 1, Integer.MAX_VALUE);
		LARGE_BATTERY_OUTPUT = BUILDER.comment("*Max output per tick for a large battery. #default 80").defineInRange("large_battery_output", 80, 1, Integer.MAX_VALUE);
		SMALL_BATTERY_CAPACITY = BUILDER.comment("*Energy capacity of small batteries; a newly crafted one starts 50-70% charged. #default 60000 integer").defineInRange("small_battery_capacity", 60000, 1, Integer.MAX_VALUE);
		CHARGE_CONTROLLER_TICK = BUILDER.comment("*Amount of power a charge controller can process each tick: enough for 20 solar panels in full sun. Several controllers touching one array share its power. #default 180 integer").defineInRange("charge_controller_tick", 180, 0, Integer.MAX_VALUE);
		SOLAR_PANEL_MAX_OUTPUT = BUILDER.comment("*Maximum output of a solar power per tick. #default 9").defineInRange("solar_panel_max_output integer", 9, 0, Integer.MAX_VALUE);
		SOLAR_PANEL_RAIN_MULTIPLIER = BUILDER.comment("*Multiplier for solar panel output while raining #default 0.5").defineInRange("solar_panel_rain_multiplier double", 0.5D, 0.0D, 10.0D);
		SOLAR_PANEL_SEVERE_MULTIPLIER = BUILDER.comment("*Further multiplier for solar panel output under severe weather (hail, blizzard, sandstorm, damaging wind, tornado, hurricane), where a weather mod reports it #default 0.5")
				.defineInRange("solar_panel_severe_multiplier double", 0.5D, 0.0D, 10.0D);
		BUILDER.pop();

		BUILDER.push("Radio Options ( * = Restart game to take effect)");
		HF_RADIO_10M_RECEIVE_TICK = BUILDER.comment("*HF Radio (10m) power consumption per tick (while receiving) #default 8").defineInRange("hf_radio_10m_receive", 8, 0, Integer.MAX_VALUE);
		HF_RADIO_10M_TRANSMIT_TICK = BUILDER.comment("*HF Radio (10m) power consumption per tick (while transmitting) #default 26").defineInRange("hf_radio_10m_transmit", 26, 0, Integer.MAX_VALUE);
		CB_RADIO_RECEIVE_TICK = BUILDER.comment("*CB mobile power consumption per tick (while receiving), as an SSB rig #default 8").defineInRange("cb_radio_receive", 8, 0, Integer.MAX_VALUE);
		CB_RADIO_TRANSMIT_TICK = BUILDER.comment("*CB mobile power consumption per tick (while transmitting): only 5 W, a little over receiving #default 10").defineInRange("cb_radio_transmit", 10, 0, Integer.MAX_VALUE);
		HF_RADIO_20M_RECEIVE_TICK = BUILDER.comment("*HF Radio (20m) power consumption per tick (while receiving) #default 8").defineInRange("hf_radio_20m_receive", 8, 0, Integer.MAX_VALUE);
		HF_RADIO_20M_TRANSMIT_TICK = BUILDER.comment("*HF Radio (20m) power consumption per tick (while transmitting) #default 26").defineInRange("hf_radio_20m_transmit", 26, 0, Integer.MAX_VALUE);
		HF_RADIO_40M_RECEIVE_TICK = BUILDER.comment("*HF Radio (40m) power consumption per tick (while receiving) #default 8").defineInRange("hf_radio_40m_receive", 8, 0, Integer.MAX_VALUE);
		HF_RADIO_40M_TRANSMIT_TICK = BUILDER.comment("*HF Radio (40m) power consumption per tick (while transmitting) #default 26").defineInRange("hf_radio_40m_transmit", 26, 0, Integer.MAX_VALUE);
		HF_RADIO_80M_RECEIVE_TICK = BUILDER.comment("*HF Radio (80m) power consumption per tick (while receiving) #default 8").defineInRange("hf_radio_80m_receive", 8, 0, Integer.MAX_VALUE);
		HF_RADIO_80M_TRANSMIT_TICK = BUILDER.comment("*HF Radio (80m) power consumption per tick (while transmitting) #default 26").defineInRange("hf_radio_80m_transmit", 26, 0, Integer.MAX_VALUE);
		HF_RADIO_ALL_BAND_RECEIVE_TICK = BUILDER.comment("*HF Radio (all band) power consumption per tick (while receiving) #default 8").defineInRange("hf_radio_all_band_receive", 8, 0, Integer.MAX_VALUE);
		HF_RADIO_ALL_BAND_TRANSMIT_TICK = BUILDER.comment("*HF Radio (all band) power consumption per tick (while transmitting) #default 26").defineInRange("hf_radio_all_band_transmit", 26, 0, Integer.MAX_VALUE);
		HF_RECEIVER_TICK = BUILDER.comment("*HF Receiver power consumption per tick (while receiving) #default 8").defineInRange("hf_receiver", 8, 0, Integer.MAX_VALUE);
		QRP_RADIO_20M_RECEIVE_TICK = BUILDER.comment("*QRP Radio (20m) power consumption per tick (while receiving) #default 2").defineInRange("qrp_radio_20m_receive", 2, 0, Integer.MAX_VALUE);
		QRP_RADIO_20M_TRANSMIT_TICK = BUILDER.comment("*QRP Radio (20m) power consumption per tick (while transmitting) #default 13").defineInRange("qrp_radio_20m_transmit", 13, 0, Integer.MAX_VALUE);
		QRP_RADIO_40M_RECEIVE_TICK = BUILDER.comment("*QRP Radio (40m) power consumption per tick (while receiving) #default 2").defineInRange("qrp_radio_40m_receive", 2, 0, Integer.MAX_VALUE);
		QRP_RADIO_40M_TRANSMIT_TICK = BUILDER.comment("*QRP Radio (40m) power consumption per tick (while transmitting) #default 13").defineInRange("qrp_radio_40m_transmit", 13, 0, Integer.MAX_VALUE);
		VHF_BASE_STATION_RECEIVE_TICK = BUILDER.comment("*VHF Base Station power consumption per tick (while receiving) #default 2").defineInRange("vhf_base_station_receive", 2, 0, Integer.MAX_VALUE);
		VHF_BASE_STATION_TRANSMIT_TICK = BUILDER.comment("*VHF Base Station power consumption per tick (while transmitting) #default 13").defineInRange("vhf_base_station_transmit", 13, 0, Integer.MAX_VALUE);
		VHF_RECEIVER_TICK = BUILDER.comment("*VHF Receiver power consumption per tick (while receiving) #default 2").defineInRange("vhf_receiver", 2, 0, Integer.MAX_VALUE);
		VHF_REPEATER_RECEIVE_TICK = BUILDER.comment("*VHF Repeater power consumption per tick (while listening) #default 4").defineInRange("vhf_repeater_receive", 4, 0, Integer.MAX_VALUE);
		VHF_REPEATER_TRANSMIT_TICK = BUILDER.comment("*VHF Repeater power consumption per tick (while transmitting) #default 17").defineInRange("vhf_repeater_transmit", 17, 0, Integer.MAX_VALUE);
		COMMERCIAL_REPEATER_BATTERY = BUILDER.comment("*The commercial repeater's built-in battery: what it stores to ride out an outage (about 20 minutes listening, 2.5 transmitting, at the defaults). #default 100000").defineInRange("commercial_repeater_battery", 100000, 1, Integer.MAX_VALUE);
		COMMERCIAL_REPEATER_CHARGE_RATE = BUILDER.comment("*Most power a tick the commercial repeater's built-in charge controller takes from the wire, from batteries or solar panels alike. #default 60").defineInRange("commercial_repeater_charge_rate", 60, 0, Integer.MAX_VALUE);


		BUILDER.pop();

		SPEC = BUILDER.build();
	}

}
