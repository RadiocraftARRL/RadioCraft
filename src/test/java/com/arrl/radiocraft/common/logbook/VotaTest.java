package com.arrl.radiocraft.common.logbook;

import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Villages on the Air (2026-11-21): the references, and what counts as inside a village. */
class VotaTest {

	@Test
	void referencesAreNumberedFourDigits() {
		assertEquals("VOTA-0042", Vota.ref(42));
		assertEquals("VOTA-12345", Vota.ref(12345));
		assertEquals(42, Vota.number("VOTA-0042"));
		assertEquals(42, Vota.number("vota-0042"));
		assertEquals(-1, Vota.number("POTA-0042"));
		assertEquals(-1, Vota.number("VOTA-"));
		assertEquals(-1, Vota.number(null));
	}

	@Test
	void aShackJustOutsideTheVillageIsInIt() {
		BoundingBox village = new BoundingBox(0, 60, 0, 100, 80, 100);
		assertTrue(Vota.inside(village, 50, 50));
		assertTrue(Vota.inside(village, -Vota.MARGIN, 100 + Vota.MARGIN));
		assertFalse(Vota.inside(village, -Vota.MARGIN - 1, 50));
	}
}
