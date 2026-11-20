package com.arrl.radiocraft.common.radio.terrain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RockLossTest {

	@Test
	void shallowCostsNothingThenGrowsToTheCap() {
		assertEquals(0.0D, RockLoss.depthDb(12.0D, 12.0D, 3.0D, 60.0D));
		assertEquals(3.0D, RockLoss.depthDb(16.0D, 12.0D, 3.0D, 60.0D), 1.0E-9);
		assertEquals(30.0D, RockLoss.depthDb(52.0D, 12.0D, 3.0D, 60.0D), 1.0E-9);
		assertEquals(60.0D, RockLoss.depthDb(500.0D, 12.0D, 3.0D, 60.0D), 1.0E-9);
		assertEquals(0.0D, RockLoss.depthDb(-40.0D, 12.0D, 3.0D, 60.0D)); // On a mountain.
	}

	@Test
	void bothEndsAddUpUnlessInTheSameCave() {
		assertEquals(33.0D, RockLoss.pathDb(52.0D, 16.0D, 300.0D, 12.0D, 3.0D, 60.0D, 24.0D), 1.0E-9);
		assertEquals(0.0D, RockLoss.pathDb(52.0D, 16.0D, 20.0D, 12.0D, 3.0D, 60.0D, 24.0D));
		// One end on the surface: the other's depth counts however near.
		assertEquals(30.0D, RockLoss.pathDb(52.0D, 0.0D, 20.0D, 12.0D, 3.0D, 60.0D, 24.0D), 1.0E-9);
	}

	@Test
	void netherFadesToNothingAtItsRange() {
		assertEquals(1.0D, RockLoss.netherFactor(0.0D, 64.0D));
		assertEquals(0.5D, RockLoss.netherFactor(32.0D, 64.0D), 1.0E-9);
		assertEquals(0.0D, RockLoss.netherFactor(100.0D, 64.0D));
	}
}
