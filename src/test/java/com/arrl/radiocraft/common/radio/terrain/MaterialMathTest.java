package com.arrl.radiocraft.common.radio.terrain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** RF through blocks (2026-11-20): the ray march, the band scale and the easiest way out of a station's surroundings. */
class MaterialMathTest {

	private static final double ROCK = 4.0D;

	/** A wall of 4 dB blocks at x 3 to 5 (three thick), everything else clear. */
	private static final MaterialMath.Blocks WALL = (x, y, z) -> x >= 3 && x <= 5 ? ROCK : 0.0D;

	@Test
	void marchAddsTheLengthInsideEachBlock() {
		double[] out = new double[2];
		MaterialMath.march(WALL, 0.5D, 0.5D, 0.5D, 1.0D, 0.0D, 0.0D, 10.0D, Long.MIN_VALUE, out);
		assertEquals(3 * ROCK, out[0], 1.0E-9);
		assertEquals(0.0D, out[1], 1.0E-9);
		MaterialMath.march(WALL, 0.5D, 0.5D, 0.5D, -1.0D, 0.0D, 0.0D, 10.0D, Long.MIN_VALUE, out);
		assertEquals(0.0D, out[0], 1.0E-9); // Away from the wall.
		MaterialMath.march(WALL, 0.5D, 0.5D, 0.5D, 1.0D, 0.0D, 0.0D, 3.0D, Long.MIN_VALUE, out);
		assertEquals(0.5D * ROCK, out[0], 1.0E-9); // Stops half way into the first wall block.
	}

	@Test
	void marchSkipsItsOwnBlockAndTheIgnoredOne() {
		double[] out = new double[2];
		MaterialMath.march(WALL, 3.5D, 0.5D, 0.5D, 1.0D, 0.0D, 0.0D, 10.0D, Long.MIN_VALUE, out);
		assertEquals(2 * ROCK, out[0], 1.0E-9);
		MaterialMath.march(WALL, 0.5D, 0.5D, 0.5D, 1.0D, 0.0D, 0.0D, 10.0D, MaterialMath.packed(4, 0, 0), out);
		assertEquals(2 * ROCK, out[0], 1.0E-9);
	}

	@Test
	void marchStopsWhereTheWorldIsNotLoaded() {
		double[] out = new double[2];
		MaterialMath.march((x, y, z) -> x >= 4 ? Double.NaN : ROCK, 0.5D, 0.5D, 0.5D, 1.0D, 0.0D, 0.0D, 10.0D, Long.MIN_VALUE, out);
		assertEquals(3 * ROCK, out[0], 1.0E-9);
	}

	@Test
	void lowerBandsLoseLess() {
		assertEquals(1.0D, MaterialMath.bandScale(MaterialMath.REFERENCE_HZ), 1.0E-9);
		assertEquals(Math.sqrt(7.0e6D / MaterialMath.REFERENCE_HZ), MaterialMath.bandScale(7.0e6D), 1.0E-9);
		assertEquals(0.15D, MaterialMath.bandScale(1.8e6D), 1.0E-9);
		assertEquals(1.5D, MaterialMath.bandScale(2.4e9D), 1.0E-9);
	}

	@Test
	void theSignalTakesTheEasiestWayOut() {
		float[] soft = new float[MaterialMath.RAYS], metal = new float[MaterialMath.RAYS];
		java.util.Arrays.fill(soft, 60.0F); // A cave: rock every way...
		int up = MaterialMath.RAYS - 2;
		soft[up] = 0.0F; // ...but a shaft straight up.
		// Towards a station on the level, 90 degrees from the shaft: the first 15 degrees free, then five at 3 dB.
		assertEquals(15.0D, MaterialMath.endLossDb(soft, metal, 1.0D, 0.0D, 0.0D, 1.0D, 3.0D, 60.0D), 1.0E-6);
		assertEquals(0.0D, MaterialMath.endLossDb(soft, metal, 0.0D, 1.0D, 0.0D, 1.0D, 3.0D, 60.0D), 1.0E-6);
		// 40m bends more easily and loses less through the rock.
		double scale = MaterialMath.bandScale(7.0e6D);
		assertEquals(15.0D * scale, MaterialMath.endLossDb(soft, metal, 1.0D, 0.0D, 0.0D, scale, 3.0D, 60.0D), 1.0E-6);
		soft[up] = 60.0F; // Sealed in: the most one end costs.
		assertEquals(60.0D, MaterialMath.endLossDb(soft, metal, 1.0D, 0.0D, 0.0D, 1.0D, 3.0D, 60.0D), 1.0E-6);
	}

	@Test
	void openAirCostsNothingInAnyDirection() {
		float[] soft = new float[MaterialMath.RAYS], metal = new float[MaterialMath.RAYS];
		for(double az = 0.0D; az < 360.0D; az += 7.0D)
			for(double el = -89.0D; el < 90.0D; el += 11.0D) {
				double a = Math.toRadians(az), e = Math.toRadians(el);
				assertEquals(0.0D, MaterialMath.endLossDb(soft, metal, Math.cos(e) * Math.sin(a), Math.sin(e), Math.cos(e) * Math.cos(a), 1.0D, 3.0D, 60.0D), 1.0E-9);
			}
	}

	@Test
	void metalCountsApart() {
		double[] out = new double[2];
		MaterialMath.march((x, y, z) -> x == 2 ? -25.0D : 0.0D, 0.5D, 0.5D, 0.5D, 1.0D, 0.0D, 0.0D, 10.0D, Long.MIN_VALUE, out);
		assertEquals(0.0D, out[0], 1.0E-9);
		assertEquals(25.0D, out[1], 1.0E-9);
	}

	@Test
	void metalStopsEveryBand() {
		float[] soft = new float[MaterialMath.RAYS], metal = new float[MaterialMath.RAYS];
		java.util.Arrays.fill(metal, 50.0F);
		double hf = MaterialMath.endLossDb(soft, metal, 1.0D, 0.0D, 0.0D, MaterialMath.bandScale(3.5e6D), 3.0D, 60.0D);
		assertTrue(hf >= 50.0D, "80m through a metal box lost only " + hf);
	}
}
