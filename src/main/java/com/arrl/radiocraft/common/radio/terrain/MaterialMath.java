package com.arrl.radiocraft.common.radio.terrain;

/**
 * The pure maths of RF through blocks (2026-11-20, see {@link RfMaterial}): marching a ray through the block grid
 * adding up each block's loss, the rays of a station's profile, and the loss one end of a path costs: the easiest of
 * those rays, plus a cost for bending from it to the way the signal is going.
 * <p>
 * A profile keeps two sums per ray: the loss through ordinary blocks on 2m ({@code soft}), which a lower band loses less
 * of ({@link #bandScale}), and the loss through metal, which every band loses.
 */
public final class MaterialMath {

	/** Directions round the compass in a profile: 15 degrees apart, the bend cost's step. */
	public static final int AZIMUTHS = 24;
	/** Elevations of the rings of rays, degrees; straight up and straight down are a ray each. */
	static final double[] ELEVATIONS = { -60.0D, -45.0D, -30.0D, -15.0D, 0.0D, 15.0D, 30.0D, 45.0D, 60.0D };
	/** Rays in a profile: the rings, then straight up, then straight down. */
	public static final int RAYS = ELEVATIONS.length * AZIMUTHS + 2;
	/** The reference frequency the block losses are given for: 2m. */
	public static final double REFERENCE_HZ = 146.0e6D;
	/** The bend cost is per this many degrees. */
	public static final double BEND_STEP_DEGREES = 15.0D;
	/** Bending this far from a ray is free, radians: the rays are about this far apart. */
	static final double BEND_FREE = Math.toRadians(BEND_STEP_DEGREES);

	/** Unit vectors of the rays, x y z interleaved. */
	static final double[] DIRECTIONS = new double[RAYS * 3];

	static {
		int i = 0;
		for(double elevation : ELEVATIONS)
			for(int a = 0; a < AZIMUTHS; a++) {
				double el = Math.toRadians(elevation), az = 2.0D * Math.PI * a / AZIMUTHS;
				DIRECTIONS[i++] = Math.cos(el) * Math.sin(az);
				DIRECTIONS[i++] = Math.sin(el);
				DIRECTIONS[i++] = Math.cos(el) * Math.cos(az);
			}
		DIRECTIONS[i++] = 0.0D; DIRECTIONS[i++] = 1.0D; DIRECTIONS[i++] = 0.0D;
		DIRECTIONS[i++] = 0.0D; DIRECTIONS[i++] = -1.0D; DIRECTIONS[i] = 0.0D;
	}

	private MaterialMath() {}

	/**
	 * The 2m loss through a whole block at a position, dB: positive for ordinary blocks, negative (minus the loss) for
	 * metal, which every band loses, and NaN where the world is not loaded (the ray stops there).
	 */
	public interface Blocks {
		double at(int x, int y, int z);
	}

	/**
	 * How much of a block's 2m loss a band loses: the square root of its frequency over 2m's (penetration falls with
	 * frequency), so 80m about a sixth, 10m under a half. Between 0.15 and 1.5.
	 */
	public static double bandScale(double hz) {
		if(!(hz > 0.0D))
			return 1.0D;
		return Math.max(0.15D, Math.min(1.5D, Math.sqrt(hz / REFERENCE_HZ)));
	}

