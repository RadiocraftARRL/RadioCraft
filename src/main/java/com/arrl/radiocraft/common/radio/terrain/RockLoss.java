package com.arrl.radiocraft.common.radio.terrain;

/**
 * VHF and UHF through rock (2026-11-20, for the leaky feeder): a station deep underground loses more the deeper it is,
 * and the Nether's line of sight is short. Before this a cave cost a flat indoor loss whatever the depth, and the Nether
 * cost nothing at all. Pure math; {@link TerrainPropagation} applies it. No game classes, so it can be unit tested.
 */
public final class RockLoss {

	private RockLoss() {}

	/**
	 * Loss in dB for one end of a path {@code depth} blocks below the surface: nothing down to {@code shallow} (a
	 * basement costs only the indoor loss), then {@code dbPer4} for every 4 blocks deeper, up to {@code max}.
	 */
	public static double depthDb(double depth, double shallow, double dbPer4, double max) {
		if(depth <= shallow)
			return 0.0D;
		return Math.min(max, (depth - shallow) / 4.0D * dbPer4);
	}

	/**
	 * Loss in dB for a path between two ends {@code depthA} and {@code depthB} blocks below the surface,
	 * {@code distance} apart. Two ends both underground within {@code sameCave} of each other are taken to be in the
	 * same cave (there is no cave geometry to check cheaply) and lose nothing for depth.
	 */
	public static double pathDb(double depthA, double depthB, double distance, double shallow, double dbPer4, double max, double sameCave) {
		double a = depthDb(depthA, shallow, dbPer4, max), b = depthDb(depthB, shallow, dbPer4, max);
		if(a > 0.0D && b > 0.0D && distance <= sameCave)
			return 0.0D;
		return a + b;
	}

	/** Share of a VHF signal left after {@code distance} blocks in the Nether: all of it near, fading to none at {@code range}. */
	public static double netherFactor(double distance, double range) {
		return Math.max(0.0D, 1.0D - distance / Math.max(1.0D, range));
	}
}
