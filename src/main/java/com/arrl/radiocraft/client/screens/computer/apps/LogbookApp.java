package com.arrl.radiocraft.client.screens.computer.apps;

import com.arrl.radiocraft.client.screens.computer.ComputerSession;
import com.arrl.radiocraft.client.screens.computer.Dos;
import com.arrl.radiocraft.client.screens.computer.DosApp;
import com.arrl.radiocraft.client.screens.computer.DosColours;
import com.arrl.radiocraft.client.screens.computer.DosDialog;
import com.arrl.radiocraft.client.screens.computer.DosFilePicker;
import com.arrl.radiocraft.client.screens.computer.DosFormDialog;
import com.arrl.radiocraft.client.screens.computer.DosInput;
import com.arrl.radiocraft.client.screens.computer.DosList;
import com.arrl.radiocraft.client.screens.computer.DosMenuBar;
import com.arrl.radiocraft.client.screens.computer.DosPickDialog;
import com.arrl.radiocraft.client.screens.computer.TextGrid;
import com.arrl.radiocraft.common.computer.ComputerApp;
import com.arrl.radiocraft.common.computer.ComputerFileFormats;
import com.arrl.radiocraft.common.computer.ComputerStorage;
import com.arrl.radiocraft.common.computer.FrequencyList;
import com.arrl.radiocraft.common.computer.Logbook;
import com.arrl.radiocraft.common.radio.weather.WeatherReports;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * LOGBOOK, the station log (1.12 step 6): the contacts in a {@code .LOG} file, newest at the bottom as a paper log
 * runs, each with the UTC date and time, call, frequency, mode, the reports sent and received and notes. Changes are
 * saved at once (a log is never left unsaved). Ins adds a contact (date and time filled in), Enter edits one, Del
 * deletes one, F6 fills a new contact from a station a wired radio heard lately (call, frequency, mode and a report),
 * F3 opens another log, F4 starts a new one, F7 writes the log out as an ADIF file ({@code .ADI}) for real logging
 * programs. Opens {@code LOGBOOK.LOG} to start.
 * <p>
 * 2026-11-21: it opens the player's <b>own log</b> to start (kept by the server, the one the Logbook item shows and
 * verified contacts go in by themselves): every change goes to the server, and the log is read again when it changes
 * elsewhere (looked at every few seconds). F3 still opens a log file, F8 goes back to the player's own. F5 fills out a
 * QSL card for the contact picked from one of the QSL Designer's templates and prints it on the scanner. The column
 * after the grid marks a contact the server verified (V) and one a QSL card went out for (Q); VOTA references show
 * before the notes.
 */
public final class LogbookApp extends DosApp {

	public static final String DEFAULT_FILE = "LOGBOOK.LOG";
	/**
	 * The player's own log as a file name (2026-11-25, the maintainer: the default log should be a file that already
	 * exists): listed first when opening a log, here and in Awards. It is kept by the server, not on this computer.
	 */
	public static final String MY_FILE = "MYLOG.LOG";

	/** True if {@code name} is the player's own log ({@link #MY_FILE}). */
	public static boolean isMine(String name) {
		return MY_FILE.equals(ComputerStorage.normalise(name));
	}

	/** The Open dialog for logs: the player's own log first, then the computer's .LOG files. */
	public static DosFilePicker logPicker(ComputerSession session, String title, java.util.function.Consumer<String> chosen) {
		return new DosFilePicker(session, title, ComputerFileFormats.LOG, chosen).first(MY_FILE, Dos.tr("logbook.mine_note"));
	}
	private static final int LIST_ROW = 3, LIST_ROWS = 19;

	/** How often the player's own log is looked at for changes made elsewhere. */
	private static final long POLL_MS = 4000L;

	private Logbook log = new Logbook();
	private String fileName = DEFAULT_FILE;
	private final DosList list = new DosList();
	private boolean loaded = false;
	/** Showing the player's own log, not a file. */
	private boolean mine = false;
	/** Showing the player's club's shared log (Open Parties and Claims, 2026-11-29): read only. */
	private boolean club = false;
	public static final String CLUB_FILE = "CLUB.LOG";
	private int version = -1;
	private String ref = "";
	private long lastPoll = 0L;
	private boolean polling = false;

