package com.arrl.radiocraft.common.blocks;

import net.minecraft.util.SimpleBitStorage;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** {@link LegacyWireChunks#paletteIndex} reads a section's packed data as Minecraft packs it. */
class LegacyWireChunksTest {

	@Test
	void readsEveryWidthAsSimpleBitStorageWrites() {
		Random random = new Random(7L);
		for(int bits = 4; bits <= 15; bits++) {
			int[] values = new int[4096];
			for(int i = 0; i < values.length; i++)
				values[i] = random.nextInt(1 << bits);
			long[] packed = new SimpleBitStorage(bits, 4096, values).getRaw();
			for(int i = 0; i < values.length; i++)
				assertEquals(values[i], LegacyWireChunks.paletteIndex(packed, bits, i), "bits " + bits + " index " + i);
		}
	}
}
