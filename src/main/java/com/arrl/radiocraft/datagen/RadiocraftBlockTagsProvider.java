package com.arrl.radiocraft.datagen;

import com.arrl.radiocraft.Radiocraft;
import com.arrl.radiocraft.common.init.RadiocraftBlocks;
import com.arrl.radiocraft.common.init.RadiocraftTags;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.common.data.BlockTagsProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

import javax.annotation.Nullable;
import java.util.concurrent.CompletableFuture;

public class RadiocraftBlockTagsProvider extends BlockTagsProvider {

    public RadiocraftBlockTagsProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider, @Nullable ExistingFileHelper existingFileHelper) {
        super(output, lookupProvider, Radiocraft.MOD_ID, existingFileHelper);
    }

    @Override
    protected void addTags(HolderLookup.Provider provider) {
        // Every block that drops itself needs a pickaxe, as they copy stone (or iron bars). Wires break by hand.
        tag(BlockTags.MINEABLE_WITH_PICKAXE).add(RadiocraftBlockLootProvider.blocks().stream()
                .filter(block -> block.defaultBlockState().requiresCorrectToolForDrops()).toArray(Block[]::new));
        // The alternator only exists with Create (compat/create).
        tag(BlockTags.MINEABLE_WITH_PICKAXE).addOptional(com.arrl.radiocraft.Radiocraft.id("alternator"));

        tag(BlockTags.CLIMBABLE).add(RadiocraftBlocks.TOWER_FOOTHOLD.get(), RadiocraftBlocks.OLD_TOWER_FOOTHOLD.get());

        // Define the POWER_BLOCKS tag
        tag(RadiocraftTags.Blocks.POWER_BLOCKS)
                .add(RadiocraftBlocks.WIRE.get())
                .add(RadiocraftBlocks.WATERPROOF_WIRE.get())
                .add(RadiocraftBlocks.COLOURED_WIRE.values().stream().map(net.neoforged.neoforge.registries.DeferredHolder::get).toArray(Block[]::new))
                .add(RadiocraftBlocks.WIRE_JUNCTION.get())
                .add(RadiocraftBlocks.POWER_SWITCH_ON_OFF.get(), RadiocraftBlocks.POWER_SWITCH_LEFT_RIGHT.get())
                .add(RadiocraftBlocks.BATTERY_METER.get())
                .add(RadiocraftBlocks.SOLAR_PANEL.get())
                .add(RadiocraftBlocks.LARGE_BATTERY.get())
                .add(RadiocraftBlocks.STABLE_CHEMICAL_BATTERY.get())
                .add(RadiocraftBlocks.CHARGE_CONTROLLER.get())
                .add(RadiocraftBlocks.SATELLITE_TRACKER.get()) // Its az/el mount runs on a power wire (2026-11-12).
                .add(RadiocraftBlocks.AUTO_TUNER.get())
                .add(RadiocraftBlocks.LINEAR_AMPLIFIER.get())
                .add(RadiocraftBlocks.SCADA_RTU.get(), RadiocraftBlocks.SCADA_MASTER.get()) // On power (2026-11-13).
                .add(RadiocraftBlocks.ALL_BAND_RADIO.get())
                .add(RadiocraftBlocks.HF_RADIO_10M_VARIANTS.values().toArray(Block[]::new))
                .add(RadiocraftBlocks.HF_RADIO_20M_VARIANTS.values().toArray(Block[]::new))
                .add(RadiocraftBlocks.HF_RADIO_40M_VARIANTS.values().toArray(Block[]::new))
                .add(RadiocraftBlocks.HF_RADIO_80M_VARIANTS.values().toArray(Block[]::new))
                .add(RadiocraftBlocks.HF_RECEIVER.get())
                .add(RadiocraftBlocks.QRP_RADIO_20M.get())
                .add(RadiocraftBlocks.QRP_RADIO_40M.get())
                .add(RadiocraftBlocks.VHF_BASE_STATION_VARIANTS.values().toArray(Block[]::new))
                .add(RadiocraftBlocks.VHF_RECEIVER.get())
                .add(RadiocraftBlocks.VHF_REPEATER.get())
                .add(RadiocraftBlocks.COMMERCIAL_REPEATER.get()) // Its charger runs off the station's power wire, to any cell of the rack.
                .add(RadiocraftBlocks.COMMERCIAL_MOBILE.get(), RadiocraftBlocks.LOW_BAND_MOBILE.get(), RadiocraftBlocks.MARINE_RADIO.get())
                .add(RadiocraftBlocks.CB_MOBILE_5875.get(), RadiocraftBlocks.CB_MOBILE_PC68.get())
                .add(RadiocraftBlocks.AIRBAND_RADIO.get(), RadiocraftBlocks.FM_BROADCAST_TRANSMITTER.get(), RadiocraftBlocks.FM_BROADCAST_RECEIVER.get())
                .add(RadiocraftBlocks.REAL_WORLD_INTERFACE.get()) // A station on power and coax (1.12 step 11).
                .add(RadiocraftBlocks.DIRECTION_FINDER_MODULE.get()) // Passes power on to the finder and the next module.
                .add(RadiocraftBlocks.MICROWAVE_RADIO.get())
                .add(RadiocraftBlocks.DIRECTION_FINDER.get(), RadiocraftBlocks.MAP_DIRECTION_FINDER.get())
                .add(RadiocraftBlocks.APRS_TERMINAL.get()) // The H19 is mains fed (TerminalPowerGameTests).
                .add(RadiocraftBlocks.DESK_CHARGER.get()) // Charges from the wire (DeskChargerNetworkObject).
                .add(RadiocraftBlocks.PABX.get())
                .add(RadiocraftBlocks.FIELD_PHONE.get()) // Needs none, but is louder and takes more phones with it.
                .add(RadiocraftBlocks.ADSB_BEACON.get(), RadiocraftBlocks.ADSB_RECEIVER.get()) // ADS-B (1.12 step 9).
                .add(RadiocraftBlocks.WEATHER_ALERT_GENERATOR.get()) // Weather alerts (1.12); the receiver runs on its battery.
                .add(RadiocraftBlocks.RADIO_COMPUTER.get()); // Draws an HF receiver's power while in use (1.12).

        // Data wire (2026-10-30) links these to radios and to each other; power wire no longer does. Radios take it too
        // (WireBlock#isDataConnection).
        tag(RadiocraftTags.Blocks.DATA_BLOCKS)
                .add(RadiocraftBlocks.DATA_WIRE.get())
                .add(RadiocraftBlocks.COLOURED_DATA_WIRE.values().stream().map(net.neoforged.neoforge.registries.DeferredHolder::get).toArray(Block[]::new))
                .add(RadiocraftBlocks.WALL_SPEAKER.get(), RadiocraftBlocks.LOUDSPEAKER.get()) // The wire is their speaker line.
                .add(RadiocraftBlocks.DESK_SPEAKERS.values().stream().map(net.neoforged.neoforge.registries.DeferredHolder::get).toArray(Block[]::new)) // For a Phone PA.
                .add(RadiocraftBlocks.LARGE_SPEAKER.get(), RadiocraftBlocks.PREMIUM_SPEAKER_MARBLE.get(), RadiocraftBlocks.PREMIUM_SPEAKER_IRON.get(), RadiocraftBlocks.PREMIUM_SPEAKER_GOLD.get())
                .add(RadiocraftBlocks.PHONE_PA.get(), RadiocraftBlocks.FIELD_PHONE.get()) // The field phone's line.
                .add(RadiocraftBlocks.REPEATER_AUTOPATCH.get()) // To its PABX and its repeater.
                .add(RadiocraftBlocks.MICROWAVE_RADIO.get()) // The line to the stations it serves and its site's other radios:
                .add(RadiocraftBlocks.TELEPHONE.get(), RadiocraftBlocks.PABX.get(), RadiocraftBlocks.APRS_TERMINAL.get(),
                        RadiocraftBlocks.DIRECTION_FINDER.get(), RadiocraftBlocks.MAP_DIRECTION_FINDER.get())
                .add(RadiocraftBlocks.RADIO_FAXES.values().stream().map(net.neoforged.neoforge.registries.DeferredHolder::get).toArray(Block[]::new))
                .add(RadiocraftBlocks.RADIO_INTERFACE.get(), RadiocraftBlocks.TELETYPE.get(), RadiocraftBlocks.WEFAX_RECEIVER.get(),
                        RadiocraftBlocks.TAPE_PLAYER.get(), RadiocraftBlocks.IONOSPHERIC_PROCESSOR.get())
                .add(RadiocraftBlocks.DTMF_DECODER.get(), RadiocraftBlocks.DTMF_ENCODER.get())
                .add(RadiocraftBlocks.RADIO_COMPUTER.get(), RadiocraftBlocks.SCANNER.get()) // The computer's line to its radios, scanner and station bus.
                .add(RadiocraftBlocks.ADSB_RECEIVER.get()) // The computer's ADS-B program reads it.
                .add(RadiocraftBlocks.WEATHER_ALERT_GENERATOR.get()) // Its line to the APRS station (weather alerts, 1.12).
                .add(RadiocraftBlocks.WEATHER_OBSERVER.get()) // Its line to its radio (2026-11-18).
                .add(RadiocraftBlocks.HEADLESS_TNC.get()) // Its lines to its radio and H19 (2026-11-18).
                .add(RadiocraftBlocks.MICROPHONE.get()) // A desk mic away from its radio, on the radio's data wire (2026-11-14).
                .add(RadiocraftBlocks.WEATHER_ALERT_RECEIVER.get(), RadiocraftBlocks.WEATHER_STATION.get()) // An FM station's alert decoder and instruments (2026-11-14).
                .add(RadiocraftBlocks.WIRE_JUNCTION.get()) // Data wire of any colour joins through it, as power wire does (2026-11-09).
                .addTag(RadiocraftTags.Blocks.SIREN_SPEAKERS); // A commercial radio's public address (2026-11-13).

        // Signal sources that only report a reading: Another Weather Mod's instruments re-read the weather every second, and
        // in a storm each new reading popped a nearby radio with interference (2026-10-30).
        tag(RadiocraftTags.Blocks.RF_TRANSPARENT)
                .addTag(net.minecraft.tags.BlockTags.PLANKS)
                .addTag(net.minecraft.tags.BlockTags.WOODEN_STAIRS)
                .addTag(net.minecraft.tags.BlockTags.WOODEN_SLABS)
                .addTag(net.minecraft.tags.BlockTags.WOOL)
                .addTag(net.minecraft.tags.BlockTags.LEAVES)
                .addTag(net.neoforged.neoforge.common.Tags.Blocks.GLASS_BLOCKS)
                .addTag(net.neoforged.neoforge.common.Tags.Blocks.GLASS_PANES);

        tag(RadiocraftTags.Blocks.QUIET_SIGNAL_SOURCES)
                .add(RadiocraftBlocks.WEFAX_RECEIVER.get())
                .add(RadiocraftBlocks.WEATHER_ALERT_RECEIVER.get()) // Its alert pulse, like the WEFAX receiver's.
                .add(RadiocraftBlocks.DTMF_DECODER.get()) // It sits against its radio: its output must not crackle in it.
                .addOptional(ResourceLocation.fromNamespaceAndPath("anotherweathermod", "wind_vane"))
                .addOptional(ResourceLocation.fromNamespaceAndPath("anotherweathermod", "barometer"))
                .addOptional(ResourceLocation.fromNamespaceAndPath("anotherweathermod", "thermometer"))
                .addOptional(ResourceLocation.fromNamespaceAndPath("anotherweathermod", "rain_gauge"))
                .addOptional(ResourceLocation.fromNamespaceAndPath("anotherweathermod", "solar_detector"))
                .addOptional(ResourceLocation.fromNamespaceAndPath("anotherweathermod", "tornado_sensor"));

        tag(RadiocraftTags.Blocks.SIREN_SPEAKERS) // A commercial radio's PA (2026-11-13): the electronic ones, not the rotor siren.
                .addOptional(ResourceLocation.fromNamespaceAndPath("anotherweathermod", "omni_siren"))
                .addOptional(ResourceLocation.fromNamespaceAndPath("anotherweathermod", "horn_siren"))
                .addOptional(ResourceLocation.fromNamespaceAndPath("anotherweathermod", "omni_siren_pole"))
                .addOptional(ResourceLocation.fromNamespaceAndPath("anotherweathermod", "horn_siren_pole"));

        // Another Weather Mod's wind ladder (2026-11-13): mounted antennas stand up to storms, coming down only now and
        // then in a category 5 hurricane or EF4+ tornado; coax only in a category 5 or EF5. Unused without AWM.
        tag(net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.BLOCK,
                ResourceLocation.fromNamespaceAndPath("anotherweathermod", "wind_damage/resilient")))
                .add(RadiocraftBlocks.J_POLE_ANTENNA.get(), RadiocraftBlocks.EGGBEATER_ANTENNA.get(), RadiocraftBlocks.SATELLITE_TRACKER.get())
                .add(RadiocraftBlocks.RINGO_ANTENNA.get(), RadiocraftBlocks.FOLDED_DIPOLE_ANTENNA.get(), RadiocraftBlocks.FIVE_BTV_ANTENNA.get())
                .add(RadiocraftBlocks.CB_GROUND_PLANE_ANTENNA.get(), RadiocraftBlocks.SLIM_JIM_ANTENNA.get(), RadiocraftBlocks.YAGI_ANTENNA.get())
                .add(RadiocraftBlocks.AIRBAND_ANTENNA.get(), RadiocraftBlocks.AIRBAND_GROUND_PLANE.get(), RadiocraftBlocks.FM_BROADCAST_ANTENNA.get(), RadiocraftBlocks.IONOSONDE.get())
                .add(RadiocraftBlocks.ADSB_ANTENNA.get(), RadiocraftBlocks.SATELLITE_DISH.get());
        tag(net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.BLOCK,
                ResourceLocation.fromNamespaceAndPath("anotherweathermod", "wind_resistant_ef5")))
                .add(RadiocraftBlocks.COAX_WIRE.get())
                .add(RadiocraftBlocks.RADIATING_COAX.get())
                .add(RadiocraftBlocks.COLOURED_COAX.values().stream().map(net.neoforged.neoforge.registries.DeferredHolder::get).toArray(Block[]::new));

        // Define the COAX_BLOCKS tag
        tag(RadiocraftTags.Blocks.COAX_BLOCKS)
                .add(RadiocraftBlocks.COAX_WIRE.get())
                .add(RadiocraftBlocks.RADIATING_COAX.get())
                .add(RadiocraftBlocks.COLOURED_COAX.values().stream().map(net.neoforged.neoforge.registries.DeferredHolder::get).toArray(Block[]::new))
                .add(RadiocraftBlocks.DUPLEXER.get())
                .add(RadiocraftBlocks.ANTENNA_SPLITTER.get())
                .add(RadiocraftBlocks.ANTENNA_SWITCH.get())
                .add(RadiocraftBlocks.ANTENNA_TUNER.get())
                .add(RadiocraftBlocks.LIGHTNING_ARRESTOR.get())
                .add(RadiocraftBlocks.AUTO_TUNER.get())
                .add(RadiocraftBlocks.LINEAR_AMPLIFIER.get())
                .add(RadiocraftBlocks.SCADA_RTU.get(), RadiocraftBlocks.SCADA_MASTER.get()) // On power (2026-11-13).
                .add(RadiocraftBlocks.ANTENNA_CONNECTOR.get())
                .add(RadiocraftBlocks.BALUN_ONE_TO_ONE.get())
                .add(RadiocraftBlocks.BALUN_FOUR_TO_ONE.get(), RadiocraftBlocks.BALUN_TWO_TO_ONE.get())
                .add(RadiocraftBlocks.BALUN_NINE_TO_ONE.get())
                .add(RadiocraftBlocks.VERTICAL_ANTENNA_BASE.get()) // 2026-11-18.
                .add(RadiocraftBlocks.J_POLE_ANTENNA.get(), RadiocraftBlocks.EGGBEATER_ANTENNA.get(), RadiocraftBlocks.SATELLITE_TRACKER.get())
                .add(RadiocraftBlocks.AIRBAND_ANTENNA.get(), RadiocraftBlocks.AIRBAND_GROUND_PLANE.get(), RadiocraftBlocks.FM_BROADCAST_ANTENNA.get())
                .add(RadiocraftBlocks.RINGO_ANTENNA.get(), RadiocraftBlocks.FOLDED_DIPOLE_ANTENNA.get())
                .add(net.minecraft.world.level.block.Blocks.LIGHTNING_ROD) // A very basic VHF antenna.
                .add(RadiocraftBlocks.IONOSONDE.get())
                .add(RadiocraftBlocks.FIVE_BTV_ANTENNA.get())
                .add(RadiocraftBlocks.CB_GROUND_PLANE_ANTENNA.get())
                .add(RadiocraftBlocks.SLIM_JIM_ANTENNA.get())
                .add(RadiocraftBlocks.YAGI_ANTENNA.get())
                .add(RadiocraftBlocks.DUMMY_LOAD.get())
                .add(RadiocraftBlocks.DIRECTION_FINDER_MODULE.get())
                .add(RadiocraftBlocks.IONOSPHERIC_PROCESSOR.get()) // Its coax runs to the Ionosonde Antenna.
                .add(RadiocraftBlocks.MICROWAVE_RADIO.get(), RadiocraftBlocks.SATELLITE_DISH.get(), RadiocraftBlocks.MICROWAVE_HORN.get())
                .add(RadiocraftBlocks.ALL_BAND_RADIO.get())
                .add(RadiocraftBlocks.HF_RADIO_10M_VARIANTS.values().toArray(Block[]::new))
                .add(RadiocraftBlocks.HF_RADIO_20M_VARIANTS.values().toArray(Block[]::new))
                .add(RadiocraftBlocks.HF_RADIO_40M_VARIANTS.values().toArray(Block[]::new))
                .add(RadiocraftBlocks.HF_RADIO_80M_VARIANTS.values().toArray(Block[]::new))
                .add(RadiocraftBlocks.HF_RECEIVER.get())
                .add(RadiocraftBlocks.QRP_RADIO_20M.get())
                .add(RadiocraftBlocks.QRP_RADIO_40M.get())
                .add(RadiocraftBlocks.VHF_BASE_STATION_VARIANTS.values().toArray(Block[]::new))
                .add(RadiocraftBlocks.VHF_RECEIVER.get())
                .add(RadiocraftBlocks.VHF_REPEATER.get())
                .add(RadiocraftBlocks.COMMERCIAL_REPEATER.get())
                .add(RadiocraftBlocks.COMMERCIAL_MOBILE.get(), RadiocraftBlocks.LOW_BAND_MOBILE.get(), RadiocraftBlocks.MARINE_RADIO.get())
                .add(RadiocraftBlocks.CB_MOBILE_5875.get(), RadiocraftBlocks.CB_MOBILE_PC68.get())
                .add(RadiocraftBlocks.AIRBAND_RADIO.get(), RadiocraftBlocks.FM_BROADCAST_TRANSMITTER.get(), RadiocraftBlocks.FM_BROADCAST_RECEIVER.get())
                .add(RadiocraftBlocks.REAL_WORLD_INTERFACE.get()) // A station on power and coax (1.12 step 11).
                .add(RadiocraftBlocks.ADSB_RECEIVER.get(), RadiocraftBlocks.ADSB_ANTENNA.get()) // ADS-B's 1090 MHz antenna to its receiver.
                .add(RadiocraftBlocks.WEATHER_ALERT_GENERATOR.get(), RadiocraftBlocks.WEATHER_ALERT_RECEIVER.get()); // Weather alerts (1.12) to a VHF antenna.

        // Define the ANTENNA_BLOCKS tag
        tag(RadiocraftTags.Blocks.ANTENNA_BLOCKS)
                .add(RadiocraftBlocks.COAX_WIRE.get())
                .add(RadiocraftBlocks.RADIATING_COAX.get())
                .add(RadiocraftBlocks.COLOURED_COAX.values().stream().map(net.neoforged.neoforge.registries.DeferredHolder::get).toArray(Block[]::new))
                .add(RadiocraftBlocks.ANTENNA_CONNECTOR.get()) // I'm not convinced this is the feed end of the antenna - jrddunbr
                .add(RadiocraftBlocks.VERTICAL_ANTENNA_BASE.get()) // 2026-11-18.
                .add(RadiocraftBlocks.BALUN_ONE_TO_ONE.get())
                .add(RadiocraftBlocks.BALUN_FOUR_TO_ONE.get(), RadiocraftBlocks.BALUN_TWO_TO_ONE.get())
                .add(RadiocraftBlocks.BALUN_NINE_TO_ONE.get())
                .add(RadiocraftBlocks.RINGO_ANTENNA.get(), RadiocraftBlocks.FOLDED_DIPOLE_ANTENNA.get())
                .add(RadiocraftBlocks.J_POLE_ANTENNA.get(), RadiocraftBlocks.EGGBEATER_ANTENNA.get(), RadiocraftBlocks.SATELLITE_TRACKER.get())
                .add(RadiocraftBlocks.AIRBAND_ANTENNA.get(), RadiocraftBlocks.AIRBAND_GROUND_PLANE.get(), RadiocraftBlocks.FM_BROADCAST_ANTENNA.get())
                .add(RadiocraftBlocks.IONOSONDE.get())
                .add(RadiocraftBlocks.FIVE_BTV_ANTENNA.get())
                .add(RadiocraftBlocks.CB_GROUND_PLANE_ANTENNA.get())
                .add(RadiocraftBlocks.SLIM_JIM_ANTENNA.get())
                .add(RadiocraftBlocks.YAGI_ANTENNA.get())
                .add(RadiocraftBlocks.DUMMY_LOAD.get())
                .add(RadiocraftBlocks.ANTENNA_TUNER.get())
                .add(RadiocraftBlocks.AUTO_TUNER.get());

        // Define the ANTENNA_WIRE_HOLDERS tag
        tag(RadiocraftTags.Blocks.ANTENNA_WIRE_HOLDERS)
                .add(RadiocraftBlocks.ANTENNA_CONNECTOR.get())
                .add(RadiocraftBlocks.BALUN_ONE_TO_ONE.get())
                .add(RadiocraftBlocks.BALUN_FOUR_TO_ONE.get(), RadiocraftBlocks.BALUN_TWO_TO_ONE.get())
                .add(RadiocraftBlocks.BALUN_NINE_TO_ONE.get());


    }
}
