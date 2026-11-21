package com.arrl.radiocraft.common.radio.antenna;

import com.arrl.radiocraft.api.antenna.IAntenna;
import com.arrl.radiocraft.api.antenna.IAntennaType;
import com.arrl.radiocraft.api.capabilities.IBENetworks;
import com.arrl.radiocraft.common.be_networks.network_objects.AntennaNetworkObject;
import com.arrl.radiocraft.common.radio.Band;
import com.arrl.radiocraft.common.radio.BandUtils;
import com.arrl.radiocraft.common.radio.SWRHelper;
import com.arrl.radiocraft.common.radio.antenna.data.AntennaData;
import com.arrl.radiocraft.common.radio.data.TncPacket;
import com.arrl.radiocraft.common.radio.morse.CWBuffer;
import de.maxhenkel.voicechat.api.ServerLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.util.INBTSerializable;
import org.jetbrains.annotations.UnknownNullability;

import java.util.*;
import java.util.concurrent.atomic.AtomicReference;

/**
 * {@link StaticAntenna} represents an Antenna which never moves, meaning the receiving and sending values can always be
 * cached.
 *
 * @param <T> The type of antenna data this antenna uses
 */
public class StaticAntenna<T extends AntennaData> implements IAntenna, INBTSerializable<CompoundTag> {

	public final IAntennaType<T> type;
	public final T data;
	public final AtomicReference<AntennaPos> pos = new AtomicReference<>();
	public final Level level;

	private AntennaNetwork network = null;

	//Disabled due to numerous bugs regarding the complete lack of cache invalidation
//	private final Map<BlockPos, Double> ssbSendCache = new HashMap<>();
//	private final Map<BlockPos, Double> ssbReceiveCache = new HashMap<>();
//
//	private final Map<BlockPos, Double> cwSendCache = new HashMap<>();
//	private final Map<BlockPos, Double> cwReceiveCache = new HashMap<>();

	public StaticAntenna(IAntennaType<T> type, BlockPos pos, Level level, T data) {
		this.type = type;
		this.data = data;
		this.pos.set(new AntennaPos(pos, level));
		this.level = level;
	}

	public StaticAntenna(IAntennaType<T> type, BlockPos pos, Level level) {
		this.type = type;
		this.data = type.getDefaultData();
		this.pos.set(new AntennaPos(pos, level));
		this.level = level;
	}

	@Override
	public void transmitAudioPacket(ServerLevel level, short[] rawAudio, Band band, float frequencyHertz, UUID sourcePlayer) {
		transmitAudioPacket(level, rawAudio, band, frequencyHertz, sourcePlayer, 0.0F);
	}

	@Override
	public void transmitAudioPacket(ServerLevel level, short[] rawAudio, Band band, float frequencyHertz, UUID sourcePlayer, float ctcssTone) {
		transmitAudioPacket(level, rawAudio, band, frequencyHertz, sourcePlayer, ctcssTone, 1.0F);
	}

	@Override
	public void transmitAudioPacket(ServerLevel level, short[] rawAudio, Band band, float frequencyHertz, UUID sourcePlayer, float ctcssTone, float power) {
		com.arrl.radiocraft.common.radio.TransmitterLog.record(this, pos.get(), band, frequencyHertz); // On the air: direction finders can hear it.
		if(network != null) {
			Set<IAntenna> antennas = snapshot(network.allAntennas()); // Players and chunks come and go on the server thread meanwhile.
			double matchEfficiency = getMatchEfficiency(frequencyHertz);

			for(IAntenna antenna : antennas) {
				if(antenna != this) {
					AntennaPos destination = antenna.getAntennaPos();
					// Out of this world or out of reach: skipped before the frame is copied for it (50 frames a second, every antenna).
					if(destination == null || destination.level() != pos.get().level() || BandUtils.outOfReach(band, pos.get().level(), pos.get().world(), destination.world())) continue;
					if(com.arrl.radiocraft.common.radio.feeder.LeakyFeeders.skipRelayTo(antenna)) continue; // A passive feeder sending a handheld out: its run hears it along the cable.

					AntennaVoicePacket packet = new AntennaVoicePacket(level, rawAudio, band, frequencyHertz, 1.0F, this, sourcePlayer, ctcssTone).shareAudio();
					packet.setDestination(antenna);

//					if(ssbSendCache.containsKey(antenna.getBlockPos())) // Recalculate if value wasn't already present.
//						packet.setStrength(ssbSendCache.get(destination));
//					else {
					packet.setStrength((float)Math.min(1.0D, type.getTransmitEfficiency(packet, data, destination.position(), false) * matchEfficiency * power));
//						ssbSendCache.put(destination, packet.getStrength());
//					}
					// A handheld by radiating coax on this antenna's coax hears at least what comes along the cable (2026-11-20).
					packet.setStrength(com.arrl.radiocraft.common.radio.feeder.LeakyFeeders.toward(this, antenna, band, frequencyHertz, Math.min(1.0D, matchEfficiency * power), packet.getStrength()));

					antenna.receiveAudioPacket(packet);
				}
			}
		}
	}