	public LogbookApp(ComputerSession session, ComputerApp app) {
		super(session, app);
		list.onActivate(this::edit);
		setMenuBar(new DosMenuBar(List.of( // 2026-11-12: each item does what its key does.
				new DosMenuBar.Menu(Dos.tr("menu.file"), List.of(
						item("menu.logbook.new_log", "F4", GLFW.GLFW_KEY_F4).when(() -> loaded),
						item("menu.logbook.my_log", "F8", GLFW.GLFW_KEY_F8).when(() -> loaded && !mine),
						item("menu.logbook.club_log", "F9", GLFW.GLFW_KEY_F9).when(() -> loaded && !club),
						item("menu.logbook.open_log", "F3", GLFW.GLFW_KEY_F3).when(() -> loaded),
						item("menu.logbook.export", "F7", GLFW.GLFW_KEY_F7).when(() -> loaded),
						item("menu.exit", "Esc", GLFW.GLFW_KEY_ESCAPE))),
				new DosMenuBar.Menu(Dos.tr("menu.edit"), List.of(
						item("menu.logbook.add", "Ins", GLFW.GLFW_KEY_INSERT).when(() -> loaded),
						item("menu.logbook.from_radio", "F6", GLFW.GLFW_KEY_F6).when(() -> loaded),
						item("menu.logbook.edit", "Enter", () -> edit(list.selected())).when(() -> loaded && list.selected() >= 0),
						item("menu.logbook.qsl", "F5", GLFW.GLFW_KEY_F5).when(() -> loaded && list.selected() >= 0),
						item("menu.delete", "Del", GLFW.GLFW_KEY_DELETE).when(() -> loaded && list.selected() >= 0))))));
	}

	@Override
	public void opened() {
		loadMine(-1);
	}

	@Override
	public void openFile(String name) {
		load(name, false);
	}

	/** FT8 logged a contact into a log file (computer batch 3B): if it is the one open, read it again. */
	@Override
	public void event(String kind, CompoundTag data) {
		if(!kind.equals("reload") || !loaded)
			return;
		if(mine && data.getString("file").isEmpty())
			loadMine(list.selected());
		else if(!mine && data.getString("file").equals(fileName))
			load(fileName, true);
	}

	// -------------------- THE PLAYER'S OWN LOG --------------------

	/** Reads the player's own log from the server, keeping row {@code select} picked (-1: the newest). */
	private void loadMine(int select) {
		session.app(app, "mine", new CompoundTag(), response -> {
			if(!response.ok()) {
				showError(response);
				return;
			}
			CompoundTag data = response.data();
			int capacity = Math.max(1, data.getInt("capacity"));
			CompoundTag tag = ComputerFileFormats.nbt(data.getByteArray("log"));
			log = tag == null ? new Logbook(capacity) : Logbook.fromTag(tag, capacity);
			version = data.getInt("version");
			ref = data.getString("ref");
			boolean first = !mine || !loaded;
			mine = true;
			club = false;
			loaded = true;
			rebuild();
			list.select(select >= 0 && select < log.size() ? select : log.size() - 1);
			int unseen = data.getInt("unseen");
			if(unseen > 0)
				session.message(Dos.tr("logbook.new_since", unseen), false);
			else if(first)
				session.message(Dos.tr("logbook.opened_mine", log.size()), false);
		});
	}

	/** Looks every few seconds whether the player's own log changed elsewhere (a contact went in, the Logbook item). */
	private void poll(long now) {
		if(!mine || !loaded || polling || hasDialog() || now - lastPoll < POLL_MS)
			return;
		lastPoll = now;
		polling = true;
		session.app(app, "mine.version", new CompoundTag(), response -> {
			polling = false;
			if(response.ok() && response.data().getInt("version") != version)
				loadMine(list.selected());
		});
	}

	/** Sends a change of the player's own log; reads it again after (the server's copy is the log). */
	private void sendMine(String action, int index, Logbook.Entry old, Logbook.Entry entry) {
		CompoundTag data = new CompoundTag();
		data.putInt("index", index);
		if(old != null)
			data.put("old", old.toTag());
		if(entry != null)
			data.put("entry", entry.toTag());
		session.app(app, action, data, response -> {
			if(!response.ok()) {
				if("log_changed".equals(response.error()))
					session.message(Dos.tr("logbook.changed"), true);
				else
					showError(response);
			}
			loadMine(index);
		});
	}

	// -------------------- THE FILE --------------------

