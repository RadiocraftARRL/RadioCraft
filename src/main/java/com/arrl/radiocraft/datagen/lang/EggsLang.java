package com.arrl.radiocraft.datagen.lang;

import com.arrl.radiocraft.common.init.RadiocraftItems;
import net.neoforged.neoforge.common.data.LanguageProvider;

/** Ham radio culture's easter eggs (2026-11-20): the lid frequencies, Old Betsy, the Wouff Hong. */
public final class EggsLang {

	private EggsLang() {}

	public static void add(LanguageProvider provider) {
		// The lid joke: SSB on 7.200 or 14.313 (LidFrequencies.LINES of them; %s is the frequency).
		provider.add("radiocraft.lid.0", "You are now on %s MHz. Your reputation has been lowered.");
		provider.add("radiocraft.lid.1", "%s MHz: where lids go to be heard.");
		provider.add("radiocraft.lid.2", "Somewhere, a Wouff Hong stirs. (%s MHz)");
		provider.add("radiocraft.lid.3", "%s MHz. Your Elmer would like a word.");
		provider.add("tooltip.radiocraft.iambic_keyer.old_betsy", "A spark gap's soul: Hiram Percy Maxim's Old Betsy");
		provider.add("tooltip.radiocraft.iambic_keyer.wouff_hong", "Lids beware: the Wouff Hong is watching");
		provider.addItem(RadiocraftItems.WOUFF_HONG, "Wouff Hong");
		provider.add("tooltip.radiocraft.wouff_hong", "The Old Man's instrument of correction for lids. Hang it where they can see it.");
	}
}
