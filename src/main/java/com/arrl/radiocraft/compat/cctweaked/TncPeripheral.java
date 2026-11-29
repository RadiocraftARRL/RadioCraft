package com.arrl.radiocraft.compat.cctweaked;

import com.arrl.radiocraft.common.blockentities.HeadlessTncBlockEntity;
import com.arrl.radiocraft.common.radio.data.TncPacket;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.lua.LuaFunction;
import dan200.computercraft.api.peripheral.AttachedComputerSet;
import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.api.peripheral.IPeripheral;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.function.Consumer;

/**
 * A Headless APRS TNC as a CC: Tweaked peripheral ({@code radiocraft_tnc}). It sends through the radio it is on, as its
 * own beacons do, and each packet it decodes reaches every attached computer as the event
 * {@code aprs_packet, side, kind, from, to, text} (kind in lower case: "message", "beacon", "ack"...).
 */
public class TncPeripheral implements IPeripheral {

	private final HeadlessTncBlockEntity tnc;
	private final AttachedComputerSet computers = new AttachedComputerSet();
	private final Consumer<TncPacket> listener = this::heard;

	TncPeripheral(HeadlessTncBlockEntity tnc) {
		this.tnc = tnc;
	}

	@Override
	public String getType() {
		return "radiocraft_tnc";
	}

	@Override
	public @Nullable Object getTarget() {
		return tnc;
	}

	@Override
	public boolean equals(@Nullable IPeripheral other) {
		return other instanceof TncPeripheral that && that.tnc == tnc;
	}

	@Override
	public void attach(IComputerAccess computer) {
		computers.add(computer);
		tnc.packetListeners.add(listener);
	}

	@Override
	public void detach(IComputerAccess computer) {
		computers.remove(computer);
		if(!computers.hasComputers())
			tnc.packetListeners.remove(listener);
	}

	/** Each packet the TNC decodes, to every attached computer. */
	void heard(TncPacket packet) {
		if(!CcCompat.active())
			return;
		String text = packet.kind() == TncPacket.Kind.MESSAGE ? packet.messageBody() : packet.text();
		String kind = packet.kind().name().toLowerCase(Locale.ROOT);
		computers.forEach(computer -> computer.queueEvent("aprs_packet", computer.getAttachmentName(), kind, packet.from(), packet.to(),
				text == null ? "" : text));
	}

	private void check() throws LuaException {
		if(!CcCompat.active())
			throw new LuaException("RadioCraft's CC: Tweaked integration is switched off on this server");
		if(tnc.isRemoved() || tnc.getLevel() == null)
			throw new LuaException("the TNC is gone");
	}

	/** Its callsign with the SSID ("" if it has none yet). */
	@LuaFunction(mainThread = true)
	public final String getCallsign() throws LuaException {
		check();
		String call = tnc.getCallsign();
		return call == null ? "" : call;
	}

	@LuaFunction(mainThread = true)
	public final boolean isOn() throws LuaException {
		check();
		return tnc.isOn();
	}

	@LuaFunction(mainThread = true)
	public final void setOn(boolean on) throws LuaException {
		check();
		tnc.setOn(on);
	}

	/** Sends an APRS message to {@code to}. False with no callsign, the TNC off, or no radio on to send it. */
	@LuaFunction(mainThread = true)
	public final boolean sendMessage(String to, String text) throws LuaException {
		check();
		String from = tnc.getCallsign();
		if(from == null || from.isEmpty() || to == null || to.isBlank())
			return false;
		long id = tnc.getLevel().getRandom().nextLong();
		return tnc.transmit(TncPacket.message(id, from, to.trim().toUpperCase(Locale.ROOT), text == null ? "" : text));
	}

	/** Sends its beacon now (its position, with the nearest weather station's weather when there is one). */
	@LuaFunction(mainThread = true)
	public final boolean beacon() throws LuaException {
		check();
		return tnc.beacon();
	}
}
