package com.arrl.radiocraft.common.radio.distant;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * W1AW's practice texts (2026-11-20): its own, or the server's from a text file in the config folder (maintainer: one
 * line at a time, server controlled), each run taking the next in turn. The file is read again when it changes; lines
 * starting with # and blank lines are skipped; what Morse has no code for is dropped when it is sent.
 */
public final class W1awPractice {

	/** The station's own texts: ham radio lore, written for RadioCraft. */
	public static final List<String> BUILT_IN = List.of(
			"HIRAM PERCY MAXIM FOUNDED THE AMERICAN RADIO RELAY LEAGUE IN 1914 SO AMATEURS COULD RELAY MESSAGES ACROSS THE COUNTRY",
			"THE OLD MAN WROTE THAT A GOOD OPERATOR LISTENS FIRST AND SENDS SECOND AND NEVER SENDS FASTER THAN HE CAN COPY",
			"A ROTARY SPARK GAP NAMED OLD BETSY STILL SITS IN THE LOBBY AT W1AW IN NEWINGTON CONNECTICUT",
			"THE WOUFF HONG HANGS ON THE WALL AT HEADQUARTERS AS A WARNING TO EVERY LID WHO WOULD BREAK THE RULES OF THE AIR",
			"QRZ MEANS WHO IS CALLING ME AND QSL MEANS I ACKNOWLEDGE RECEIPT 73 MEANS BEST REGARDS AND 88 IS LOVE AND KISSES",
			"A DIPOLE CUT FOR FORTY METERS IS ABOUT SIXTY SIX FEET LONG HUNG LOW IT SENDS ITS SIGNAL STRAIGHT UP FOR NVIS",
			"ON FIELD DAY HAMS SET UP STATIONS IN PARKS AND FIELDS ON BATTERIES AND GENERATORS TO PRACTICE FOR EMERGENCIES",
			"STRAIGHT KEY NIGHT IS ON NEW YEARS DAY WHEN HAMS DUST OFF THEIR OLD KEYS AND SEND MORSE BY HAND",
			"THE QUICK BROWN FOX JUMPS OVER THE LAZY DOG 1234567890 NOW IS THE TIME FOR ALL GOOD MEN TO COME TO THE AID OF THEIR COUNTRY",
			"WHEN THE BAND IS DEAD CALL CQ ANYWAY SOMEONE MAY BE LISTENING FROM A SHACK YOU WILL NEVER SEE",
			"AN ELMER IS AN OLD HAM WHO TEACHES A NEW ONE BE AN ELMER WHEN YOUR TURN COMES",
			"THE GREY LINE AT DAWN AND DUSK CARRIES SIGNALS FARTHER THAN AT ANY OTHER TIME OF DAY");

	private final Path file;
	private List<String> lines = BUILT_IN;
	private long modified = Long.MIN_VALUE;
	private int next;

	/** {@code file}: the server's texts, or null for none. */
	public W1awPractice(Path file) {
		this.file = file;
	}

	/** The next text in turn: the file's while it has any, else the station's own. */
	public synchronized String next() {
		reload();
		List<String> from = lines.isEmpty() ? BUILT_IN : lines;
		String text = from.get(Math.floorMod(next++, from.size()));
		return text;
	}

	/** The texts in use now. */
	public synchronized List<String> lines() {
		reload();
		return lines.isEmpty() ? BUILT_IN : lines;
	}

	private void reload() {
		if(file == null || !Files.isRegularFile(file)) {
			if(lines != BUILT_IN) {
				lines = BUILT_IN;
				modified = Long.MIN_VALUE;
			}
			return;
		}
		try {
			long stamp = Files.getLastModifiedTime(file).toMillis();
			if(stamp == modified)
				return;
			modified = stamp;
			lines = parse(Files.readAllLines(file, StandardCharsets.UTF_8));
			next = 0;
		}
		catch(IOException e) {
			lines = BUILT_IN;
		}
	}

	/** The practice lines of a file's lines: trimmed, upper case, no blanks or # comments. */
	public static List<String> parse(List<String> raw) {
		List<String> out = new ArrayList<>();
		for(String line : raw) {
			String text = line.strip();
			if(!text.isEmpty() && !text.startsWith("#"))
				out.add(text.toUpperCase(Locale.ROOT));
		}
		return out;
	}
}
