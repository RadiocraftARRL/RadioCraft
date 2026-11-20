package com.arrl.radiocraft.common.radio;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** NVIS (2026-11-20): a low wire sends it up best, a high one or one on the ground less; it covers out to its range. */
class NvisTest {

	@Test
	void aLowWireIsBestAndAHighOneWorst() {
		double eighty = 80.0D;
		assertEquals(1.0D, Nvis.wireShare(16.0D, eighty), 1.0E-9); // 0.2 wavelength: ideal.
		assertEquals(Nvis.GROUND_SHARE, Nvis.wireShare(0.5D, eighty), 1.0E-9);
		assertEquals(Nvis.HIGH_SHARE, Nvis.wireShare(60.0D, eighty), 1.0E-9);
		assertTrue(Nvis.wireShare(32.0D, eighty) < 1.0D && Nvis.wireShare(32.0D, eighty) > Nvis.HIGH_SHARE);
		assertEquals(1.0D, Nvis.wireShare(Double.NaN, eighty), 1.0E-9);
		// The same 16 blocks is too high for 40m's NVIS.
		assertTrue(Nvis.wireShare(16.0D, 42.0D) < 1.0D);
	}

	@Test
	void coversOutToItsRange() {
		assertEquals(1.0D, Nvis.coverage(0.0D, 600.0D), 1.0E-9);
		assertEquals(1.0D, Nvis.coverage(450.0D, 600.0D), 1.0E-9);
		assertEquals(0.5D, Nvis.coverage(525.0D, 600.0D), 1.0E-9);
		assertEquals(0.0D, Nvis.coverage(600.0D, 600.0D), 1.0E-9);
	}

	@Test
	void onlyWhileTheSkyReturnsItStraightDown() {
		Band forty = new Band("40m", 650, 100, 2000, 2000, 7000, 7_000_000, 7_300_000);
		Band eighty = new Band("80m", 800, 100, 1000, 100, 4000, 3_500_000, 4_000_000);
		assertTrue(Nvis.opens(forty.minSkipDay(), 200.0D));
		assertFalse(Nvis.opens(forty.minSkipNight(), 200.0D)); // 40m at night skips long: no NVIS, as in real life.
		assertTrue(Nvis.opens(eighty.minSkipNight(), 200.0D));
	}
}
