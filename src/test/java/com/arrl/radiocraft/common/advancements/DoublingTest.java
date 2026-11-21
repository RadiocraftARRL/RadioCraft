package com.arrl.radiocraft.common.advancements;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DoublingTest {

	private static final long FRAME = 20_000_000L; // 20 ms voice frames.
	private static final long RX = 11L;

	/** Talkers sending one frame each in turn, every 20 ms, for {@code nanos}; true if {@code watched} was ever heard. */
	private static boolean together(Doubling d, long start, long nanos, double strength, boolean fm, long watched, long... talkers) {
		boolean heard = false;
		for(long t = 0L; t < nanos; t += FRAME)
			for(long talker : talkers) {
				boolean h = d.heard(RX, talker, start + t, talker == watched ? strength : 0.5D, fm);
				if(talker == watched)
					heard |= h;
			}
		return heard;
	}

	@Test
	void aLoneStationIsHeardAfterHalfASecond() {
		Doubling d = new Doubling();
		assertFalse(d.heard(RX, 1L, 0L, 0.5D, false), "the first frame is not yet a contact");
		assertTrue(together(d, FRAME, Doubling.CLEAR_NANOS + FRAME, 0.5D, false, 1L, 1L), "half a second clear is heard");
	}

	@Test
	void aPileUpIsNotHeardButTheOneAnsweredIs() {
		Doubling d = new Doubling();
		// Five call at once for two seconds: nobody gets through.
		for(long caller = 1L; caller <= 5L; caller++)
			assertFalse(together(new Doubling(), 0L, 2_000_000_000L, 0.5D, false, caller, 1L, 2L, 3L, 4L, 5L), "caller " + caller + " was copied in the pile-up");
		together(d, 0L, 2_000_000_000L, 0.5D, false, 0L, 1L, 2L, 3L, 4L, 5L);
		// The CQ station answers caller 3 (its own transmission, not heard here); then only 3 replies.
		long after = 2_000_000_000L + 3_000_000_000L;
		assertTrue(together(d, after, 1_000_000_000L, 0.5D, false, 3L, 3L), "the station answered, replying alone, is heard");
	}

	@Test
	void fmCaptureLetsTheStrongStationThrough() {
		assertTrue(together(new Doubling(), 0L, 1_000_000_000L, 1.5D, true, 1L, 1L, 2L), "FM: three times stronger is captured");
		assertFalse(together(new Doubling(), 0L, 1_000_000_000L, 1.5D, false, 1L, 1L, 2L), "SSB has no capture: doubled");
		assertFalse(together(new Doubling(), 0L, 1_000_000_000L, 0.6D, true, 1L, 1L, 2L), "FM: about as strong is still doubled");
	}

	@Test
	void takingTurnsIsNotDoubling() {
		Doubling d = new Doubling();
		assertTrue(together(d, 0L, 1_000_000_000L, 0.5D, false, 1L, 1L));
		assertTrue(together(d, 1_200_000_000L, 1_000_000_000L, 0.5D, false, 2L, 2L), "a round table: the next one after a pause is heard");
	}
}