	@Override
	public void receiveAudioPacket(AntennaVoicePacket packet) {
		AntennaNetworkObject obj = getNetworkObj();
		if(obj != null) {
//			BlockPos source = packet.getSource().getBlockPos();
//			if(ssbReceiveCache.containsKey(source))
//				packet.setStrength(packet.getStrength() * ssbReceiveCache.get(source));
//			else {
				packet.setStrength(type.getReceiveEfficiency(packet, data, pos.get().position()));
//				ssbReceiveCache.put(source, packet.getStrength());
//			}
			// From a handheld by radiating coax on this coax: at least what comes along the cable; a passive feeder passes it on (2026-11-20).
			packet.setStrength(com.arrl.radiocraft.common.radio.feeder.LeakyFeeders.from(packet.getSource(), this, packet.getBand(), packet.getFrequency(), packet.getStrength()));
			com.arrl.radiocraft.common.radio.feeder.LeakyFeeders.relay(this, packet);

			if(packet.getStrength() > 0.0D) // Nothing arrives out of range: do not tell the radio it heard something.
				obj.receiveAudioPacket(packet);
		}
	}

	@Override
	public void transmitCWPacket(net.minecraft.server.level.ServerLevel level, Collection<CWBuffer> buffers, Band band, float frequencyHertz) {
		com.arrl.radiocraft.common.radio.TransmitterLog.record(this, pos.get(), band, frequencyHertz); // On the air: direction finders can hear it.
		if(network != null) {
			Set<IAntenna> antennas = snapshot(network.allAntennas()); // Players and chunks come and go on the server thread meanwhile.
			double matchEfficiency = getMatchEfficiency(frequencyHertz);
			for(IAntenna antenna : antennas) {
				if(antenna != this) {
					AntennaCWPacket packet = new AntennaCWPacket(level, buffers, band, frequencyHertz, 1.0F, this);
					packet.setDestination(antenna);

					// Calculate the strength this packet should be sent at.
					AntennaPos destination = antenna.getAntennaPos();

					if(destination == null || destination.level() != pos.get().level() || BandUtils.outOfReach(band, pos.get().level(), pos.get().world(), destination.world())) continue;

//					if(cwSendCache.containsKey(destination))
//						packet.setStrength(cwSendCache.get(destination));
//					else {
					// Same mismatch loss as voice: a badly matched antenna radiates less of the key-down power too.
					packet.setStrength(Math.min(1.0D, type.getTransmitEfficiency(packet, data, destination.position(), true) * matchEfficiency)); // An amplifier can push it past full scale.
//						cwSendCache.put(destination, packet.getStrength());
//					}

					antenna.receiveCWPacket(packet);
				}
			}
		}
	}

	@Override
	public void receiveCWPacket(AntennaCWPacket packet) {
		AntennaNetworkObject obj = getNetworkObj();

		if(obj != null) {
//			BlockPos source = packet.getSource().getBlockPos();
//			if(cwReceiveCache.containsKey(source))
//				packet.setStrength(cwReceiveCache.get(source));
//			else {
				packet.setStrength(type.getReceiveEfficiency(packet, data, pos.get().position()));
//				cwReceiveCache.put(source, packet.getStrength());
//			}

			if(packet.getStrength() > 0.0D)
				obj.receiveCWPacket(packet);
		}
	}

