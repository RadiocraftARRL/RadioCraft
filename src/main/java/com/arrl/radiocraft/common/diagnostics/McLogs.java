package com.arrl.radiocraft.common.diagnostics;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Uploads text to mclo.gs, the paste site for Minecraft logs (2026-11-29), for Diagnostics: only when a player presses
 * Upload and agrees. mclo.gs takes out IP addresses itself; it keeps a log for 90 days. Its limits are 10 MiB and 25,000
 * lines, so a log is cut to its last lines first.
 */
public final class McLogs {

	private static final URI API = URI.create("https://api.mclo.gs/1/log");
	/** Leaves room for the report above a log. */
	public static final int MAX_LOG_LINES = 22_000;
	private static final int MAX_CHARS = 9 * 1024 * 1024;
	private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).build();

	private McLogs() {
	}

	/** Uploads {@code text}; completes with the page's URL, or fails with a short reason. */
	public static CompletableFuture<String> upload(String text) {
		String content = text.length() > MAX_CHARS ? text.substring(text.length() - MAX_CHARS) : text;
		String form = "content=" + URLEncoder.encode(content, StandardCharsets.UTF_8);
		HttpRequest request = HttpRequest.newBuilder(API)
				.timeout(Duration.ofSeconds(60))
				.header("Content-Type", "application/x-www-form-urlencoded")
				.header("User-Agent", "RadioCraft-Diagnostics")
				.POST(HttpRequest.BodyPublishers.ofString(form))
				.build();
		return HTTP.sendAsync(request, HttpResponse.BodyHandlers.ofString()).thenApply(response -> {
			JsonObject json;
			try {
				json = JsonParser.parseString(response.body()).getAsJsonObject();
			}
			catch(RuntimeException e) {
				throw new IllegalStateException("mclo.gs answered " + response.statusCode());
			}
			if(!json.has("success") || !json.get("success").getAsBoolean() || !json.has("url"))
				throw new IllegalStateException(json.has("error") ? json.get("error").getAsString() : "mclo.gs answered " + response.statusCode());
			return json.get("url").getAsString();
		});
	}

	/** The last {@code maxLines} lines of the log file at {@code path}, or a note saying why there are none. */
	public static String tail(Path path, int maxLines) {
		try {
			if(!Files.isRegularFile(path))
				return "(no log at " + path.getFileName() + ")";
			List<String> lines = new String(Files.readAllBytes(path), StandardCharsets.UTF_8).lines().toList(); // Bad bytes become replacement characters.
			int from = Math.max(0, lines.size() - maxLines);
			return (from > 0 ? "(first " + from + " lines left out)\n" : "") + String.join("\n", lines.subList(from, lines.size()));
		}
		catch(IOException | RuntimeException e) {
			return "(could not read " + path.getFileName() + ": " + e + ")";
		}
	}
}
