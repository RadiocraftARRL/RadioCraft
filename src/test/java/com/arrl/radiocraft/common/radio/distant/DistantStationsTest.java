package com.arrl.radiocraft.common.radio.distant;

import com.arrl.radiocraft.common.radio.eggs.LidFrequencies;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** The Buzzer, W1AW and the lid frequencies (2026-11-20). */
class DistantStationsTest {

	private static boolean loud(short[] frame) {
		for(short s : frame)
			if(Math.abs(s) > 1000)
				return true;
		return false;
	}

	@Test
	void theBuzzerBuzzesTwentyFiveTimesAMinute() {
		BuzzerProgram buzzer = new BuzzerProgram(1L, List::of); // No recordings: only the buzz.
		int buzzes = 0;
		boolean was = false;
		for(int frame = 0; frame < 60 * 50; frame++) { // A minute of 20 ms frames.
			boolean now = loud(buzzer.frames(0L, 1).get(0));
			if(now && !was)
				buzzes++;
			was = now;
		}
		assertEquals(25, buzzes);
	}

	@Test
	void theBuzzerSpeaksWhenAMessageIsDue() {
		short[] voice = new short[960];
		java.util.Arrays.fill(voice, (short)7);
		List<List<short[]>> recordings = List.of(List.of(voice, voice, voice));
		BuzzerProgram buzzer = new BuzzerProgram(42L, () -> recordings);
		buzzer.frames(0L, 1);
		long due = buzzer.nextMessage();
		assertTrue(due >= 0L && due < BuzzerProgram.MESSAGE_PERIOD_TICKS);
		for(int i = 1; i < BuzzerProgram.BUZZ_PERIOD_FRAMES; i++) // Finish the buzz under way (one frame of it went above).
			buzzer.frames(due, 1);
		List<short[]> next = buzzer.frames(due, 3);
		assertTrue(next.stream().allMatch(f -> f[0] == 7), "the message did not play");
		assertEquals(due + BuzzerProgram.MESSAGE_PERIOD_TICKS, buzzer.nextMessage());
	}

	@Test
	void w1awRunsAtItsTimesAndSignsOff() {
		List<String> sent = new ArrayList<>();
		W1awProgram w1aw = new W1awProgram(() -> {
			sent.add("CQ");
			return "CQ";
		});
		assertTrue(w1aw.frames(500L, 3).isEmpty());
		assertFalse(w1aw.onAir());
		assertFalse(w1aw.frames(1000L, 3).isEmpty(), "the 7:00 slow run did not start");
		assertEquals(3, sent.size()); // A text for each speed.
		long tick = 1000L;
		int frames = 0;
		while(w1aw.onAir() && frames < 400_000) {
			frames += w1aw.frames(++tick, 3).size();
		}
		assertFalse(w1aw.onAir(), "the run never ended");
		double minutes = frames * 0.02D / 60.0D;
		assertTrue(minutes > 0.5D && minutes < 6.5D, "the slow run took " + minutes + " minutes");
		assertTrue(W1awProgram.crossed(23_990, 10, 0) || W1awProgram.crossed(23_990, 10, 5));
		assertFalse(W1awProgram.crossed(100, 200, 1000));
	}

	@Test
	void w1awKeysAtItsSpeed() {
		// At 12 WPM a unit is 0.1 s: PARIS is 43 units and a trailing space 4 more, after a second's pause.
		W1awProgram.Keying paris = new W1awProgram.Keying("PARIS ", 12);
		assertEquals(1.0D + 4.7D, paris.seconds(), 0.01D);
	}

	@Test
	void thePracticeFileIsTheServers(@TempDir Path dir) throws Exception {
		Path file = dir.resolve("w1aw_practice.txt");
		W1awPractice practice = new W1awPractice(file);
		assertEquals(W1awPractice.BUILT_IN.get(0), practice.next()); // No file: its own.
		Files.writeString(file, "# Our club's texts\n\nfirst line\n  Second Line  \n");
		Files.setLastModifiedTime(file, java.nio.file.attribute.FileTime.fromMillis(System.currentTimeMillis() + 5000L));
		assertEquals("FIRST LINE", practice.next());
		assertEquals("SECOND LINE", practice.next());
		assertEquals("FIRST LINE", practice.next()); // In turn, round again.
		Files.writeString(file, "# nothing\n");
		Files.setLastModifiedTime(file, java.nio.file.attribute.FileTime.fromMillis(System.currentTimeMillis() + 10_000L));
		assertTrue(W1awPractice.BUILT_IN.contains(practice.next()), "an empty file should leave W1AW its own");
	}

	@Test
	void theLidFrequencies() {
		assertTrue(LidFrequencies.onOne(7_200_000.0D));
		assertTrue(LidFrequencies.onOne(14_314_500.0D));
		assertFalse(LidFrequencies.onOne(7_203_000.0D));
		assertFalse(LidFrequencies.onOne(14_230_000.0D));
	}
}