	/** Reads {@code name}; a missing one is a new, empty log if {@code missingIsNew}. */
	private void load(String name, boolean missingIsNew) {
		if(isMine(name)) {
			loadMine(-1);
			return;
		}
		session.files().read(name, response -> {
			if(!response.ok()) {
				if(missingIsNew && "not_found".equals(response.error())) {
					log = new Logbook();
					mine = false;
					fileName = ComputerStorage.normalise(name);
					loaded = true;
					rebuild();
				}
				else
					showError(response);
				return;
			}
			CompoundTag tag = ComputerFileFormats.nbt(response.data().getByteArray("data"));
			if(tag == null) {
				session.message(Dos.tr("err.bad_contents"), true);
				return;
			}
			log = Logbook.fromTag(tag);
			fileName = ComputerStorage.normalise(name);
			mine = false;
			club = false;
			loaded = true;
			rebuild();
			list.select(log.size() - 1);
			session.message(Dos.tr("logbook.opened", fileName, log.size()), false);
		});
	}

	// -------------------- THE CLUB'S LOG --------------------

	/** Reads the club's shared log from the server (the player's party's, with Open Parties and Claims). */
	private void loadClub() {
		session.app(app, "club", new CompoundTag(), response -> {
			if(!response.ok()) {
				if("no_club".equals(response.error()))
					session.message(Dos.tr("logbook.no_club"), true);
				else
					showError(response);
				return;
			}
			CompoundTag data = response.data();
			CompoundTag tag = ComputerFileFormats.nbt(data.getByteArray("log"));
			int capacity = Math.max(1, data.getInt("capacity"));
			log = tag == null ? new Logbook(capacity) : Logbook.fromTag(tag, capacity);
			fileName = CLUB_FILE;
			mine = false;
			club = true;
			loaded = true;
			rebuild();
			list.select(log.size() - 1);
			session.message(Dos.tr("logbook.opened_club", data.getString("club"), log.size()), false);
		});
	}

	private void save() {
		if(club) { // Read only: members' contacts go in by themselves; a change made here is put back.
			session.message(Dos.tr("logbook.club_read_only"), true);
			loadClub();
			return;
		}
		String name = fileName;
		session.files().write(name, ComputerFileFormats.nbt(log.toTag()), response -> {
			if(!response.ok())
				showError(response);
		});
	}

	private void rebuild() {
		List<String> lines = new ArrayList<>();
		for(Logbook.Entry entry : log.entries())
			lines.add(line(entry));
		list.setItems(lines);
	}

	/** One contact as a list row: date, UTC, call, MHz, mode, sent, received, grid, marks, VOTA references and notes. */
	private static String line(Logbook.Entry entry) {
		return String.format(Locale.ROOT, "%-10s %-4s %-10s %10s %-5s %-4s %-4s %-4s %-2s %s", entry.date(), entry.time(), entry.call(),
				entry.frequencyMhz() > 0.0D ? FrequencyList.mhz(entry.frequencyMhz()) : "", entry.mode(), entry.rstSent(), entry.rstReceived(),
				entry.where().grid(), marks(entry), refs(entry) + entry.notes());
	}

	/** "V" verified by the server, "Q" a QSL card sent. */
	public static String marks(Logbook.Entry entry) {
		return (entry.verified() ? "V" : "") + (entry.qslSent() ? "Q" : "");
	}

	/** "[VOTA-0042] " when the other station was in a village, "[@VOTA-0007] " when this one was; "" if neither. */
	public static String refs(Logbook.Entry entry) {
		String out = "";
		if(!entry.theirRef().isEmpty())
			out += "[" + entry.theirRef() + "] ";
		if(!entry.myRef().isEmpty())
			out += "[@" + entry.myRef() + "] ";
		return out;
	}

	// -------------------- CONTACTS --------------------

