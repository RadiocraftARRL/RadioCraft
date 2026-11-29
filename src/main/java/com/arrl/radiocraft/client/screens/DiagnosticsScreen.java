package com.arrl.radiocraft.client.screens;

import com.arrl.radiocraft.common.diagnostics.Diagnostics;
import com.arrl.radiocraft.common.diagnostics.McLogs;
import com.arrl.radiocraft.common.diagnostics.RadiocraftErrorLog;
import com.arrl.radiocraft.common.network.serverbound.SDiagnosticsPacket;
import com.mojang.blaze3d.platform.GlUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Checkbox;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.fml.ModList;
import org.jetbrains.annotations.Nullable;

import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * RadioCraft Diagnostics (2026-11-29): for any player, a list of plain checks (green fine, amber worth a look, red
 * broken), a ten second benchmark that says in words whether lag is the server, the player's game or the connection,
 * and a report to copy or upload to mclo.gs for the developers (the report, the mod lists and the player's own log; an
 * op can add the server's log). Opened by {@code /radiocraft diagnose}, or from the Mods list's Config button (then only
 * this game's checks).
 */
public class DiagnosticsScreen extends Screen {

	private static final int LINE = 10;
	private static final int OK_COLOUR = 0x55FF55, WARN_COLOUR = 0xFFAA00, FAIL_COLOUR = 0xFF5555, INFO_COLOUR = 0xAAAAAA, TEXT = 0xE0E0E0;

	@Nullable
	private static DiagnosticsScreen open;

	@Nullable
	private final Screen parent;
	private final boolean inWorld;

	// From the server.
	private ListTag serverChecks = new ListTag();
	private String serverMods = "", serverVersion = "";
	private boolean admin = false, dedicated = false;
	@Nullable
	private CompoundTag serverBench;
	@Nullable
	private String serverLogUrl, serverLogError;

	// The benchmark here.
	private int benchTicksLeft = -1;
	private final List<Integer> fpsSamples = new ArrayList<>();
	private final List<Integer> pingSamples = new ArrayList<>();

	// Uploading.
	private boolean includeServerLog = true;
	private boolean uploading = false;
	@Nullable
	private String uploadUrl;
	@Nullable
	private Component status;

	private final List<FormattedCharSequence> lines = new ArrayList<>();
	private final List<Integer> lineColours = new ArrayList<>();
	private int scroll = 0;

	private Button benchButton;

	private DiagnosticsScreen(@Nullable Screen parent, boolean inWorld) {
		super(Component.translatable("screen.radiocraft.diagnostics.title"));
		this.parent = parent;
		this.inWorld = inWorld;
	}

	/** From the Mods list: this game's checks only. */
	public static DiagnosticsScreen clientOnly(@Nullable Screen parent) {
		return new DiagnosticsScreen(parent, Minecraft.getInstance().getConnection() != null);
	}

	/** A packet from the server: opens the screen on its checks, or adds a benchmark or the server log's link to it. */
	public static void receive(CompoundTag data) {
		Minecraft mc = Minecraft.getInstance();
		String kind = data.getString("kind");
		if(kind.equals("checks")) {
			if(open == null || mc.screen != open) {
				open = new DiagnosticsScreen(null, true);
				mc.setScreen(open);
			}
			open.serverChecks = data.getList("checks", Tag.TAG_COMPOUND);
			open.serverMods = data.getString("mods");
			open.serverVersion = data.getString("version");
			open.admin = data.getBoolean("admin");
			open.dedicated = data.getBoolean("dedicated");
			open.rebuild();
			return;
		}
		if(open == null)
			return;
		if(kind.equals("benchmark")) {
			open.serverBench = data;
			open.rebuild();
		}
		else if(kind.equals("serverLog")) {
			open.serverLogUrl = data.contains("url") ? data.getString("url") : null;
			open.serverLogError = data.contains("error") ? data.getString("error") : null;
			open.uploadClient(); // The client's part follows the server's.
		}
	}

	@Override
	protected void init() {
		open = this;
		int y = height - 26;
		int w = 104, gap = 4;
		int x = width / 2 - (w * 4 + gap * 3) / 2;
		benchButton = addRenderableWidget(Button.builder(Component.translatable("screen.radiocraft.diagnostics.benchmark"), b -> startBenchmark())
				.bounds(x, y, w, 20).build());
		benchButton.active = inWorld && benchTicksLeft < 0;
		addRenderableWidget(Button.builder(Component.translatable("screen.radiocraft.diagnostics.copy"), b -> {
			minecraft.keyboardHandler.setClipboard(report());
			status = Component.translatable("screen.radiocraft.diagnostics.copied");
		}).bounds(x + w + gap, y, w, 20).build());
		addRenderableWidget(Button.builder(Component.translatable("screen.radiocraft.diagnostics.upload"), b -> confirmUpload())
				.bounds(x + (w + gap) * 2, y, w, 20).build());
		addRenderableWidget(Button.builder(Component.translatable("screen.radiocraft.diagnostics.done"), b -> onClose())
				.bounds(x + (w + gap) * 3, y, w, 20).build());
		if(admin && inWorld)
			addRenderableWidget(Checkbox.builder(Component.translatable("screen.radiocraft.diagnostics.server_log"), font)
					.pos(x, y - 24).selected(includeServerLog).onValueChange((box, value) -> includeServerLog = value).build());
		if(uploadUrl != null)
			addRenderableWidget(Button.builder(Component.translatable("screen.radiocraft.diagnostics.copy_link"), b -> {
				minecraft.keyboardHandler.setClipboard(uploadUrl);
				status = Component.translatable("screen.radiocraft.diagnostics.link_copied");
			}).bounds(width - 112, y - 24, 104, 20).build());
		rebuild();
	}

	@Override
	public void onClose() {
		open = null;
		minecraft.setScreen(parent);
	}

	// -------------------- WHAT IT SHOWS --------------------

	private void add(String text, int colour) {
		for(FormattedCharSequence line : font.split(Component.literal(text), width - 40)) {
			lines.add(line);
			lineColours.add(colour);
		}
	}

	private static int colourOf(String status) {
		return switch(status) {
			case Diagnostics.OK -> OK_COLOUR;
			case Diagnostics.WARN -> WARN_COLOUR;
			case Diagnostics.FAIL -> FAIL_COLOUR;
			default -> INFO_COLOUR;
		};
	}

	private static String mark(String status) {
		return switch(status) {
			case Diagnostics.OK -> "OK   ";
			case Diagnostics.WARN -> "LOOK ";
			case Diagnostics.FAIL -> "FAIL ";
			default -> "     ";
		};
	}

	/** Lays the text out again (new results, or a resize). */
	private void rebuild() {
		if(font == null)
			return;
		lines.clear();
		lineColours.clear();
		for(String[] verdict : verdicts())
			add(verdict[1], colourOf(verdict[0]));
		add("", TEXT);
		if(!inWorld)
			add(Component.translatable("screen.radiocraft.diagnostics.client_only").getString(), INFO_COLOUR);
		for(String[] check : clientChecks())
			add(mark(check[0]) + check[1] + ": " + check[2], colourOf(check[0]));
		for(Tag tag : serverChecks) {
			CompoundTag check = (CompoundTag)tag;
			add(mark(check.getString("s")) + check.getString("n") + ": " + check.getString("d"), colourOf(check.getString("s")));
		}
		if(serverBench != null) {
			add("", TEXT);
			for(String line : benchLines())
				add(line, TEXT);
		}
		if(uploadUrl != null) {
			add("", TEXT);
			add("Uploaded: " + uploadUrl + " (share this link with the developers)", OK_COLOUR);
		}
		scroll = Math.min(scroll, Math.max(0, lines.size() - visibleLines()));
	}

	private int visibleLines() {
		return Math.max(1, (height - 34 - 30 - (admin || uploadUrl != null ? 24 : 0)) / LINE);
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.render(graphics, mouseX, mouseY, partialTick);
		graphics.drawCenteredString(font, title, width / 2, 10, 0xFFFFFF);
		int top = 28, rows = visibleLines();
		for(int i = 0; i < rows && scroll + i < lines.size(); i++)
			graphics.drawString(font, lines.get(scroll + i), 20, top + i * LINE, lineColours.get(scroll + i));
		if(lines.size() > rows)
			graphics.drawString(font, (scroll + rows < lines.size() ? "v " : "  ") + (scroll > 0 ? "^" : ""), width - 18, top, INFO_COLOUR);
		Component line = benchTicksLeft >= 0 ? Component.translatable("screen.radiocraft.diagnostics.running", (benchTicksLeft + 19) / 20)
				: uploading ? Component.translatable("screen.radiocraft.diagnostics.uploading") : status;
		if(line != null)
			graphics.drawCenteredString(font, line, width / 2, height - 38 - (admin && inWorld ? 24 : 0), 0xFFFF55);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double dx, double dy) {
		scroll = Math.max(0, Math.min(scroll - (int)Math.signum(dy) * 3, Math.max(0, lines.size() - visibleLines())));
		return true;
	}

	@Override
	public boolean isPauseScreen() {
		return false; // The benchmark must keep the game running.
	}

	// -------------------- CHECKS HERE --------------------

	private List<String[]> clientChecks() {
		Minecraft mc = Minecraft.getInstance();
		List<String[]> out = new ArrayList<>();
		int fps = mc.getFps();
		out.add(new String[] { fps < 30 ? Diagnostics.WARN : Diagnostics.OK, "Your game's speed", fps + " frames a second" + (fps < 30 ? " (under 30 feels slow)" : "") });
		Integer ping = ping();
		if(ping != null)
			out.add(new String[] { ping > 250 ? Diagnostics.WARN : Diagnostics.OK, "Connection", ping + " ms to the server" + (ping > 250 ? " (slow: voice will lag)" : "") });
		Runtime rt = Runtime.getRuntime();
		long usedMb = (rt.totalMemory() - rt.freeMemory()) / 1_048_576L, maxMb = rt.maxMemory() / 1_048_576L;
		out.add(new String[] { usedMb > maxMb * 0.9 ? Diagnostics.WARN : Diagnostics.INFO, "Memory", usedMb + " of " + maxMb + " MB in use"
				+ (maxMb < 3000 ? " (give Minecraft at least 4 GB with many mods)" : "") });
		if(!inWorld) {
			int errors = RadiocraftErrorLog.errors(), warnings = RadiocraftErrorLog.warnings();
			out.add(new String[] { errors > 0 ? Diagnostics.FAIL : warnings > 0 ? Diagnostics.WARN : Diagnostics.OK, "Errors",
					errors + " errors and " + warnings + " warnings about RadioCraft in the log since the game started" });
		}
		return out;
	}

	@Nullable
	private static Integer ping() {
		Minecraft mc = Minecraft.getInstance();
		if(mc.getConnection() == null || mc.player == null)
			return null;
		PlayerInfo info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
		return info == null || mc.isLocalServer() ? null : info.getLatency();
	}

	// -------------------- BENCHMARK --------------------

	private void startBenchmark() {
		fpsSamples.clear();
		pingSamples.clear();
		serverBench = null;
		benchTicksLeft = Diagnostics.BENCHMARK_TICKS;
		benchButton.active = false;
		SDiagnosticsPacket.send("benchmark");
		rebuild();
	}

	@Override
	public void tick() {
		if(benchTicksLeft < 0)
			return;
		fpsSamples.add(minecraft.getFps());
		Integer ping = ping();
		if(ping != null)
			pingSamples.add(ping);
		if(--benchTicksLeft < 0) {
			benchButton.active = true;
			SDiagnosticsPacket.send("checks"); // Fresh checks with the benchmark.
			rebuild();
		}
	}

	private static double mean(List<Integer> values) {
		return values.isEmpty() ? 0.0D : values.stream().mapToInt(Integer::intValue).average().orElse(0.0D);
	}

	private List<String> benchLines() {
		List<String> out = new ArrayList<>();
		out.add("Benchmark (10 s):");
		if(serverBench != null) {
			out.add(String.format(Locale.ROOT, "  Server: %.1f ms a tick on average, %.1f ms at worst", serverBench.getDouble("msptMean"), serverBench.getDouble("msptWorst")));
			out.add(String.format(Locale.ROOT, "  RadioCraft's share: %.2f ms a tick", serverBench.getDouble("radiocraftMs")));
			ListTag top = serverBench.getList("radiocraftTop", Tag.TAG_STRING);
			for(Tag tag : top)
				out.add("    " + tag.getAsString());
			out.add(String.format(Locale.ROOT, "  One radio path: %.0f us through the blocks, %s to encode 20 ms of voice", serverBench.getDouble("rfMicros"),
					serverBench.contains("opusMicros") ? String.format(Locale.ROOT, "%.0f us", serverBench.getDouble("opusMicros")) : "no voice chat"));
		}
		if(!fpsSamples.isEmpty())
			out.add(String.format(Locale.ROOT, "  Your game: %.0f frames a second on average, %d at worst", mean(fpsSamples),
					fpsSamples.stream().mapToInt(Integer::intValue).min().orElse(0)));
		if(!pingSamples.isEmpty())
			out.add(String.format(Locale.ROOT, "  Connection: %.0f ms on average, %d at worst", mean(pingSamples), pingSamples.stream().mapToInt(Integer::intValue).max().orElse(0)));
		return out;
	}

	/** The plain answer at the top: what, if anything, is wrong. {status, text} pairs. */
	private List<String[]> verdicts() {
		List<String[]> out = new ArrayList<>();
		if(benchTicksLeft >= 0)
			out.add(new String[] { Diagnostics.INFO, "Measuring... keep playing normally for ten seconds." });
		if(serverBench != null && benchTicksLeft < 0) {
			double mspt = serverBench.getDouble("msptMean"), worst = serverBench.getDouble("msptWorst"), ours = serverBench.getDouble("radiocraftMs");
			if(mspt > Diagnostics.LAG_MS)
				out.add(new String[] { Diagnostics.FAIL, String.format(Locale.ROOT, "The server is lagging: %.0f ms a tick (50 is the most). ", mspt)
						+ (ours > mspt * 0.5D ? String.format(Locale.ROOT, "RadioCraft is most of it (%.0f ms): please upload this report for the developers.", ours)
						: String.format(Locale.ROOT, "RadioCraft takes only %.1f ms of it, so the lag is elsewhere: another mod, or the server's computer.", ours)) });
			else if(worst > 250.0D)
				out.add(new String[] { Diagnostics.WARN, String.format(Locale.ROOT, "The server is fine on average but froze for %.0f ms at least once (a lag spike).", worst) });
			if(serverBench.getDouble("rfMicros") > 3000.0D || serverBench.getDouble("opusMicros") > 5000.0D)
				out.add(new String[] { Diagnostics.WARN, "RadioCraft's radio sums are slow on this server: another mod may be slowing them, or the server's computer is slow." });
			if(!fpsSamples.isEmpty() && mean(fpsSamples) < 30.0D)
				out.add(new String[] { Diagnostics.WARN, String.format(Locale.ROOT, "Your game is slow: %.0f frames a second. Lower the render distance or graphics settings.", mean(fpsSamples)) });
			if(!pingSamples.isEmpty() && mean(pingSamples) > 250.0D)
				out.add(new String[] { Diagnostics.WARN, String.format(Locale.ROOT, "Your connection to the server is slow (%.0f ms): voice on radios will lag.", mean(pingSamples)) });
		}
		for(Tag tag : serverChecks) {
			CompoundTag check = (CompoundTag)tag;
			if(check.getString("s").equals(Diagnostics.FAIL))
				out.add(new String[] { Diagnostics.FAIL, check.getString("n") + ": " + check.getString("d") });
		}
		if(out.isEmpty())
			out.add(serverBench != null ? new String[] { Diagnostics.OK, "All fine: no lag and nothing broken found." }
					: new String[] { Diagnostics.INFO, inWorld ? "Run the benchmark to check for lag." : "Nothing broken found in this game." });
		return out;
	}

	// -------------------- REPORT AND UPLOAD --------------------

	/** Everything for the developers, as text. */
	private String report() {
		StringBuilder sb = new StringBuilder();
		sb.append("RadioCraft Diagnostics report, ").append(ZonedDateTime.now().format(DateTimeFormatter.RFC_1123_DATE_TIME)).append('\n');
		sb.append("RadioCraft ").append(Diagnostics.modVersion()).append(serverVersion.isEmpty() ? "" : " (server " + serverVersion + ")")
				.append(", Minecraft ").append(net.minecraft.SharedConstants.getCurrentVersion().getName())
				.append(", NeoForge ").append(ModList.get().getModContainerById("neoforge").map(c -> c.getModInfo().getVersion().toString()).orElse("?"))
				.append(", ").append(inWorld ? (dedicated ? "on a server" : "single player or LAN") : "not in a world").append('\n');
		sb.append("Java ").append(System.getProperty("java.version")).append(", ").append(System.getProperty("os.name")).append(", ")
				.append(GlUtil.getRenderer()).append('\n');
		if(serverLogUrl != null)
			sb.append("Server log: ").append(serverLogUrl).append('\n');
		else if(serverLogError != null)
			sb.append("Server log: not uploaded (").append(serverLogError).append(")\n");
		sb.append("\n== What it found ==\n");
		for(String[] verdict : verdicts())
			sb.append(verdict[0].toUpperCase(Locale.ROOT)).append(": ").append(verdict[1]).append('\n');
		sb.append("\n== Checks ==\n");
		for(String[] check : clientChecks())
			sb.append(mark(check[0])).append(check[1]).append(": ").append(check[2]).append('\n');
		for(Tag tag : serverChecks) {
			CompoundTag check = (CompoundTag)tag;
			sb.append(mark(check.getString("s"))).append(check.getString("n")).append(": ").append(check.getString("d")).append('\n');
		}
		if(serverBench != null || !fpsSamples.isEmpty()) {
			sb.append('\n');
			for(String line : benchLines())
				sb.append(line).append('\n');
		}
		sb.append("\n== RadioCraft warnings and errors (this game) ==\n");
		List<String> errors = RadiocraftErrorLog.lines();
		sb.append(errors.isEmpty() ? "none\n" : String.join("\n", errors) + "\n");
		sb.append("\n== Mods in this game ==\n").append(Diagnostics.modList()).append('\n');
		if(!serverMods.isEmpty() && dedicated)
			sb.append("\n== Mods on the server ==\n").append(serverMods).append('\n');
		return sb.toString();
	}

	private void confirmUpload() {
		if(uploading)
			return;
		minecraft.setScreen(new ConfirmScreen(yes -> {
			minecraft.setScreen(this);
			if(yes)
				startUpload();
		}, Component.translatable("screen.radiocraft.diagnostics.confirm_title"), Component.translatable("screen.radiocraft.diagnostics.confirm_body")));
	}

	private void startUpload() {
		uploading = true;
		uploadUrl = null;
		status = null;
		serverLogUrl = null;
		serverLogError = null;
		if(admin && inWorld && includeServerLog)
			SDiagnosticsPacket.send("serverLog"); // Then the client's, when its link comes back (receive).
		else
			uploadClient();
	}

	/** Uploads the report and this game's log. */
	private void uploadClient() {
		if(!uploading)
			return;
		String text = report() + "\n\n===== This game's latest.log =====\n"
				+ McLogs.tail(Minecraft.getInstance().gameDirectory.toPath().resolve("logs/latest.log"), McLogs.MAX_LOG_LINES);
		McLogs.upload(text).whenComplete((url, error) -> Minecraft.getInstance().execute(() -> {
			uploading = false;
			if(error != null)
				status = Component.translatable("screen.radiocraft.diagnostics.upload_failed",
						String.valueOf(error.getCause() != null ? error.getCause().getMessage() : error.getMessage())).withStyle(ChatFormatting.RED);
			else {
				uploadUrl = url;
				minecraft.keyboardHandler.setClipboard(url);
				status = Component.translatable("screen.radiocraft.diagnostics.uploaded");
			}
			if(minecraft.screen == this)
				rebuildWidgets(); // The Copy link button.
		}));
	}

}
