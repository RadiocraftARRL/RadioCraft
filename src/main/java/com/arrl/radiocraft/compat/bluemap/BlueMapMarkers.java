package com.arrl.radiocraft.compat.bluemap;

import com.arrl.radiocraft.common.radio.RepeaterRegistry;
import com.arrl.radiocraft.common.radio.satellite.Satellite;
import com.arrl.radiocraft.common.radio.satellite.SatelliteOrbit;
import com.arrl.radiocraft.common.radio.satellite.Satellites;
import de.bluecolored.bluemap.api.BlueMapAPI;
import de.bluecolored.bluemap.api.BlueMapMap;
import de.bluecolored.bluemap.api.BlueMapWorld;
import de.bluecolored.bluemap.api.markers.MarkerSet;
import de.bluecolored.bluemap.api.markers.POIMarker;
import de.bluecolored.bluemap.api.markers.ShapeMarker;
import de.bluecolored.bluemap.api.math.Color;
import de.bluecolored.bluemap.api.math.Shape;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.Locale;

/** The marker sets RadioCraft keeps on BlueMap's maps. Only loaded with BlueMap installed. Server thread. */
final class BlueMapMarkers {

	static final String REPEATERS = "radiocraft_repeaters", SATELLITES = "radiocraft_satellites";
	private static final int EVERY_TICKS = 600;

	private static volatile BlueMapAPI api;
	private static int ticks = 0;

	private BlueMapMarkers() {
	}

	static void register() {
		BlueMapAPI.onEnable(enabled -> api = enabled);
		BlueMapAPI.onDisable(disabled -> api = null);
		NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> {
			if(++ticks >= EVERY_TICKS) {
				ticks = 0;
				update(event.getServer());
			}
		});
	}

	/** Puts the marker sets on every map of every level, or takes them off when switched off. */
	static void update(MinecraftServer server) {
		BlueMapAPI now = api;
		if(now == null)
			return;
		boolean on = BlueMapCompat.active();
		for(ServerLevel level : server.getAllLevels()) {
			BlueMapWorld world = now.getWorld(level).orElse(null);
			if(world == null)
				continue;
			MarkerSet repeaters = on ? repeaters(level) : null;
			MarkerSet satellites = on && level.dimension() == Level.OVERWORLD ? satellites(server, level) : null;
			for(BlueMapMap map : world.getMaps()) {
				put(map, REPEATERS, repeaters);
				put(map, SATELLITES, satellites);
			}
		}
	}

	private static void put(BlueMapMap map, String id, MarkerSet set) {
		if(set == null || set.getMarkers().isEmpty())
			map.getMarkerSets().remove(id);
		else
			map.getMarkerSets().put(id, set);
	}

	static int repeaterCount(ServerLevel level) {
		return repeaters(level).getMarkers().size();
	}

	/** {@code text} safe inside the map's HTML: callsigns and satellite names are typed by players. */
	static String html(String text) {
		StringBuilder out = new StringBuilder(text.length());
		for(char c : text.toCharArray()) {
			switch(c) {
				case '&' -> out.append("&amp;");
				case '<' -> out.append("&lt;");
				case '>' -> out.append("&gt;");
				case '"' -> out.append("&quot;");
				case '\'' -> out.append("&#39;");
				default -> out.append(c < 0x20 ? ' ' : c);
			}
		}
		return out.toString();
	}

	private static String mhz(float hz) {
		return String.format(Locale.ROOT, "%.3f MHz", hz / 1.0e6D);
	}

	private static MarkerSet repeaters(ServerLevel level) {
		MarkerSet set = MarkerSet.builder().label("Repeaters (RadioCraft)").toggleable(true).defaultHidden(false).build();
		int i = 0;
		for(RepeaterRegistry.Info info : RepeaterRegistry.all()) {
			if(info.dimension() != level.dimension())
				continue;
			String name = html(info.callsign().isEmpty() ? (info.commercial() ? "Commercial repeater" : "Repeater") : info.callsign());
			String detail = "<b>" + name + "</b><br>Out " + mhz(info.outputHz()) + ", in " + mhz(info.inputHz())
					+ (info.accessTone() > 0 ? String.format(Locale.ROOT, "<br>Tone %.1f Hz", info.accessTone()) : "<br>No tone");
			set.getMarkers().put("repeater_" + i++, POIMarker.builder().label(name + " " + mhz(info.outputHz())).detail(detail)
					.position(info.pos().getX() + 0.5D, info.pos().getY() + 1.0D, info.pos().getZ() + 0.5D).build());
		}
		return set;
	}

	private static MarkerSet satellites(MinecraftServer server, ServerLevel level) {
		MarkerSet set = MarkerSet.builder().label("Satellites (RadioCraft)").toggleable(true).defaultHidden(true).build();
		long now = level.getGameTime();
		int y = level.getSeaLevel();
		for(Satellite satellite : Satellites.of(server).all()) {
			if(!satellite.isOn() || satellite.decommissioned())
				continue;
			SatelliteOrbit.Look under = satellite.look(0.0D, 0.0D, now);
			double x = under.subX(), z = under.subZ();
			String label = html(satellite.name) + " (down " + mhz(satellite.downlinkHz) + ", up " + mhz(satellite.uplinkHz) + ")";
			set.getMarkers().put(satellite.name + "_area", ShapeMarker.builder().label(label)
					.shape(Shape.createCircle(x, z, SatelliteOrbit.COVERAGE, 64), y)
					.lineColor(new Color(80, 160, 255, 0.8F)).fillColor(new Color(80, 160, 255, 0.08F))
					.depthTestEnabled(false).centerPosition().build());
			set.getMarkers().put(satellite.name, POIMarker.builder().label(label).position(x, y, z).build());
		}
		return set;
	}
}
