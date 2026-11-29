package com.arrl.radiocraft.common.diagnostics;

import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Configuration;
import org.apache.logging.log4j.core.config.Property;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * Keeps the warnings and errors that concern RadioCraft since the game started, for Diagnostics (2026-11-29): any logged
 * by RadioCraft's own loggers, and any from another mod's code whose exception passes through RadioCraft's classes (a
 * mod breaking one of ours shows up here). The last {@link #KEEP} are kept, and the totals. One JVM-wide log watcher,
 * so a single player game counts its client and its server together.
 */
public final class RadiocraftErrorLog extends AbstractAppender {

	public static final int KEEP = 40;
	private static final String PACKAGE = "com.arrl.radiocraft";
	private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");

	private static final Deque<String> LAST = new ArrayDeque<>();
	private static int errors = 0, warnings = 0;
	private static boolean installed = false;

	private RadiocraftErrorLog() {
		super("RadiocraftDiagnostics", null, null, true, Property.EMPTY_ARRAY);
	}

	/** Starts watching the log. Call once, early (the mod's constructor); later calls do nothing. */
	public static synchronized void install() {
		if(installed)
			return;
		installed = true;
		try {
			LoggerContext context = (LoggerContext)LogManager.getContext(false);
			Configuration config = context.getConfiguration();
			RadiocraftErrorLog appender = new RadiocraftErrorLog();
			appender.start();
			config.addAppender(appender);
			config.getRootLogger().addAppender(appender, Level.WARN, null);
			context.updateLoggers();
		}
		catch(RuntimeException | LinkageError e) { // Another logging setup: Diagnostics just shows no log lines.
			installed = false;
		}
	}

	@Override
	public void append(LogEvent event) {
		if(!event.getLevel().isMoreSpecificThan(Level.WARN) || !concernsUs(event))
			return;
		String message = event.getMessage() == null ? "" : event.getMessage().getFormattedMessage();
		Throwable thrown = event.getThrown();
		String line = LocalTime.now().format(TIME) + " " + event.getLevel() + " [" + shortName(event.getLoggerName()) + "] " + message
				+ (thrown == null ? "" : " | " + thrown + firstOurFrame(thrown));
		if(line.length() > 400)
			line = line.substring(0, 400) + "...";
		synchronized(LAST) {
			if(event.getLevel().isMoreSpecificThan(Level.ERROR))
				errors++;
			else
				warnings++;
			LAST.addLast(line);
			while(LAST.size() > KEEP)
				LAST.removeFirst();
		}
	}

	private static boolean concernsUs(LogEvent event) {
		String logger = event.getLoggerName();
		if(logger != null && (logger.startsWith(PACKAGE) || logger.toLowerCase(java.util.Locale.ROOT).contains("radiocraft")))
			return true;
		for(Throwable t = event.getThrown(); t != null; t = t.getCause())
			for(StackTraceElement frame : t.getStackTrace())
				if(frame.getClassName().startsWith(PACKAGE))
					return true;
		return false;
	}

	private static String firstOurFrame(Throwable thrown) {
		for(Throwable t = thrown; t != null; t = t.getCause())
			for(StackTraceElement frame : t.getStackTrace())
				if(frame.getClassName().startsWith(PACKAGE))
					return " at " + frame.getClassName().substring(PACKAGE.length() + 1) + "." + frame.getMethodName() + ":" + frame.getLineNumber();
		return "";
	}

	private static String shortName(String logger) {
		if(logger == null)
			return "?";
		int dot = logger.lastIndexOf('.');
		return dot < 0 ? logger : logger.substring(dot + 1);
	}

	public static int errors() {
		synchronized(LAST) {
			return errors;
		}
	}

	public static int warnings() {
		synchronized(LAST) {
			return warnings;
		}
	}

	/** The last lines kept, oldest first. */
	public static List<String> lines() {
		synchronized(LAST) {
			return new ArrayList<>(LAST);
		}
	}
}