	/**
	 * Marches from ({@code ox}, {@code oy}, {@code oz}) along the unit vector ({@code dx}, {@code dy}, {@code dz}) for
	 * {@code length} blocks, adding each block's loss for the length of the ray inside it: {@code out[0]} the 2m loss
	 * through ordinary blocks, {@code out[1]} through metal. The block the ray starts in never counts (the station's own),
	 * nor does {@code skip} (a packed block position, or {@link Long#MIN_VALUE}). Stops at unloaded blocks.
	 */
	public static void march(Blocks blocks, double ox, double oy, double oz, double dx, double dy, double dz, double length, long skip, double[] out) {
		out[0] = 0.0D;
		out[1] = 0.0D;
		int x = (int)Math.floor(ox), y = (int)Math.floor(oy), z = (int)Math.floor(oz);
		int sx = dx > 0 ? 1 : dx < 0 ? -1 : 0, sy = dy > 0 ? 1 : dy < 0 ? -1 : 0, sz = dz > 0 ? 1 : dz < 0 ? -1 : 0;
		double tdx = sx == 0 ? Double.POSITIVE_INFINITY : Math.abs(1.0D / dx);
		double tdy = sy == 0 ? Double.POSITIVE_INFINITY : Math.abs(1.0D / dy);
		double tdz = sz == 0 ? Double.POSITIVE_INFINITY : Math.abs(1.0D / dz);
		double tx = sx == 0 ? Double.POSITIVE_INFINITY : (sx > 0 ? (x + 1 - ox) : (ox - x)) * tdx;
		double ty = sy == 0 ? Double.POSITIVE_INFINITY : (sy > 0 ? (y + 1 - oy) : (oy - y)) * tdy;
		double tz = sz == 0 ? Double.POSITIVE_INFINITY : (sz > 0 ? (z + 1 - oz) : (oz - z)) * tdz;
		double t = 0.0D;
		boolean first = true;
		while(t < length) {
			double next = Math.min(length, Math.min(tx, Math.min(ty, tz)));
			if(!first && packed(x, y, z) != skip) {
				double db = blocks.at(x, y, z);
				if(Double.isNaN(db))
					return;
				if(db > 0.0D)
					out[0] += db * (next - t);
				else if(db < 0.0D)
					out[1] -= db * (next - t);
			}
			first = false;
			t = next;
			if(tx <= ty && tx <= tz) { x += sx; tx += tdx; }
			else if(ty <= tz) { y += sy; ty += tdy; }
			else { z += sz; tz += tdz; }
		}
	}

	/** A block position packed as {@link net.minecraft.core.BlockPos#asLong} does. */
	public static long packed(int x, int y, int z) {
		return ((long)x & 0x3FFFFFFL) << 38 | ((long)y & 0xFFFL) | ((long)z & 0x3FFFFFFL) << 12;
	}

	/** Every ray of a profile from a point, {@code range} blocks long: {soft, metal}, each {@link #RAYS} long. */
	public static float[][] profile(Blocks blocks, double ox, double oy, double oz, double range) {
		float[] soft = new float[RAYS], metal = new float[RAYS];
		double[] out = new double[2];
		for(int r = 0; r < RAYS; r++) {
			march(blocks, ox, oy, oz, DIRECTIONS[r * 3], DIRECTIONS[r * 3 + 1], DIRECTIONS[r * 3 + 2], range, Long.MIN_VALUE, out);
			soft[r] = (float)out[0];
			metal[r] = (float)out[1];
		}
		return new float[][] { soft, metal };
	}

	/**
	 * What the blocks round one end of a path cost a signal leaving (or arriving) along ({@code dx}, {@code dy},
	 * {@code dz}), dB: of all the profile's rays, the one whose loss plus the cost of bending from it to that way is
	 * least, a signal finding the doorway or going over the hill. The first step of bending is free. {@code scale} is the band's ({@link #bandScale}), which
	 * also makes the lower bands bend more easily; {@code bendDb} the 2m cost of 15 degrees; no end costs over {@code cap}.
	 */
	public static double endLossDb(float[] soft, float[] metal, double dx, double dy, double dz, double scale, double bendDb, double cap) {
		double norm = Math.sqrt(dx * dx + dy * dy + dz * dz);
		if(norm <= 0.0D)
			return 0.0D;
		dx /= norm;
		dy /= norm;
		dz /= norm;
		double bendPerRadian = bendDb * scale / Math.toRadians(BEND_STEP_DEGREES);
		double best = cap;
		for(int r = 0; r < RAYS; r++) {
			double through = Math.min(cap, soft[r] * scale + metal[r]);
			if(through >= best)
				continue;
			double dot = DIRECTIONS[r * 3] * dx + DIRECTIONS[r * 3 + 1] * dy + DIRECTIONS[r * 3 + 2] * dz;
			double angle = Math.acos(Math.max(-1.0D, Math.min(1.0D, dot)));
			// The rays are a step apart: within a step of one, the way is that ray's, with no bend (open air costs nothing).
			best = Math.min(best, through + Math.max(0.0D, angle - BEND_FREE) * bendPerRadian);
		}
		return Math.max(0.0D, best);
	}

	/** A straight line's loss, dB, with no bending: {@code soft} times the band's scale plus {@code metal}, at most {@code cap}. */
	public static double lineDb(double soft, double metal, double scale, double cap) {
		return Math.min(cap, soft * scale + metal);
	}
}