	@Override
	public void transmitDataPacket(net.minecraft.server.level.ServerLevel level, TncPacket payload, Band band, float frequencyHertz) {
		com.arrl.radiocraft.common.radio.TransmitterLog.record(this, pos.get(), band, frequencyHertz); // On the air: direction finders can hear it.
		if(network != null) {
			double matchEfficiency = getMatchEfficiency(frequencyHertz);
			for(IAntenna antenna : snapshot(network.allAntennas())) {
				AntennaPos destination = antenna.getAntennaPos();
				if(antenna == this || destination == null || destination.level() != pos.get().level() || BandUtils.outOfReach(band, pos.get().level(), pos.get().world(), destination.world()))
					continue;
				AntennaDataPacket packet = new AntennaDataPacket(level, payload, band, frequencyHertz, 1.0D, this);
				packet.setDestination(antenna);
				packet.setStrength(Math.min(1.0D, type.getTransmitEfficiency(packet, data, destination.position(), false) * matchEfficiency)); // Same bandwidth as voice.
				packet.setStrength(com.arrl.radiocraft.common.radio.feeder.LeakyFeeders.toward(this, antenna, band, frequencyHertz, Math.min(1.0D, matchEfficiency), packet.getStrength()));
				antenna.receiveDataPacket(packet);
			}
		}
	}

	@Override
	public void receiveDataPacket(AntennaDataPacket packet) {
		AntennaNetworkObject obj = getNetworkObj();
		if(obj != null) {
			packet.setStrength(type.getReceiveEfficiency(packet, data, pos.get().position()));
			packet.setStrength(com.arrl.radiocraft.common.radio.feeder.LeakyFeeders.from(packet.getSource(), this, packet.getBand(), packet.getFrequency(), packet.getStrength()));
			if(packet.getStrength() > 0.0D)
				obj.receiveDataPacket(packet);
		}
	}

	/**
	 * The network object this antenna is on the air for, set by it ({@link AntennaNetworkObject#setAntenna}) and
	 * cleared when it lets go (2026-11-21): read on Simple Voice Chat's thread for every frame, where looking it up by
	 * position waited on the server thread.
	 */
	private volatile AntennaNetworkObject owner;

	public void setOwner(@org.jetbrains.annotations.Nullable AntennaNetworkObject owner) {
		this.owner = owner;
	}

	public AntennaNetworkObject getNetworkObj() {
		AntennaNetworkObject known = owner;
		if(known != null)
			return known;
		AntennaPos p = this.getAntennaPos();
		if(p.level().getServer() != null && !p.level().getServer().isSameThread())
			return null; // Not on any object's coax: off the server thread, no lookup (it would wait on the server thread).
		return IBENetworks.getObject(p.level(), p.position()) instanceof AntennaNetworkObject obj ? obj : null;
	}

	/**
	 * Share of the transmit power that reaches this antenna at a frequency. The network object knows whether an
	 * antenna tuner is on the coax; without one (or without a network object) it is the plain mismatch loss.
	 */
	public double getMatchEfficiency(float frequencyHertz) {
		AntennaNetworkObject obj = getNetworkObj();
		return obj != null ? obj.getTransmitFactor(frequencyHertz) : SWRHelper.getEfficiencyMultiplier(getSWR(frequencyHertz)); // With coax loss and any amplifier (2026-11-13).
	}

	@Override
	public AntennaPos getAntennaPos() {
		return pos.get();
	}

    @Override
    public IAntennaType<? extends AntennaData> getType() {
        return type;
    }

    @Override
    public AntennaData getData() {
        return data;
    }

    public void setNetwork(AntennaNetwork network) {
		if(this.network != null)
			this.network.removeAntenna(this);
		network.addAntenna(this);
		this.network = network;
	}

	public double getSWR(float frequencyHertz) {
		return type.getSWR(data, frequencyHertz);
	}

	@Override
	public @UnknownNullability CompoundTag serializeNBT(HolderLookup.Provider provider) {
		return data.serializeNBT(provider);
	}

	@Override
	public void deserializeNBT(HolderLookup.Provider provider, CompoundTag nbt) {
		data.deserializeNBT(provider, nbt);
	}

    @Override
    public Player getPlayer() {
        return null;
    }

	/** A copy of a synchronized set, taken under its lock: iterating the live set while the server thread adds to it throws. */
	private static Set<IAntenna> snapshot(Set<IAntenna> all) {
		synchronized(all) {
			return new java.util.HashSet<>(all);
		}
	}
}
