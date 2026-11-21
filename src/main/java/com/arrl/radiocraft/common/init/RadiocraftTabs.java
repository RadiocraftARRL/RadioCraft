package com.arrl.radiocraft.common.init;

import com.arrl.radiocraft.Radiocraft;
import com.arrl.radiocraft.common.radio.crystal.CrystalBand;
import com.arrl.radiocraft.common.radio.crystal.CrystalQuality;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;
import java.util.function.Supplier;

/**
 * Registry class for creative mode tabs
 */
public class RadiocraftTabs {

    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS = DeferredRegister.create(BuiltInRegistries.CREATIVE_MODE_TAB, Radiocraft.MOD_ID);

    public static CreativeModeTab TAB = CreativeModeTab.builder().icon(() -> new ItemStack(RadiocraftItems.HF_RADIO_10M.get())).title(Component.translatable(Radiocraft.translationKey("tabs", "main_tab"))).displayItems((itemDisplayParameters, output) -> {

        // In the development environment, we load everything.
        // In the release version, we only enabled working items/blocks. So put all stuff not ready for release here.
        if (Radiocraft.IS_DEVELOPMENT_ENV) {
			// Nothing here at the moment: everything registered works.
		}

		// Anything below here should be in the release creative menu
        // The HF station and its antennas (working since the 2026-10 rework)
        RadiocraftItems.VHF_BASE_STATION_VARIANTS.values().forEach(output::accept);
        output.accept(RadiocraftItems.VHF_RECEIVER.get());
        RadiocraftItems.HF_RADIO_10M_VARIANTS.values().forEach(output::accept);
        RadiocraftItems.HF_RADIO_20M_VARIANTS.values().forEach(output::accept);
        RadiocraftItems.HF_RADIO_40M_VARIANTS.values().forEach(output::accept);
        RadiocraftItems.HF_RADIO_80M_VARIANTS.values().forEach(output::accept);
        output.accept(RadiocraftItems.HF_RECEIVER.get());
        output.accept(RadiocraftItems.QRP_RADIO_20M.get());
        output.accept(RadiocraftItems.QRP_RADIO_40M.get());
        output.accept(RadiocraftItems.ANTENNA_POLE.get());
        output.accept(RadiocraftItems.TOWER_FOOTHOLD.get());
        output.accept(RadiocraftItems.OLD_TOWER_FOOTHOLD.get());
        output.accept(RadiocraftItems.ANTENNA_TUNER.get());
        output.accept(RadiocraftItems.ANTENNA_WIRE.get());
        output.accept(RadiocraftItems.ANTENNA_CONNECTOR.get());
        output.accept(RadiocraftItems.BALUN_ONE_TO_ONE.get());
        output.accept(RadiocraftItems.VERTICAL_ANTENNA_BASE.get()); // 2026-11-18.
        output.accept(RadiocraftItems.BALUN_FOUR_TO_ONE.get());
        output.accept(RadiocraftItems.BALUN_TWO_TO_ONE.get());
        output.accept(RadiocraftItems.BALUN_NINE_TO_ONE.get());
        output.accept(RadiocraftItems.COAX_WIRE.get());
        RadiocraftItems.COLOURED_COAX.values().forEach(coax -> output.accept(coax.get()));
        output.accept(RadiocraftItems.RADIATING_COAX.get()); // The leaky feeder (2026-11-20).
        output.accept(RadiocraftItems.PASSTHROUGH.get());
        output.accept(RadiocraftItems.PARROT_CONTROLLER.get());
        output.accept(RadiocraftItems.YAGI_ANTENNA.get());
        output.accept(RadiocraftItems.J_POLE_ANTENNA.get());
        output.accept(RadiocraftItems.AIRBAND_ANTENNA.get());
        output.accept(RadiocraftItems.AIRBAND_GROUND_PLANE.get());
        output.accept(RadiocraftItems.FM_BROADCAST_ANTENNA.get()); // The FM broadcast antenna (2026-11-16).
        output.accept(RadiocraftItems.EGGBEATER_ANTENNA.get());
        output.accept(RadiocraftItems.SATELLITE_TRACKER.get()); // The satellite tracking antenna (2026-11-12).
        output.accept(RadiocraftItems.HANDHELD_YAGI.get()); // Satellites from a handheld, held in the offhand (2026-11-15).
        output.accept(RadiocraftItems.IAMBIC_KEYER.get()); // The iambic keyer (2026-11-12).
        output.accept(RadiocraftItems.SLIM_JIM_ANTENNA.get());
        output.accept(RadiocraftItems.RINGO_ANTENNA.get());
        output.accept(RadiocraftItems.FOLDED_DIPOLE_ANTENNA.get());
        output.accept(RadiocraftItems.TELETYPE.get());
        output.accept(RadiocraftItems.ALL_BAND_RADIO.get());
        output.accept(RadiocraftItems.MICROPHONE.get());
        output.accept(RadiocraftItems.AUTO_TUNER.get());
        output.accept(RadiocraftItems.LINEAR_AMPLIFIER.get()); // 2026-11-13.
        output.accept(RadiocraftItems.DUMMY_LOAD.get());
        output.accept(RadiocraftItems.FIVE_BTV_ANTENNA.get());
        output.accept(RadiocraftItems.CB_GROUND_PLANE_ANTENNA.get());
        output.accept(RadiocraftItems.IONOSONDE.get());
        output.accept(RadiocraftItems.IONOSPHERIC_PROCESSOR.get());
        output.accept(RadiocraftItems.HF_MANPACK.get());

        // Towers and microwave links (released 2026-10-27)
        output.accept(RadiocraftItems.TOWER_BEAM_THIN.get());
        output.accept(RadiocraftItems.TOWER_BEAM.get());
        output.accept(RadiocraftItems.TOWER_BEAM_THICK.get());
        output.accept(RadiocraftItems.TOWER_BEACON.get());
        output.accept(RadiocraftItems.TOWER_BEACON_CONTROLLER.get()); // Not craftable: creative and structures.
        output.accept(RadiocraftItems.SATELLITE_DISH.get()); // The microwave dish.
        output.accept(RadiocraftItems.MICROWAVE_HORN.get()); // The large horn: a dish with six times the reach.
        output.accept(RadiocraftItems.MICROWAVE_RADIO.get());
        output.accept(RadiocraftItems.TELEPHONE.get());
        output.accept(RadiocraftItems.PABX.get());
        output.accept(RadiocraftItems.PHONE_PA.get());
        output.accept(RadiocraftItems.REPEATER_AUTOPATCH.get());
        output.accept(RadiocraftItems.FIELD_PHONE.get());

        // Speakers (released 2026-10-27)
        RadiocraftItems.DESK_SPEAKERS.values().forEach(item -> output.accept(item.get()));
        output.accept(RadiocraftItems.LARGE_SPEAKER.get());
        output.accept(RadiocraftItems.PREMIUM_SPEAKER_MARBLE.get());
        output.accept(RadiocraftItems.PREMIUM_SPEAKER_IRON.get());
        output.accept(RadiocraftItems.PREMIUM_SPEAKER_GOLD.get());
        output.accept(RadiocraftItems.WALL_SPEAKER.get());
        output.accept(RadiocraftItems.LOUDSPEAKER.get());

        // Direction finding (released 2026-10-27)
        output.accept(RadiocraftItems.DIRECTION_FINDER.get());
        output.accept(RadiocraftItems.MAP_DIRECTION_FINDER.get());
        output.accept(RadiocraftItems.DIRECTION_FINDER_MODULE.get());
        output.accept(RadiocraftItems.WORLD_MAP_MODULE.get());
        output.accept(RadiocraftItems.HANDHELD_DIRECTION_FINDER.get());

        // Repeaters
        output.accept(RadiocraftItems.VHF_REPEATER.get());
        output.accept(RadiocraftItems.COMMERCIAL_REPEATER.get());
        output.accept(RadiocraftItems.COMMERCIAL_RADIO_MODULE.get());
        output.accept(RadiocraftItems.DUPLEXER.get());
        output.accept(RadiocraftItems.ANTENNA_SPLITTER.get());
        output.accept(RadiocraftItems.ANTENNA_SWITCH.get());
        output.accept(RadiocraftItems.WIRE_JUNCTION.get());
        output.accept(RadiocraftItems.POWER_SWITCH_ON_OFF.get()); // Switch power circuits by hand or redstone.
        output.accept(RadiocraftItems.POWER_SWITCH_LEFT_RIGHT.get());
        output.accept(RadiocraftItems.BATTERY_METER.get()); // The charge of the batteries on its wire.
        output.accept(RadiocraftItems.LIGHTNING_ARRESTOR.get()); // Stops a strike's surge on the coax.
        output.accept(RadiocraftItems.GROUND_ROD.get()); // Grounds the station: less HF noise, and the arrestor works.
        output.accept(RadiocraftItems.DTMF_ENCODER.get()); // Remote control over the air, a repeater's or anyone's.
        output.accept(RadiocraftItems.DTMF_DECODER.get());

        // Server admins: not craftable
        output.accept(RadiocraftItems.MODERATION_COMPUTER.get()); // The moderation log's screen, locked to whoever places it.

        // APRS and packet
        output.accept(RadiocraftItems.RADIO_INTERFACE.get());
        output.accept(RadiocraftItems.APRS_TERMINAL.get());
        RadiocraftItems.RADIO_FAXES.values().forEach(item -> output.accept(item.get()));
        output.accept(RadiocraftItems.TELETYPE_ROLL.get());
        output.accept(RadiocraftItems.WEATHER_STATION.get());
        output.accept(RadiocraftItems.WEFAX_RECEIVER.get());
        output.accept(RadiocraftItems.TAPE_PLAYER.get());
        for(int reel = 0; reel < com.arrl.radiocraft.common.datacomponents.TapeContents.REEL_COLOURS; reel++) {
            net.minecraft.world.item.ItemStack tape = new net.minecraft.world.item.ItemStack(RadiocraftItems.TAPE_REEL.get());
            tape.set(com.arrl.radiocraft.common.init.RadiocraftDataComponent.TAPE_CONTENTS.get(),
                    com.arrl.radiocraft.common.datacomponents.TapeContents.BLANK.withColorway(reel * com.arrl.radiocraft.common.datacomponents.TapeContents.LABEL_COLOURS));
            output.accept(tape);
        }

        // Power: radios need it by default (radios_need_power)
        output.accept(RadiocraftItems.SOLAR_PANEL.get());
        output.accept(RadiocraftItems.CHARGE_CONTROLLER.get());
        output.accept(RadiocraftItems.LARGE_BATTERY.get());
        output.accept(RadiocraftItems.STABLE_CHEMICAL_BATTERY.get()); // An emergency reserve, switched on by redstone.
        output.accept(RadiocraftItems.SMALL_BATTERY.get());
        output.accept(RadiocraftItems.SMALL_ALKALINE_BATTERY.get());
        output.accept(RadiocraftItems.WATERPROOF_WIRE.get());
        output.accept(RadiocraftItems.DATA_WIRE.get());
        RadiocraftItems.COLOURED_DATA_WIRE.values().forEach(wire -> output.accept(wire.get()));

        output.accept(RadiocraftItems.DESK_CHARGER.get());

        // General crafting-only ingredients (Not used yet, but they are "finished")
        output.accept(RadiocraftItems.HF_CIRCUIT_BOARD.get());
        output.accept(RadiocraftItems.ALL_BAND_CIRCUIT_BOARD.get());
        output.accept(RadiocraftItems.FERRITE_CORE.get());
        output.accept(RadiocraftItems.COAXIAL_CORE.get());
        output.accept(RadiocraftItems.INSULATION.get());
        output.accept(RadiocraftItems.MICROPHONE_ELEMENT.get());

        // The antenna analyzer
        output.accept(RadiocraftItems.ANTENNA_ANALYZER.get());

        // Crafting ingredients for the VHF Handheld
        for(CrystalBand band : CrystalBand.values()) // Raw crystals, then the encased ones, pure to poor.
            for(CrystalQuality quality : List.of(CrystalQuality.PURE, CrystalQuality.GOOD, CrystalQuality.POOR))
                output.accept(RadiocraftItems.CRYSTALS.get(band).get(quality).get());
        for(CrystalBand band : CrystalBand.values())
            for(CrystalQuality quality : List.of(CrystalQuality.PURE, CrystalQuality.GOOD, CrystalQuality.POOR))
                output.accept(RadiocraftItems.ENCASED_CRYSTALS.get(band).get(quality).get());
        output.accept(RadiocraftItems.RADIO_SPEAKER.get());
        output.accept(RadiocraftItems.HAND_MICROPHONE.get());
        output.accept(RadiocraftItems.WIRE.get());
        RadiocraftItems.COLOURED_WIRE.values().forEach(wire -> output.accept(wire.get()));

        RadiocraftItems.VHF_HANDHELD_VARIANTS.values().forEach(output::accept);
        output.accept(RadiocraftItems.BASIC_COMMERCIAL_HANDHELD.get());
        output.accept(RadiocraftItems.UPGRADED_COMMERCIAL_HANDHELD.get());
        output.accept(RadiocraftItems.RADIO_CLONER.get());
        output.accept(RadiocraftItems.COMMERCIAL_MOBILE.get());
        output.accept(RadiocraftItems.LOW_BAND_MOBILE.get());
        output.accept(RadiocraftItems.MARINE_HANDHELD.get());
        output.accept(RadiocraftItems.MARINE_RADIO.get());
        output.accept(RadiocraftItems.DISTRESS_BEACON.get()); // 2026-11-09: distress alerting.
        output.accept(RadiocraftItems.SPENT_DISTRESS_BEACON.get());
        output.accept(com.arrl.radiocraft.common.items.CbPortableItem.charged(RadiocraftItems.CB_PORTABLE.get())); // Charged, ready to use.
        output.accept(RadiocraftItems.CB_MOBILE_PC68.get());
        output.accept(RadiocraftItems.CB_MOBILE_5875.get());
        output.accept(RadiocraftItems.AIRBAND_RADIO.get());
        output.accept(RadiocraftItems.FM_BROADCAST_TRANSMITTER.get());
        output.accept(RadiocraftItems.FM_BROADCAST_RECEIVER.get());
        output.accept(RadiocraftItems.APRS_MODULE.get());
        output.accept(RadiocraftItems.MARS_MOD.get());
        output.accept(RadiocraftItems.BLANK_VHF_LICENSE.get());
        output.accept(RadiocraftItems.BLANK_LOW_BAND_LICENSE.get());
        output.accept(RadiocraftItems.COMMERCIAL_LICENSE_UPGRADE.get());
        output.accept(RadiocraftItems.AMATEUR_SATELLITE_CONTRACT.get()); // Satellites (2026-11-11).
        output.accept(RadiocraftItems.COMMERCIAL_SATELLITE_CONTRACT.get());
        output.accept(RadiocraftItems.AMATEUR_GEOSTATIONARY_CONTRACT.get()); // 2026-11-12.
        output.accept(RadiocraftItems.COMMERCIAL_GEOSTATIONARY_CONTRACT.get());
        output.accept(RadiocraftItems.SATELLITE_LICENSE.get());
        output.accept(RadiocraftItems.FIRE_ALARM_BOX.get()); // Fire alarms and SCADA (2026-11-10).
        output.accept(RadiocraftItems.PULL_STATION.get());
        output.accept(RadiocraftItems.YELLOW_PULL_STATION.get());
        output.accept(RadiocraftItems.WHITE_PULL_STATION.get());
        output.accept(RadiocraftItems.OUTDOOR_PULL_BOX.get());
        output.accept(RadiocraftItems.YELLOW_OUTDOOR_PULL_BOX.get());
        output.accept(RadiocraftItems.WHITE_OUTDOOR_PULL_BOX.get());
        output.accept(RadiocraftItems.PANIC_BUTTON.get());
        output.accept(RadiocraftItems.FIRE_BELL.get());
        output.accept(RadiocraftItems.FIRE_ALARM_CONTROLLER.get());
        output.accept(RadiocraftItems.FIRE_ALARM_KEY.get());
        output.accept(RadiocraftItems.SCADA_RTU.get());
        output.accept(RadiocraftItems.SCADA_MASTER.get());
        output.accept(RadiocraftItems.BAND_PLAN.get());
        output.accept(RadiocraftItems.CAMERA.get());
        output.accept(RadiocraftItems.PHOTO_PAPER.get());
        output.accept(RadiocraftItems.COLOR_PHOTO_PAPER.get());
        // The radio computer (1.12): monitor on the computer, scanner beside it, and a floppy for each program.
        output.accept(RadiocraftItems.COMPUTER_MONITOR.get());
        output.accept(RadiocraftItems.RADIO_COMPUTER.get());
        output.accept(RadiocraftItems.COMPUTER_REDSTONE.get()); // 2026-11-13.
        output.accept(RadiocraftItems.SCANNER.get());
        output.accept(RadiocraftItems.EXTERNAL_CRT_MONITOR.get()); // 2026-11-12: a WXSAT computer's weather satellite mosaic, or a premium radio's waterfall.
        output.accept(RadiocraftItems.FLOPPY_DISK.get());
        RadiocraftItems.FLOPPIES.values().forEach(floppy -> output.accept(floppy.get()));
        output.accept(RadiocraftItems.ALL_APPS_FLOPPY.get()); // Creative only: no recipe.
        output.accept(RadiocraftItems.QSL_CARD.get()); // Computer batch 3C: a blank card of the plain design, and the album.
        output.accept(com.arrl.radiocraft.common.qsl.QslCards.stack(com.arrl.radiocraft.common.qsl.QslCard.HANDWRITTEN, 1)); // 2026-11-21.
        output.accept(RadiocraftItems.LOGBOOK.get());
        output.accept(RadiocraftItems.QSL_ALBUM.get());
        // ADS-B (1.12 step 9): the beacon for craft, the receiver and its antenna.
        output.accept(RadiocraftItems.ADSB_BEACON.get());
        output.accept(RadiocraftItems.ADSB_RECEIVER.get());
        output.accept(RadiocraftItems.ADSB_ANTENNA.get());
        output.accept(RadiocraftItems.WEATHER_ALERT_GENERATOR.get()); // Weather alerts (1.12).
        output.accept(RadiocraftItems.WEATHER_ALERT_RECEIVER.get());
        output.accept(RadiocraftItems.WEATHER_OBSERVER.get()); // 2026-11-18.
        output.accept(RadiocraftItems.HEADLESS_TNC.get()); // 2026-11-18.
        output.accept(RadiocraftItems.WEATHER_DISPLAY.get()); // 2026-11-18.
        output.accept(RadiocraftItems.REAL_WORLD_INTERFACE.get()); // 1.12 step 11; off unless the server config turns it on.
        // FCC gear (1.12 step 10). The badge is left out on purpose: operators issue it with /radiocraft fcc badge.
        output.accept(RadiocraftItems.FCC_HAT.get());
        output.accept(RadiocraftItems.FCC_JACKET.get());
        output.accept(RadiocraftItems.FCC_BANNER_PATTERN.get());
        output.accept(RadiocraftItems.WOUFF_HONG.get());
        ItemStack fccBanner = com.arrl.radiocraft.common.fcc.FccGear.banner(itemDisplayParameters.holders());
        if(!fccBanner.isEmpty())
            output.accept(fccBanner);

    }).build();

    public static Supplier<CreativeModeTab> RADIOCRAFT_TAB = CREATIVE_TABS.register("radiocraft_tabs", () -> TAB);
}
