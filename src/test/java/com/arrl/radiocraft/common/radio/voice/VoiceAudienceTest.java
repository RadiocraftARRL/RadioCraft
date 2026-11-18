package com.arrl.radiocraft.common.radio.voice;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VoiceAudienceTest {

	@Test
	void nobodyHearsWithNoPlayers() {
		assertFalse(VoiceAudience.within(new double[0], 0, 0, 0, 40));
	}

	@Test
	void aPlayerInRangeOfAnySpeakerHearsIt() {
		double[] players = {100, 64, 100, 10, 64, 0};
		assertTrue(VoiceAudience.within(players, 0, 64, 0, 16 + VoiceAudience.MARGIN));
		assertFalse(VoiceAudience.within(players, -50, 64, 0, 16 + VoiceAudience.MARGIN));
	}

	@Test
	void rangeIsThreeDimensional() {
		double[] players = {0, 100, 0};
		assertFalse(VoiceAudience.within(players, 0, 0, 0, 40));
		assertTrue(VoiceAudience.within(players, 0, 70, 0, 40));
	}
}
