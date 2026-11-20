package com.arrl.radiocraft.common.radio.feeder;

import com.arrl.radiocraft.common.radio.CoaxLoss;

/**
 * The leaky feeder's numbers (2026-11-20). Pure math, no game classes, so it can be unit tested.
 *
 * <p>A handheld's <i>coupling</i> to the cable is the share of signal that crosses between them: {@link #COUPLING_MAX}
 * within {@link #FULL_WITHIN} blocks, fading linearly to nothing at the configured range; the blocks between them cost
 * what they are made of (2026-11-20, {@code Clutter#lineDb}: round a corner of rock a little, through a hill all of
 * it). Along the cable the signal loses the coax loss
 * times the feeder's scale ({@link CoaxLoss}, measured as the steps along the block grid between the two points, as
 * plain coax is).</p>
 */
public final class FeederMath {

	/** The most a handheld right by the cable couples: about -2 dB. */
	public static final double COUPLING_MAX = 0.6D;
	/** Blocks from the cable within which a handheld couples fully. */
	public static final double FULL_WITHIN = 3.0D;

	private FeederMath() {}

	/** How strongly a handheld {@code distance} blocks from the cable couples to it, 0 to {@link #COUPLING_MAX}. */
	public static double coupling(double distance, double range) {
		if(distance >= range)
			return 0.0D;
		double share = distance <= FULL_WITHIN ? 1.0D : 1.0D - (distance - FULL_WITHIN) / Math.max(1.0E-6D, range - FULL_WITHIN);
		return COUPLING_MAX * share;
	}

	/** Share of the signal left after {@code blocks} of radiating coax at {@code hz}: the coax loss {@code coaxScale} times {@code feederScale}. */
	public static double alongFactor(int blocks, double hz, double coaxScale, double feederScale) {
		return CoaxLoss.factor(blocks, hz, coaxScale * feederScale);
	}

	/** Share of a signal left after {@code db} of loss. */
	public static double dbFactor(double db) {
		return db <= 0.0D ? 1.0D : Math.pow(10.0D, -db / 10.0D);
	}

	/** The run length between two packed block positions: the steps along the block grid. */
	public static int steps(long a, long b) {
		return Math.abs(x(a) - x(b)) + Math.abs(y(a) - y(b)) + Math.abs(z(a) - z(b));
	}

	// BlockPos packing (26 bits x, 12 bits y, 26 bits z), kept here so this class needs no game classes.
	static int x(long packed) {
		return (int)(packed << 64 - 26 - 38 >> 64 - 26);
	}

	static int y(long packed) {
		return (int)(packed << 64 - 12 >> 64 - 12);
	}

	static int z(long packed) {
		return (int)(packed << 64 - 26 - 12 >> 64 - 26);
	}
}
