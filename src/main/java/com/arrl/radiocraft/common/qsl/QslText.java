package com.arrl.radiocraft.common.qsl;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Cleaning what goes on a QSL card, apart from {@link QslCard} (2026-11-21): {@link QslCard.Fill} and
 * {@link QslCard.Design} use it while they are made, and calling into {@code QslCard} there would start its static
 * set-up in the middle of {@code Fill}'s, leaving {@code QslCard.BLANK} with no fill.
 */
final class QslText {

	private QslText() {}

	/** Printable ASCII, trimmed, at most {@code max}. */
	static String text(String text, int max) {
		if(text == null)
			return "";
		StringBuilder out = new StringBuilder();
		for(int i = 0; i < text.length() && out.length() < max; i++) {
			char c = text.charAt(i);
			if(c >= ' ' && c <= '~')
				out.append(c);
		}
		return out.toString().strip();
	}

	static String callsign(String text, int max) {
		String t = text(text, 64).toUpperCase(Locale.ROOT).replace(" ", "");
		return t.length() > max ? t.substring(0, max) : t;
	}

	/** At most {@code count} lines of at most {@code max}, trailing empty lines dropped. */
	static List<String> cleanLines(List<String> lines, int count, int max) {
		List<String> out = new ArrayList<>();
		if(lines != null)
			for(String line : lines) {
				if(out.size() >= count)
					break;
				out.add(text(line, max));
			}
		while(!out.isEmpty() && out.getLast().isEmpty())
			out.removeLast();
		return List.copyOf(out);
	}
}
