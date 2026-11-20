package com.arrl.radiocraft.common.radio.distant;

import com.arrl.radiocraft.common.radio.voice.RepeaterAudio;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * W1AW (2026-11-20), the ARRL's station at Newington, named for its founder Hiram Percy Maxim: Morse code practice at
 * set times of the Minecraft day, on 80, 40, 20 and 10m at once, as the real station has sent it for generations. A run
 * opens with "QST QST QST DE W1AW", then sends a practice text at each of its speeds (slow runs 5, 10 and 15 words a
 * minute, fast ones 35, 25 and 18), each announced, and closes with "QST DE W1AW SK".
 * <p>
 * The Morse is made as it is sent, a frame at a time, so a slow run is never held whole. Pure: only the time of day.
 */
public final class W1awProgram {

	/** The calls and announcements go at this speed. */
	public static final int CALL_WPM = 18;
	public static final double TONE_HZ = 700.0D;
	private static final double LEVEL = 0.35D;

	/** A run: when it starts (Minecraft day ticks, 0 is 6:00) and its speeds. */
	public record Run(int dayTick, int[] wpm, boolean slow) {}

	/** Slow at 7:00 and 19:00, fast at 15:00 and 3:00: room enough between for a slow run to finish. */
	public static final List<Run> SCHEDULE = List.of(
			new Run(1000, new int[] { 5, 10, 15 }, true),
			new Run(9000, new int[] { 35, 25, 18 }, false),
			new Run(13000, new int[] { 5, 10, 15 }, true),
			new Run(21000, new int[] { 35, 25, 18 }, false));

	private final Supplier<String> texts;
	private final ArrayDeque<Segment> segments = new ArrayDeque<>();
	private Keying keying;
	private int lastDayTick = Integer.MIN_VALUE;

	/** {@code texts}: the next practice text each time it is asked. */
	public W1awProgram(Supplier<String> texts) {
		this.texts = texts;
	}

	private record Segment(String text, int wpm) {}

	/** True while a run is on the air. */
	public boolean onAir() {
		return keying != null || !segments.isEmpty();
	}

	/**
	 * The next {@code count} frames at {@code dayTime} (the level's time of day, any number of days in): a run starts
	 * when its time comes round; none between runs (off the air).
	 */
	public List<short[]> frames(long dayTime, int count) {
		int tick = (int)Math.floorMod(dayTime, 24000L);
		if(lastDayTick != Integer.MIN_VALUE && !onAir())
			for(Run run : SCHEDULE)
				if(crossed(lastDayTick, tick, run.dayTick()))
					start(run);
		lastDayTick = tick;
		if(!onAir())
			return List.of();
		List<short[]> out = new ArrayList<>(count);
		for(int i = 0; i < count && onAir(); i++)
			out.add(next());
		return out;
	}

	/** True if the clock went past {@code at} from {@code from} to {@code to} (round midnight too). */
	static boolean crossed(int from, int to, int at) {
		if(from == to)
			return false;
		return from < to ? from < at && at <= to : at > from || at <= to;
	}

	/** Puts {@code run} on the air now. */
	public void start(Run run) {
		segments.clear();
		keying = null;
		segments.add(new Segment("QST QST QST DE W1AW W1AW W1AW", CALL_WPM));
		for(int wpm : run.wpm()) {
			segments.add(new Segment("= " + wpm + " WPM =", CALL_WPM));
			segments.add(new Segment(texts.get(), wpm));
		}
		segments.add(new Segment("QST DE W1AW SK", CALL_WPM));
	}

	private short[] next() {
		while(keying == null || keying.done()) {
			Segment segment = segments.poll();
			if(segment == null) {
				keying = null;
				return new short[RepeaterAudio.FRAME];
			}
			keying = new Keying(segment.text(), segment.wpm());
		}
		return keying.frame();
	}

	/** One text in Morse, a frame at a time: a second's pause, then its dits and dahs at {@code wpm}. */
	static final class Keying {
		private final List<Boolean> units;
		private final int unitSamples;
		private final int total;
		private int at;

		Keying(String text, int wpm) {
			List<Boolean> morse = new ArrayList<>();
			int pause = Math.max(1, Math.round(wpm / 1.2F)); // About a second of quiet before it.
			for(int i = 0; i < pause; i++)
				morse.add(false);
			morse.addAll(RepeaterAudio.morseUnits(text));
			units = morse;
			unitSamples = (int)Math.round(com.arrl.radiocraft.common.radio.voice.RadioVoiceProcessor.SAMPLE_RATE * 1.2D / Math.max(1, wpm));
			total = units.size() * unitSamples;
		}

		boolean done() {
			return at >= total;
		}

		short[] frame() {
			double rate = com.arrl.radiocraft.common.radio.voice.RadioVoiceProcessor.SAMPLE_RATE;
			int ramp = (int)(rate * 0.005D);
			short[] frame = new short[RepeaterAudio.FRAME];
			for(int i = 0; i < frame.length && at < total; i++, at++) {
				int unit = at / unitSamples;
				if(!units.get(unit))
					continue;
				int start = unit, end = unit; // The whole element this sample is in, for its edges.
				while(start > 0 && units.get(start - 1))
					start--;
				while(end + 1 < units.size() && units.get(end + 1))
					end++;
				int into = at - start * unitSamples, left = (end + 1) * unitSamples - at;
				double envelope = Math.min(1.0D, Math.min(into, left) / (double)ramp);
				frame[i] = (short)Math.round(Math.sin(2.0D * Math.PI * TONE_HZ * at / rate) * envelope * LEVEL * Short.MAX_VALUE);
			}
			return frame;
		}

		/** Seconds the text takes, pause included. */
		double seconds() {
			return total / com.arrl.radiocraft.common.radio.voice.RadioVoiceProcessor.SAMPLE_RATE;
		}
	}
}
