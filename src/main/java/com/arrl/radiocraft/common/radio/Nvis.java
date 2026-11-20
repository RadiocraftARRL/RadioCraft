package com.arrl.radiocraft.common.radio;

/**
 * NVIS, near vertical incidence skywave (2026-11-20): on a band the sky returns straight down (80m, and 40m by day:
 * while its skip window starts close), a low horizontal wire sends signal up and it comes down all round, out to
 * {@code nvis_range}, so close stations hear each other over hills that block line of sight. Pure math.
 * <p>
 * How much of an antenna's signal goes up ({@link #wireShare}): a horizontal wire between a tenth and three tenths of a
 * wavelength above the ground sends it best, lying on the ground some, higher than half a wavelength little (its lobes
 * split away from overhead). Verticals and whips have a null overhead ({@link #VERTICAL_SHARE}); beams and vertical
 * loops are in between. Both ends' shares count.
 */
public final class Nvis {

	/** What a vertical or a whip puts straight up. */
	public static final double VERTICAL_SHARE = 0.1D;
	/** What a beam (a Yagi, a Moxon) puts straight up. */
	public static final double BEAM_SHARE = 0.4D;
	/** What a vertical loop (delta loop, quad) puts straight up. */
	public static final double LOOP_SHARE = 0.5D;
	/** What a wire too high (over half a wavelength) puts straight up. */
	public static final double HIGH_SHARE = 0.3D;
	/** What a wire lying on the ground puts straight up. */
	public static final double GROUND_SHARE = 0.6D;

	private Nvis() {}

	/**
	 * Share of a horizontal wire's signal going straight up at {@code height} blocks above the ground on a band of
	 * {@code wavelength} blocks (a block a metre); 1 where the height is not known (NaN).
	 */
	public static double wireShare(double height, double wavelength) {
		if(Double.isNaN(height) || !(wavelength > 0.0D))
			return 1.0D;
		double r = Math.max(0.0D, height) / wavelength;
		if(r <= 0.02D)
			return GROUND_SHARE;
		if(r < 0.1D)
			return GROUND_SHARE + (1.0D - GROUND_SHARE) * (r - 0.02D) / 0.08D;
		if(r <= 0.3D)
			return 1.0D;
		if(r < 0.5D)
			return 1.0D - (1.0D - HIGH_SHARE) * (r - 0.3D) / 0.2D;
		return HIGH_SHARE;
	}

	/** How much of NVIS reaches {@code distance} blocks: all of it out to three quarters of {@code range}, fading to none at it. */
	public static double coverage(double distance, double range) {
		if(!(range > 0.0D) || !(distance >= 0.0D && distance < range)) // NaN too: never NaN out of here.
			return 0.0D;
		double full = range * 0.75D;
		return distance <= full ? 1.0D : 1.0D - (distance - full) / (range - full);
	}

	/** True while a band's skip window, starting {@code windowStart} blocks out, is close enough in for NVIS. */
	public static boolean opens(double windowStart, double maxStart) {
		return windowStart <= maxStart;
	}
}