	/** The form for a contact; {@code index} -1 adds it. */
	private void form(String title, int index, Logbook.Entry entry) {
		List<DosFormDialog.Field> fields = List.of(
				new DosFormDialog.Field(Dos.tr("logbook.call"), new DosInput(entry.call(), Logbook.CALL_MAX, c -> Character.isLetterOrDigit(c) && c < 128 || c == '/')),
				new DosFormDialog.Field(Dos.tr("logbook.date"), new DosInput(Logbook.utcDate(entry.utcMillis()), 10, c -> c >= '0' && c <= '9' || c == '-')),
				new DosFormDialog.Field(Dos.tr("logbook.time"), new DosInput(Logbook.utcTime(entry.utcMillis()), 5, c -> c >= '0' && c <= '9' || c == ':')),
				new DosFormDialog.Field(Dos.tr("logbook.freq"), new DosInput(entry.frequencyMhz() > 0.0D ? FrequencyList.mhz(entry.frequencyMhz()) : "", 12, c -> c >= '0' && c <= '9' || c == '.')),
				new DosFormDialog.Field(Dos.tr("logbook.mode"), new DosInput(entry.mode(), Logbook.MODE_MAX)),
				new DosFormDialog.Field(Dos.tr("logbook.sent"), new DosInput(entry.rstSent(), Logbook.RST_MAX, c -> c >= '0' && c <= '9')),
				new DosFormDialog.Field(Dos.tr("logbook.rcvd"), new DosInput(entry.rstReceived(), Logbook.RST_MAX, c -> c >= '0' && c <= '9')),
				new DosFormDialog.Field(Dos.tr("logbook.grid"), new DosInput(entry.where().grid(), 4, c -> Character.isLetterOrDigit(c) && c < 128)),
				new DosFormDialog.Field(Dos.tr("logbook.notes"), new DosInput(entry.notes(), Logbook.NOTES_MAX)));
		showDialog(new DosFormDialog(title, Dos.tr("logbook.form_hint"), fields, values -> {
			String call = values.get(0).strip();
			if(call.isEmpty())
				return Dos.tr("logbook.need_call");
			long utc = Logbook.parseUtc(values.get(1), values.get(2));
			if(utc < 0L)
				return Dos.tr("logbook.bad_time");
			double mhz = FrequencyList.parseMhz(values.get(3));
			if(mhz < 0.0D)
				return Dos.tr("logbook.bad_freq");
			String grid = values.get(7).strip().toUpperCase(Locale.ROOT);
			if(!grid.isEmpty() && !com.arrl.radiocraft.common.radio.ft8.Ft8.isGrid(grid))
				return Dos.tr("logbook.bad_grid");
			// A grid typed over the one the station's position gave starts afresh (computer batch 3C: the Awards' biome).
			Logbook.Where where = grid.equals(entry.where().grid()) ? entry.where() : Logbook.Where.grid(grid);
			Logbook.Entry made = new Logbook.Entry(utc, entry.gameTime(), call, mhz, values.get(4), values.get(5), values.get(6), values.get(8), where,
					entry.flags(), entry.myRef(), entry.theirRef());
			if(mine) {
				if(index < 0 && log.size() >= log.capacity())
					return Dos.tr("logbook.full_mine", log.capacity());
				int before = log.countWith(made.call()) - (index >= 0 && log.get(index).call().equals(made.call()) ? 1 : 0);
				sendMine(index < 0 ? "mine.add" : "mine.edit", index, index < 0 ? null : log.get(index), made);
				session.message(before > 0 ? Dos.tr("logbook.worked_before", made.call(), before) : Dos.tr("logbook.logged", made.call()), false);
				return null;
			}
			if(index < 0) {
				if(!log.add(made))
					return Dos.tr("logbook.full", log.capacity());
			}
			else
				log.set(index, made);
			rebuild();
			list.select(log.entries().indexOf(made));
			save();
			int before = log.countWith(made.call()) - 1;
			session.message(before > 0 ? Dos.tr("logbook.worked_before", made.call(), before) : Dos.tr("logbook.logged", made.call()), false);
			return null;
		}));
	}

	/** A new contact now (UTC), with the game's day and time, and {@code call}, {@code mhz}, {@code mode} and report filled in. */
	private Logbook.Entry fresh(String call, double mhz, String mode, String rstReceived) {
		String game = Minecraft.getInstance().level == null ? "" : WeatherReports.timestamp(Minecraft.getInstance().level.getDayTime());
		String sent = mode.equals("CW") ? "599" : "59";
		return new Logbook.Entry(System.currentTimeMillis(), game, call, mhz, mode, sent, rstReceived, "");
	}

	private void add() {
		form(Dos.tr("logbook.add_title"), -1, fresh("", 0.0D, "USB", ""));
	}

	private void edit(int index) {
		if(index >= 0 && index < log.size())
			form(Dos.tr("logbook.edit_title"), index, log.get(index));
	}

