package com.arrl.radiocraft.common.radio.distant;

import com.arrl.radiocraft.common.radio.voice.RepeaterAudio;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * The Buzzer (2026-11-20; maintainer asked for it, with real recordings for its voice): on 4625 kHz since the 1970s, a
 * coarse buzz about 25 times a minute, day and night, on an open carrier, and now and then a voice reading a call-up and
 * a code word. Its voice messages here are real off-air recordings ({@code sounds/buzzer}, public domain, from Wikimedia
 * Commons). Pure: it only needs the game time, so it is tested without a world.
 */
public final class BuzzerProgram {

	/** A buzz every 2.4 seconds: 25 a minute. */
	public static final int BUZZ_PERIOD_FRAMES = 120;
	/** Each buzz lasts about a second. */
	public static final int BUZZ_FRAMES = 50;
	/** A voice message about every three Minecraft days. */
	public static final long MESSAGE_PERIOD_TICKS = 3L * 24000L;
	private static final double BUZZ_HZ = 125.0D;
	private static final double LEVEL = 0.35D;
	private static final List<short[]> BUZZ = buzz();
	private static final short[] SILENCE = new short[RepeaterAudio.FRAME];

	private final long seed;
	private final Supplier<List<List<short[]>>> messages;
	private final ArrayDeque<short[]> queue = new ArrayDeque<>();
	private long nextMessage = Long.MIN_VALUE;
	private int messagesSent;

	/** {@code messages}: the recordings, each as its frames; it may be empty (no voice, only the buzz). */
	public BuzzerProgram(long seed, Supplier<List<List<short[]>>> messages) {
		this.seed = seed;
		this.messages = messages;
	}

	/** The next {@code count} frames at game time {@code now}: it never goes off the air. */
	public List<short[]> frames(long now, int count) {
		if(nextMessage == Long.MIN_VALUE)
			nextMessage = firstMessage(now, seed);
		List<short[]> out = new ArrayList<>(count);
		for(int i = 0; i < count; i++) {
			if(queue.isEmpty())
				fill(now);
			out.add(queue.poll());
		}
		return out;
	}

	private void fill(long now) {
		if(now >= nextMessage) {
			nextMessage = now + MESSAGE_PERIOD_TICKS;
			List<List<short[]>> recordings = messages.get();
			if(recordings != null && !recordings.isEmpty()) {
				queue.addAll(recordings.get(Math.floorMod(seed + messagesSent++, recordings.size())));
				return;
			}
		}
		queue.addAll(BUZZ);
		for(int i = BUZZ_FRAMES; i < BUZZ_PERIOD_FRAMES; i++)
			queue.add(SILENCE);
	}

	/** The first message: some time in the first period, by the seed, so not every world hears it at once. */
	static long firstMessage(long now, long seed) {
		return now + Math.floorMod(seed * 0x9E3779B97F4A7C15L, MESSAGE_PERIOD_TICKS);
	}

	/** Whether a voice message is due by {@code now} (for tests and /rcdebug). */
	public long nextMessage() {
		return nextMessage;
	}

	/** One recording, as decoded, cut into 20 ms frames. */
	public static List<short[]> split(short[] audio) {
		List<short[]> frames = new ArrayList<>();
		for(int at = 0; at < audio.length; at += RepeaterAudio.FRAME) {
			short[] frame = new short[RepeaterAudio.FRAME];
			System.arraycopy(audio, at, frame, 0, Math.min(RepeaterAudio.FRAME, audio.length - at));
			frames.add(frame);
		}
		return frames;
	}

	/**
	 * One buzz: a harsh, clipped 125 Hz tone with its harmonics, rising and falling over a few milliseconds so it does
	 * not click, made once.
	 */
	private static List<short[]> buzz() {
		double rate = com.arrl.radiocraft.common.radio.voice.RadioVoiceProcessor.SAMPLE_RATE;
		int total = BUZZ_FRAMES * RepeaterAudio.FRAME, ramp = (int)(rate * 0.01D);
		List<short[]> frames = new ArrayList<>(BUZZ_FRAMES);
		for(int f = 0; f < BUZZ_FRAMES; f++) {
			short[] frame = new short[RepeaterAudio.FRAME];
			for(int i = 0; i < frame.length; i++) {
				int n = f * RepeaterAudio.FRAME + i;
				double phase = (n * BUZZ_HZ / rate) % 1.0D;
				double saw = 2.0D * phase - 1.0D; // Rich in harmonics, as the buzzer is.
				double clipped = Math.max(-0.6D, Math.min(0.6D, saw * 1.6D)) / 0.6D;
				double envelope = Math.min(1.0D, Math.min(n, total - 1 - n) / (double)ramp);
				frame[i] = (short)Math.round(clipped * envelope * LEVEL * Short.MAX_VALUE);
			}
			frames.add(frame);
		}
		return List.copyOf(frames);
	}
}
