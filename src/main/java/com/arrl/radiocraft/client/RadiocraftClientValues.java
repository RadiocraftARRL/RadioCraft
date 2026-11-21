package com.arrl.radiocraft.client;

public class RadiocraftClientValues {

	public static float NOISE_VOLUME = 0.0F;

	public static boolean AURORA_ACTIVE = false; // From CAuroraPacket: drawn in the sky and louder HF static past the latitude.
	public static int AURORA_LATITUDE = 10000;
	public static float AURORA_NOISE = 0.0F;

	public static boolean SCREEN_PTT_PRESSED = false; // These 2 values are for the voice chat PTT mixin
	public static boolean SCREEN_VOICE_ENABLED = false;

	public static boolean SCREEN_CW_ENABLED = false; // Used for recording morse input buffers

	/** Whether there is a server to send to: not between worlds or just after a disconnect (2026-11-21). */
	public static boolean connected() {
		return net.minecraft.client.Minecraft.getInstance().getConnection() != null;
	}

	/** Everything a screen or key holds down, let go (2026-11-21): on logout, so a held PTT can't carry to the next server. */
	public static void reset() {
		SCREEN_PTT_PRESSED = false;
		SCREEN_VOICE_ENABLED = false;
		SCREEN_CW_ENABLED = false;
	}

}