	private void delete() {
		int index = list.selected();
		if(index < 0)
			return;
		Logbook.Entry entry = log.get(index);
		showDialog(DosDialog.confirm(Dos.tr("logbook.delete_title"), Dos.tr("logbook.delete", entry.call(), entry.date()), () -> {
			if(mine) {
				sendMine("mine.remove", index, entry, null);
				return;
			}
			log.remove(index);
			rebuild();
			save();
		}));
	}

	/** Asks the wired radios who they heard, and fills a new contact from the one picked. */
	private void fromRadio() {
		session.app(app, "heard", new CompoundTag(), response -> {
			if(!response.ok()) {
				showError(response);
				return;
			}
			ListTag stations = response.data().getList("stations", Tag.TAG_COMPOUND);
			if(stations.isEmpty()) {
				session.message(response.data().getInt("radios") == 0 ? Dos.tr("logbook.no_radios") : Dos.tr("logbook.nobody_heard"), true);
				return;
			}
			List<String> lines = new ArrayList<>();
			for(int i = 0; i < stations.size(); i++) {
				CompoundTag s = stations.getCompound(i);
				lines.add(String.format(Locale.ROOT, "%-10s %10s %-4s %-3s %s", s.getString("call"), FrequencyList.mhz(s.getDouble("mhz")),
						s.getString("mode"), s.getString("rst"), ago(s.getLong("ago"))));
			}
			showDialog(new DosPickDialog(Dos.tr("logbook.heard_title"), Dos.tr("logbook.heard_hint"), lines, index -> {
				CompoundTag s = stations.getCompound(index);
				String player = s.getString("player");
				Logbook.Entry entry = fresh(s.getString("call"), s.getDouble("mhz"), s.getString("mode"), s.getString("rst"));
				if(!player.isEmpty() && !player.equalsIgnoreCase(s.getString("call")))
					entry = new Logbook.Entry(entry.utcMillis(), entry.gameTime(), entry.call(), entry.frequencyMhz(), entry.mode(), entry.rstSent(),
							entry.rstReceived(), Dos.tr("logbook.op", player) + " " + I18n.get(s.getString("radio")));
				if(s.contains("where", Tag.TAG_COMPOUND))
					entry = entry.withWhere(Logbook.Where.fromTag(s.getCompound("where")));
				form(Dos.tr("logbook.add_title"), -1, entry);
			}));
		});
	}

	/** F5: a QSL card for the contact picked, from a template the player picks, printed on the scanner. */
	private void fillQsl() {
		int index = list.selected();
		if(index < 0 || index >= log.size())
			return;
		Logbook.Entry entry = log.get(index);
		session.app(app, "qsl.templates", new CompoundTag(), response -> {
			if(!response.ok()) {
				showError(response);
				return;
			}
			ListTag templates = response.data().getList("templates", Tag.TAG_COMPOUND);
			if(templates.isEmpty()) {
				session.message(Dos.tr("logbook.qsl_no_templates"), true);
				return;
			}
			List<String> lines = new ArrayList<>();
			for(int i = 0; i < templates.size(); i++) {
				CompoundTag t = templates.getCompound(i);
				lines.add(String.format(Locale.ROOT, "%-12s %s", t.getString("name"), t.getString("call").isEmpty() ? Dos.tr("logbook.qsl_any_call") : t.getString("call")));
			}
			showDialog(new DosPickDialog(Dos.tr("logbook.qsl_title"), Dos.tr("logbook.qsl_hint", entry.call()), lines, picked -> {
				CompoundTag data = new CompoundTag();
				data.putString("name", templates.getCompound(picked).getString("name"));
				data.put("entry", entry.toTag());
				data.putInt("index", index);
				data.putBoolean("mine", mine);
				session.app(app, "qsl.fill", data, printed -> {
					if(!printed.ok()) {
						showError(printed);
						return;
					}
					session.message(Dos.tr("logbook.qsl_printed", entry.call()), false);
					if(mine)
						loadMine(index);
					else if(!entry.qslSent()) { // A log file: marked here and saved.
						log.set(index, entry.withFlags(entry.flags() | Logbook.QSL_SENT));
						rebuild();
						list.select(index);
						save();
					}
				});
			}));
		});
	}

	private static String ago(long seconds) {
		return seconds < 90 ? Dos.tr("logbook.ago_s", seconds) : Dos.tr("logbook.ago_m", Math.round(seconds / 60.0D));
	}

