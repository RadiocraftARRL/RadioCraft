package com.arrl.radiocraft.gametest;

import com.arrl.radiocraft.RadiocraftServerConfig;
import com.arrl.radiocraft.common.be_networks.network_objects.RadioNetworkObject;
import com.arrl.radiocraft.common.blockentities.HeadlessTncBlockEntity;
import com.arrl.radiocraft.common.blockentities.radio.RadioBlockEntity;
import com.arrl.radiocraft.common.init.RadiocraftBlocks;
import com.arrl.radiocraft.compat.cctweaked.RadioPeripheral;
import com.arrl.radiocraft.compat.cctweaked.TncPeripheral;
import dan200.computercraft.api.filesystem.Mount;
import dan200.computercraft.api.filesystem.WritableMount;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.api.peripheral.IPeripheral;
import dan200.computercraft.api.peripheral.PeripheralCapability;
import dan200.computercraft.api.peripheral.WorkMonitor;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** The parts of {@link IntegrationGameTests} that use CC: Tweaked's classes: only loaded with it installed. */
final class CcTestSupport {

	private static final BlockPos RADIO_A = new BlockPos(3, 2, 6), TNC_A = RADIO_A.north();
	private static final BlockPos RADIO_B = new BlockPos(7, 2, 6), TNC_B = RADIO_B.north();

	private CcTestSupport() {
	}

	private static IPeripheral peripheral(GameTestHelper helper, BlockPos pos) {
		return helper.getLevel().getCapability(PeripheralCapability.get(), helper.absolutePos(pos), null);
	}

	private static void radio(GameTestHelper helper, BlockPos pos, int kHz) {
		helper.setBlock(pos, RadiocraftBlocks.VHF_BASE_STATION.get());
		GameTestUtil.blockEntity(helper, pos, RadioBlockEntity.class).setFrequency(kHz * 1000.0F);
	}

	private static void powerOn(GameTestHelper helper, BlockPos pos) {
		if(!GameTestUtil.networkObject(helper, pos, RadioNetworkObject.class).isPowered)
			GameTestUtil.blockEntity(helper, pos, RadioBlockEntity.class).toggle();
	}

	private static void tnc(GameTestHelper helper, BlockPos pos, String callsign) {
		helper.setBlock(pos, RadiocraftBlocks.HEADLESS_TNC.get());
		HeadlessTncBlockEntity tnc = GameTestUtil.blockEntity(helper, pos, HeadlessTncBlockEntity.class);
		tnc.setCallsign(callsign, "gametest");
		tnc.setBeaconEnabled(false);
	}

	static void radioTunes(GameTestHelper helper) {
		radio(helper, RADIO_A, 146_520);
		helper.startSequence().thenExecute(() -> {
			try {
				helper.assertTrue(peripheral(helper, RADIO_A) instanceof RadioPeripheral, "the radio is no peripheral: " + peripheral(helper, RADIO_A));
				RadioPeripheral radio = (RadioPeripheral)peripheral(helper, RADIO_A);
				helper.assertTrue(radio.getType().equals("radiocraft_radio"), "type " + radio.getType());
				helper.assertTrue(radio.setFrequency(146_940_000.0D) && Math.abs(radio.getFrequency() - 146_940_000.0D) < 1.0D,
						"did not tune to 146.94: " + radio.getFrequency());
				helper.assertFalse(radio.setFrequency(7_074_000.0D), "a VHF radio tuned to 40m");
				radio.setOn(true);
				helper.assertTrue(GameTestUtil.networkObject(helper, RADIO_A, RadioNetworkObject.class).wantsOn, "setOn(true) did not switch it on");
				radio.setSquelch(0.4D);
				helper.assertTrue(Math.abs(radio.getSquelch() - 0.4D) < 0.001D, "squelch " + radio.getSquelch());
				boolean saved = RadiocraftServerConfig.INTEGRATION_CC_TWEAKED.get();
				try {
					RadiocraftServerConfig.INTEGRATION_CC_TWEAKED.set(false);
					helper.assertTrue(peripheral(helper, RADIO_A) == null, "switched off, the radio is still a peripheral");
				}
				finally {
					RadiocraftServerConfig.INTEGRATION_CC_TWEAKED.set(saved);
				}
			}
			catch(LuaException e) {
				helper.fail("Lua error: " + e.getMessage());
			}
		}).thenSucceed();
	}

	static void tncMessages(GameTestHelper helper) {
		radio(helper, RADIO_A, 144_390);
		radio(helper, RADIO_B, 144_390);
		tnc(helper, TNC_A, "W1CCA");
		tnc(helper, TNC_B, "W1CCB");
		FakeComputer computer = new FakeComputer();
		boolean[] sent = { false };
		helper.startSequence()
				.thenExecute(() -> {
					powerOn(helper, RADIO_A);
					powerOn(helper, RADIO_B);
				})
				.thenIdle(5)
				.thenExecute(() -> {
					try {
						helper.assertTrue(peripheral(helper, TNC_B) instanceof TncPeripheral, "the TNC is no peripheral");
						peripheral(helper, TNC_B).attach(computer);
						TncPeripheral a = (TncPeripheral)peripheral(helper, TNC_A);
						helper.assertTrue(a.getCallsign().equals("W1CCA"), "callsign " + a.getCallsign());
						sent[0] = a.sendMessage("w1ccb", "hello from lua");
						helper.assertTrue(sent[0], "the message was not sent");
					}
					catch(LuaException e) {
						helper.fail("Lua error: " + e.getMessage());
					}
				})
				.thenWaitUntil(() -> helper.assertTrue(computer.events.stream().anyMatch(e -> e[0].equals("aprs_packet") && e[2].equals("message")
						&& e[3].equals("W1CCA") && e[4].equals("W1CCB") && String.valueOf(e[5]).contains("hello from lua")), "no aprs_packet event: " + describe(computer.events)))
				.thenExecute(() -> {
					peripheral(helper, TNC_B).detach(computer);
					helper.assertTrue(GameTestUtil.blockEntity(helper, TNC_B, HeadlessTncBlockEntity.class).packetListeners.isEmpty(), "the listener stayed after detaching");
				})
				.thenSucceed();
	}

	private static String describe(List<Object[]> events) {
		return events.stream().map(java.util.Arrays::toString).toList().toString();
	}

	/** A computer that only records the events queued to it. */
	private static final class FakeComputer implements IComputerAccess {
		final List<Object[]> events = new ArrayList<>();

		@Override
		public String mount(String desiredLocation, Mount mount, String driveName) {
			return null;
		}

		@Override
		public String mountWritable(String desiredLocation, WritableMount mount, String driveName) {
			return null;
		}

		@Override
		public void unmount(String location) {
		}

		@Override
		public int getID() {
			return 1;
		}

		@Override
		public void queueEvent(String event, Object... arguments) {
			Object[] all = new Object[arguments.length + 1];
			all[0] = event;
			System.arraycopy(arguments, 0, all, 1, arguments.length);
			events.add(all);
		}

		@Override
		public String getAttachmentName() {
			return "top";
		}

		@Override
		public Map<String, IPeripheral> getAvailablePeripherals() {
			return Map.of();
		}

		@Override
		public IPeripheral getAvailablePeripheral(String name) {
			return null;
		}

		@Override
		public WorkMonitor getMainThreadMonitor() {
			return null;
		}
	}
}
