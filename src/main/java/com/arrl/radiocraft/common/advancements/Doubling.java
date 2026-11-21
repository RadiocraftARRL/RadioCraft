package com.arrl.radiocraft.common.advancements;

/**
 * Doubling (2026-11-21, pure logic): two stations on the air at once reach a receiver as one garbled mess, and
 * neither is copied. So a pile-up, where one CQ is answered by five at the same moment, makes no contacts: the CQ
 * station answers one of them, that one replies alone, and only that contact counts. FM's capture effect lets a station
 * clearly the stronger through anyway.
 * <p>
 * A station counts as heard at a receiver once it has come through clear (nobody else on top of it) for
 * {@link #CLEAR_NANOS} without a break: a call that is doubled most of the way never does. Each receiver keeps its two
 * most recent talkers in a fixed table ({@link #SLOTS} receivers, by identity hash; a collision only costs a missed or
 * extra hearing), so nothing is allocated per frame. Any thread: one lock, held for a few comparisons.
 */
public final class Doubling {

	/** Two stations heard this close together at one receiver are on the air at once: a few 20 ms frames. */
	public static final long OVERLAP_NANOS = 150_000_000L;
	/** How long a station must come through clear, without a break, to count as heard: half a second. */
	public static final long CLEAR_NANOS = 500_000_000L;
	/** A silence this long ends a station's over: its next one starts clear from nothing. */
	public static final long OVER_GAP_NANOS = 1_000_000_000L;
	/** FM capture: a station this many times stronger than the other one is heard over it (about 6 dB). */
	public static final double CAPTURE_RATIO = 2.0D;
	public static final int SLOTS = 1024;

	private final long[] receiver = new long[SLOTS];
	// Per receiver, two talkers: [0] the latest, [1] the one before.
	private final long[][] talker = new long[2][SLOTS];
	private final long[][] lastHeard = new long[2][SLOTS];
	private final long[][] clearSince = new long[2][SLOTS];
	private final double[][] strength = new double[2][SLOTS];
	private final boolean[][] used = new boolean[2][SLOTS];

	/**
	 * A frame from {@code talkerKey} reached {@code receiverKey} at {@code now} with {@code frameStrength}; {@code fm}
	 * if the receiver hears it in FM (capture). True when, with this frame, the talker has come through clear for
	 * {@link #CLEAR_NANOS}.
	 */
	public synchronized boolean heard(long receiverKey, long talkerKey, long now, double frameStrength, boolean fm) {
		int slot = (int)(receiverKey ^ (receiverKey >>> 29)) & (SLOTS - 1);
		if(receiver[slot] != receiverKey) { // A new receiver here: forget the one before.
			receiver[slot] = receiverKey;
			used[0][slot] = used[1][slot] = false;
		}
		int mine = used[0][slot] && talker[0][slot] == talkerKey ? 0 : used[1][slot] && talker[1][slot] == talkerKey ? 1 : -1;
		int other = mine == 0 ? 1 : 0;
		if(mine == -1)
			other = 0; // The latest record is the other station; this one takes the latest place below.
		boolean overlapped = used[other][slot] && talker[other][slot] != talkerKey && now - lastHeard[other][slot] < OVERLAP_NANOS;
		boolean doubled = overlapped && !(fm && frameStrength >= CAPTURE_RATIO * strength[other][slot]);

		long since;
		if(mine == -1 || now - lastHeard[mine][slot] > OVER_GAP_NANOS)
			since = now; // A new over.
		else
			since = clearSince[mine][slot];
		if(doubled)
			since = now; // Garbled: it has to come through clear again from here.

		// This talker becomes the latest; the other one (if any) stays as the one before.
		if(mine != 0) { // The record that was the latest (another station) moves to the one before.
			talker[1][slot] = talker[0][slot];
			lastHeard[1][slot] = lastHeard[0][slot];
			clearSince[1][slot] = clearSince[0][slot];
			strength[1][slot] = strength[0][slot];
			used[1][slot] = used[0][slot];
		}
		talker[0][slot] = talkerKey;
		lastHeard[0][slot] = now;
		clearSince[0][slot] = since;
		strength[0][slot] = frameStrength;
		used[0][slot] = true;
		return !doubled && now - since >= CLEAR_NANOS;
	}
}
