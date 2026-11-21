package com.arrl.radiocraft.datagen.lang;

import com.arrl.radiocraft.common.init.RadiocraftItems;
import net.neoforged.neoforge.common.data.LanguageProvider;

/** The Logbook item, the player's own log, hand-written QSL cards and Villages on the Air (2026-11-21). */
public final class LogbookLang {

	private LogbookLang() {}

	public static void add(LanguageProvider p) {
		p.addItem(RadiocraftItems.LOGBOOK, "Logbook");
		p.add("tooltip.radiocraft.logbook.blank", "Open it to make it your own log");
		p.add("tooltip.radiocraft.logbook.owner", "Log of %s");
		p.add("item.radiocraft.qsl_card.handwritten", "Hand-written QSL Card");
		p.add("message.radiocraft.logbook.logged", "Logged %s (%s %s)");
		p.add("message.radiocraft.logbook.full", "Your log is full (%s contacts): new contacts are not being logged. Remove some in the LOGBOOK program.");

		String k = "screen.radiocraft.logbook.";
		p.add(k + "title", "Logbook");
		p.add(k + "heading", "Log of %s");
		p.add(k + "count", "%s of %s contacts - page %s of %s");
		p.add(k + "here", "Here: %s");
		p.add(k + "col.date", "Date");
		p.add(k + "col.utc", "UTC");
		p.add(k + "col.call", "Call");
		p.add(k + "col.mhz", "MHz");
		p.add(k + "col.mode", "Mode");
		p.add(k + "col.sent", "Sent");
		p.add(k + "col.rcvd", "Rcvd");
		p.add(k + "col.marks", "");
		p.add(k + "col.ref", "VOTA");
		p.add(k + "empty", "No contacts yet. Make one on the air and it goes in by itself, or Add one by hand.");
		p.add(k + "empty_other", "Nothing logged yet.");
		p.add(k + "unseen", "%s new contacts since you last looked");
		p.add(k + "notes", "Notes: %s");
		p.add(k + "grid", "Grid %s");
		p.add(k + "distance", "%s blocks");
		p.add(k + "from_ref", "you were in %s");
		p.add(k + "add", "Add");
		p.add(k + "edit", "Edit");
		p.add(k + "delete", "Delete");
		p.add(k + "delete_sure", "Sure?");
		p.add(k + "qsl", "Write QSL");
		p.add(k + "qsl_hint", "Fills in a blank QSL card you carry (a hand-written one first) for this contact");
		p.add(k + "save", "Save");
		p.add(k + "add_title", "New contact");
		p.add(k + "edit_title", "Edit contact");
		p.add(k + "form_hint", "Times are UTC, as hams log them. Reports: 59 on phone, 599 on CW.");
		p.add(k + "f.call", "Call");
		p.add(k + "f.date", "Date");
		p.add(k + "f.time", "UTC");
		p.add(k + "f.freq", "MHz");
		p.add(k + "f.mode", "Mode");
		p.add(k + "f.sent", "Sent");
		p.add(k + "f.rcvd", "Received");
		p.add(k + "f.notes", "Notes");
		p.add(k + "msg.not_yours", "This is someone else's log: you can only read it");
		p.add(k + "msg.added", "Logged");
		p.add(k + "msg.full", "Your log is full: delete some contacts first");
		p.add(k + "msg.saved", "Saved");
		p.add(k + "msg.deleted", "Deleted");
		p.add(k + "msg.changed", "That contact changed meanwhile: look again");
		p.add(k + "msg.no_card", "You need a blank QSL card (craft hand-written ones from paper and an ink sac)");
		p.add(k + "msg.qsl_written", "QSL card filled in: sign it, then send it");
		p.add(k + "msg.need_call", "Write the other station's call");
		p.add(k + "msg.bad_time", "Not a date and time: 20261104 and 1430");
		p.add(k + "msg.bad_freq", "Not a frequency in MHz (14.225)");

		p.add("message.radiocraft.vota.entered", "Villages on the Air: %s");
		p.add("message.radiocraft.vota.activated", "You activated %s! (%s contacts from the village today)");
		p.add("message.radiocraft.vota.activated_again", "You activated %s again today (%s contacts)");
		p.add("commands.radiocraft.vota.here", "You are in %s: %s of %s contacts today towards activating it");
		p.add("commands.radiocraft.vota.not_here", "You are not in a village");
		p.add("commands.radiocraft.vota.off", "Villages on the Air is turned off on this server");
		p.add("commands.radiocraft.vota.summary", "Villages activated: %s, villages hunted: %s (%s villages known in this world)");
		p.add("commands.radiocraft.vota.activated", "Activated: %s");
		p.add("commands.radiocraft.vota.hunted", "Hunted: %s");
		p.add("commands.radiocraft.vota.none", "none yet");
	}
}
