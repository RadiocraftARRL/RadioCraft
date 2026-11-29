package com.arrl.radiocraft.compat.cctweaked;

import com.arrl.radiocraft.common.be_networks.network_objects.RadioNetworkObject;
import com.arrl.radiocraft.common.blockentities.radio.RadioBlockEntity;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.lua.LuaFunction;
import dan200.computercraft.api.peripheral.IPeripheral;
import org.jetbrains.annotations.Nullable;

/**
 * A radio as a CC: Tweaked peripheral ({@code radiocraft_radio}). Everything runs on the server thread. Frequencies are
 * in Hz, as on the radio's display; the squelch and the S-meter are 0 to 1 as on its knob and meter.
 */
public class RadioPeripheral implements IPeripheral {

	/** Ticks a received signal still reads on the meter. */
	private static final int SIGNAL_HOLD_TICKS = 10;

	private final RadioBlockEntity radio;

	RadioPeripheral(RadioBlockEntity radio) {
		this.radio = radio;
	}

	@Override
	public String getType() {
		return "radiocraft_radio";
	}

	@Override
	public @Nullable Object getTarget() {
		return radio;
	}

	@Override
	public boolean equals(@Nullable IPeripheral other) {
		return other instanceof RadioPeripheral that && that.radio == radio;
	}

	private void check() throws LuaException {
		if(!CcCompat.active())
			throw new LuaException("RadioCraft's CC: Tweaked integration is switched off on this server");
		if(radio.isRemoved() || radio.getLevel() == null)
			throw new LuaException("the radio is gone");
	}

	/** The frequency it is tuned to, Hz. */
	@LuaFunction(mainThread = true)
	public final double getFrequency() throws LuaException {
		check();
		return radio.getFrequency();
	}

	/** Tunes it as its keypad would (onto its step, inside what it tunes). False, and nothing changes, if it cannot. */
	@LuaFunction(mainThread = true)
	public final boolean setFrequency(double hz) throws LuaException {
		check();
		return radio.tuneTo((float)hz);
	}

	/** True if it is switched on and has the power to run. */
	@LuaFunction(mainThread = true)
	public final boolean isOn() throws LuaException {
		check();
		return radio.isPowered();
	}

	/** Switches it on or off, as its power switch does (on, it still needs power to run). */
	@LuaFunction(mainThread = true)
	public final void setOn(boolean on) throws LuaException {
		check();
		if(radio.getNetworkObject(radio.getLevel(), radio.getBlockPos()) instanceof RadioNetworkObject network && network.wantsOn != on)
			radio.toggle();
	}

	/** What its S-meter reads now, 0 to 1 (0 with nothing heard lately). */
	@LuaFunction(mainThread = true)
	public final double getSignal() throws LuaException {
		check();
		long last = radio.getLastSignalGameTime();
		return last >= 0 && radio.getLevel().getGameTime() - last <= SIGNAL_HOLD_TICKS ? radio.getLastSignalStrength() : 0.0D;
	}

	/** Ticks since it last heard a signal, or -1 if never. */
	@LuaFunction(mainThread = true)
	public final double getTicksSinceSignal() throws LuaException {
		check();
		long last = radio.getLastSignalGameTime();
		return last < 0 ? -1 : radio.getLevel().getGameTime() - last;
	}

	@LuaFunction(mainThread = true)
	public final double getSquelch() throws LuaException {
		check();
		return radio.getSquelchLevel();
	}

	/** Sets the squelch knob, 0 (open) to 1. */
	@LuaFunction(mainThread = true)
	public final void setSquelch(double level) throws LuaException {
		check();
		radio.setSquelch((float)level);
	}
}
