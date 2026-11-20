package com.arrl.radiocraft.common.radio.feeder;

import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FeederMathTest {

	@Test
	void couplesFullyNearTheCableAndFadesToTheRange() {
		assertEquals(FeederMath.COUPLING_MAX, FeederMath.coupling(0.0D, 12.0D, true), 1.0E-9);
		assertEquals(FeederMath.COUPLING_MAX, FeederMath.coupling(3.0D, 12.0D, true), 1.0E-9);
		assertEquals(FeederMath.COUPLING_MAX / 2.0D, FeederMath.coupling(7.5D, 12.0D, true), 1.0E-9);
		assertEquals(0.0D, FeederMath.coupling(12.0D, 12.0D, true));
		assertEquals(0.0D, FeederMath.coupling(20.0D, 12.0D, true));
	}

	@Test
	void aroundACornerOnlyCloseAndWeakly() {
		assertEquals(FeederMath.COUPLING_MAX * FeederMath.CORNER_SHARE, FeederMath.coupling(2.0D, 12.0D, false), 1.0E-9);
		assertTrue(FeederMath.coupling(6.0D, 12.0D, false) > 0.0D);
		assertEquals(0.0D, FeederMath.coupling(6.5D, 12.0D, false));
	}

	@Test
	void losesThreeTimesPlainCoaxOnVhf() {
		// Plain coax on VHF: 2 dB per 100 blocks; the feeder at scale 3 loses 6 dB over 100 blocks.
		assertEquals(Math.pow(10.0D, -0.6D), FeederMath.alongFactor(100, 146_000_000.0D, 1.0D, 3.0D), 1.0E-9);
		assertEquals(1.0D, FeederMath.alongFactor(0, 146_000_000.0D, 1.0D, 3.0D), 1.0E-9);
	}

	@Test
	void stepsMatchBlockPosUnpacking() {
		BlockPos a = new BlockPos(-1234, -60, 98765), b = new BlockPos(17, 250, -3);
		assertEquals(a.distManhattan(b), FeederMath.steps(a.asLong(), b.asLong()));
		assertEquals(a.getX(), FeederMath.x(a.asLong()));
		assertEquals(a.getY(), FeederMath.y(a.asLong()));
		assertEquals(a.getZ(), FeederMath.z(a.asLong()));
	}

	@Test
	void decibelsToShare() {
		assertEquals(1.0D, FeederMath.dbFactor(0.0D));
		assertEquals(0.1D, FeederMath.dbFactor(10.0D), 1.0E-12);
	}
}