	private void exportAdif() {
		String base = fileName.contains(".") ? fileName.substring(0, fileName.indexOf('.')) : fileName;
		String name = ComputerStorage.suggest(base, ComputerFileFormats.ADIF);
		session.files().writeText(name, log.adif("1.12"), response -> {
			if(response.ok())
				session.message(Dos.tr("logbook.exported", name, log.size()), false);
			else
				showError(response);
		});
	}

	private void newLog() {
		showDialog(DosDialog.ask(Dos.tr("logbook.new_title"), Dos.tr("logbook.new"), DosInput.fileName(""), typed -> {
			String name = ComputerStorage.suggest(typed, ComputerFileFormats.LOG);
			if(isMine(name)) {
				session.message(Dos.tr("logbook.exists", name), true);
				return;
			}
			session.files().read(name, response -> {
				if(response.ok()) {
					session.message(Dos.tr("logbook.exists", name), true);
					return;
				}
				log = new Logbook();
				fileName = name;
				mine = false;
				rebuild();
				save();
				session.message(Dos.tr("logbook.created", name), false);
			});
		}));
	}

	// -------------------- DRAWING --------------------

	@Override
	public void render(TextGrid g, long now) {
		poll(now);
		String title = !mine ? fileName : ref.isEmpty() ? MY_FILE : Dos.tr("logbook.my_log_at", MY_FILE, ref);
		Dos.frame(g, Dos.tr("logbook.title", title), Dos.tr("logbook.keys"));
		int bg = DosColours.BODY_BG;
		g.put(1, 1, String.format(Locale.ROOT, "%-10s %-4s %-10s %10s %-5s %-4s %-4s %-4s %-2s %s", Dos.tr("logbook.col.date"), Dos.tr("logbook.col.utc"),
				Dos.tr("logbook.col.call"), Dos.tr("logbook.col.mhz"), Dos.tr("logbook.col.mode"), Dos.tr("logbook.col.sent"), Dos.tr("logbook.col.rcvd"),
				Dos.tr("logbook.col.grid"), "", Dos.tr("logbook.col.notes")), DosColours.YELLOW, bg);
		g.hline(1, 2, TextGrid.COLS - 2, TextGrid.H, DosColours.BODY_FG, bg);
		if(!loaded)
			g.put(2, LIST_ROW, Dos.tr("files.reading"), DosColours.TEXT_FG, bg);
		else if(list.isEmpty())
			g.put(2, LIST_ROW, Dos.tr("logbook.empty"), DosColours.TEXT_FG, bg);
		else
			list.render(g, 1, LIST_ROW, TextGrid.COLS - 2, LIST_ROWS, DosColours.TEXT_FG, bg, !hasDialog());
		String message = session.message();
		String status = Dos.tr("logbook.status", log.size(), log.capacity());
		g.putField(0, 23, " " + (message.isEmpty() ? status : message), TextGrid.COLS,
				!message.isEmpty() && session.messageIsError() ? DosColours.RED : DosColours.BLACK, DosColours.LIGHT_GREY);
	}

	// -------------------- INPUT --------------------

	@Override
	protected boolean onKey(int key, int scanCode, int modifiers) {
		if(!loaded)
			return false;
		switch(key) {
			case GLFW.GLFW_KEY_INSERT -> add();
			case GLFW.GLFW_KEY_DELETE -> delete();
			case GLFW.GLFW_KEY_F3 -> showDialog(logPicker(session, Dos.tr("logbook.open_title"), name -> load(name, false)));
			case GLFW.GLFW_KEY_F4 -> newLog();
			case GLFW.GLFW_KEY_F5 -> fillQsl();
			case GLFW.GLFW_KEY_F8 -> {
				if(!mine)
					loadMine(-1);
			}
			case GLFW.GLFW_KEY_F9 -> {
				if(!club)
					loadClub();
			}
			case GLFW.GLFW_KEY_F6 -> fromRadio();
			case GLFW.GLFW_KEY_F7 -> exportAdif();
			default -> {
				return list.keyPressed(key);
			}
		}
		return true;
	}

	@Override
	protected boolean onClick(int col, int row, int button) {
		return list.mouseClicked(col, row);
	}

	@Override
	protected boolean onScroll(int col, int row, double amount) {
		return list.mouseScrolled(col, row, amount);
	}
}
