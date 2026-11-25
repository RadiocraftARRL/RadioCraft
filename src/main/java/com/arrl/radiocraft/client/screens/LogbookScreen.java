package com.arrl.radiocraft.client.screens;

import com.arrl.radiocraft.common.computer.FrequencyList;
import com.arrl.radiocraft.common.computer.Logbook;
import com.arrl.radiocraft.common.network.serverbound.SLogbookPacket;
import com.arrl.radiocraft.common.radio.ft8.Ft8;
import com.arrl.radiocraft.common.radio.weather.WeatherReports;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The Logbook item's screen (2026-11-21): an open paper log, a ruled page of contacts across the spread (newest first:
 * the UTC date and time, call, MHz, mode, the reports sent and received, V for verified by the server and Q for a QSL
 * card sent, and the VOTA village the other station was in), the one picked written out underneath (notes, where
 * they were). Pages turn with the arrows; the owner can add a contact by hand, edit and delete one, and write a QSL
 * card for it on a blank card they carry. It looks again every few seconds, so a contact that goes in by itself shows.
 * Everything comes from the server ({@link SLogbookPacket}); nothing is kept on the item.
 */
public class LogbookScreen extends Screen {

	private static final String KEY = "screen.radiocraft.logbook.";
	private static final int W = 380, H = 206, ROW_H = 11, TOP = 30;
	private static final int COVER = 0xFFA4502A, COVER_EDGE = 0xFF6E3218, PAPER = 0xFFEDE6CC, RULE = 0xFFB8C4D8, MARGIN = 0xFFD89090;
	private static final int TEXT = 0xFF2A2A2A, PENCIL = 0xFF34405A, DIM = 0xFF807860, PICKED = 0x5590A8D0;
	/** Columns, from the page's left edge. */
	private static final int[] COLS = { 0, 58, 86, 150, 204, 238, 262, 286, 300 };
	private static final int POLL_TICKS = 60;

	private CompoundTag data;
	private final List<Logbook.Entry> rows = new ArrayList<>();
	private final List<Integer> indices = new ArrayList<>();
	private int picked = -1;
	private int left, top;
	private int ticks;
	private boolean deleteArmed;
	private Component flash = Component.empty();
	/** The form for adding or editing a contact, or null. */
	private List<EditBox> form;
	private int formIndex = -1;
	private Logbook.Entry formOld;

	private LogbookScreen(CompoundTag data) {
		super(Component.translatable(KEY + "title"));
		this.data = data;
	}

	/** A page came from the server: opens the book, or turns it. */
	public static void receive(CompoundTag data) {
		Minecraft mc = Minecraft.getInstance();
		if(mc.screen instanceof LogbookScreen open)
			open.update(data);
		else
			mc.setScreen(new LogbookScreen(data));
	}

	private void update(CompoundTag next) {
		boolean samePage = data.getInt("page") == next.getInt("page");
		Logbook.Entry was = picked >= 0 && picked < rows.size() ? rows.get(picked) : null;
		data = next;
		readRows();
		picked = was != null && samePage ? rows.indexOf(was) : picked >= rows.size() ? rows.size() - 1 : picked;
		showMessage();
		if(form == null)
			rebuildWidgets();
	}

	private void readRows() {
		rows.clear();
		indices.clear();
		ListTag list = data.getList("rows", Tag.TAG_COMPOUND);
		for(int i = 0; i < list.size(); i++) {
			rows.add(Logbook.Entry.fromTag(list.getCompound(i)));
			indices.add(list.getCompound(i).getInt("i"));
		}
	}

	private void showMessage() {
		String message = data.getString("message");
		if(!message.isEmpty())
			flash = Component.translatable(KEY + "msg." + message);
		else if(data.getInt("unseen") > 0)
			flash = Component.translatable(KEY + "unseen", data.getInt("unseen"));
	}

	private InteractionHand hand() {
		return data.getBoolean("offHand") ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
	}

	private boolean editable() {
		return data.getBoolean("editable");
	}

	@Override
	protected void init() {
		left = (width - W) / 2;
		top = Math.max(4, (height - H - 24) / 2);
		if(rows.isEmpty() && !data.getList("rows", Tag.TAG_COMPOUND).isEmpty()) {
			readRows();
			showMessage();
		}
		if(form != null) {
			initForm();
			return;
		}
		int y = top + H + 4, x = left;
		int page = data.getInt("page"), pages = data.getInt("pages");
		addRenderableWidget(Button.builder(Component.literal("<"), b -> turn(page + 1)).bounds(x, y, 20, 20).build()).active = page + 1 < pages;
		addRenderableWidget(Button.builder(Component.literal(">"), b -> turn(page - 1)).bounds(x + 22, y, 20, 20).build()).active = page > 0;
		x += 48;
		if(editable()) {
			addRenderableWidget(Button.builder(Component.translatable(KEY + "add"), b -> openForm(-1, null)).bounds(x, y, 56, 20).build());
			boolean any = picked >= 0 && picked < rows.size();
			addRenderableWidget(Button.builder(Component.translatable(KEY + "edit"), b -> openForm(indices.get(picked), rows.get(picked))).bounds(x + 58, y, 56, 20).build()).active = any;
			addRenderableWidget(Button.builder(Component.translatable(deleteArmed ? KEY + "delete_sure" : KEY + "delete"), b -> delete()).bounds(x + 116, y, 56, 20).build()).active = any;
			addRenderableWidget(Button.builder(Component.translatable(KEY + "qsl"), b -> send(SLogbookPacket.QSL, indices.get(picked), rows.get(picked), null))
					.bounds(x + 174, y, 80, 20).tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.translatable(KEY + "qsl_hint"))).build()).active = any;
		}
		addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose()).bounds(left + W - 60, y, 60, 20).build());
	}

	private void turn(int page) {
		picked = -1;
		deleteArmed = false;
		SLogbookPacket.send(hand(), SLogbookPacket.PAGE, page, 0, null, null);
	}

	private void send(int action, int index, Logbook.Entry old, Logbook.Entry entry) {
		deleteArmed = false;
		SLogbookPacket.send(hand(), action, data.getInt("page"), index, old, entry);
	}

	private void delete() {
		if(picked < 0 || picked >= rows.size())
			return;
		if(!deleteArmed) { // Click twice: a log is not torn out lightly.
			deleteArmed = true;
			rebuildWidgets();
			return;
		}
		send(SLogbookPacket.REMOVE, indices.get(picked), rows.get(picked), null);
		picked = -1;
	}

	// -------------------- THE FORM --------------------

	private static final String[] FIELDS = { "call", "date", "time", "freq", "mode", "sent", "rcvd", "notes" };

	private void openForm(int index, Logbook.Entry old) {
		formIndex = index;
		formOld = old;
		form = new ArrayList<>();
		rebuildWidgets();
	}

	private void initForm() {
		Logbook.Entry e = formOld != null ? formOld : fresh();
		String[] values = { e.call(), Logbook.utcDate(e.utcMillis()), Logbook.utcTime(e.utcMillis()), e.frequencyMhz() > 0.0D ? FrequencyList.mhz(e.frequencyMhz()) : "",
				e.mode(), e.rstSent(), e.rstReceived(), e.notes() };
		int[] max = { Logbook.CALL_MAX, 10, 5, 12, Logbook.MODE_MAX, Logbook.RST_MAX, Logbook.RST_MAX, Logbook.NOTES_MAX };
		boolean keep = form != null && form.size() == FIELDS.length;
		List<String> typed = new ArrayList<>();
		if(keep)
			for(EditBox box : form)
				typed.add(box.getValue());
		form = new ArrayList<>();
		for(int i = 0; i < FIELDS.length; i++) {
			int[] at = fieldAt(i);
			EditBox box = new EditBox(font, at[0] + LABEL_W, at[1], i == 0 ? 120 : i == 7 ? 262 : 90, 16, Component.translatable(KEY + "f." + FIELDS[i]));
			box.setMaxLength(max[i]);
			box.setValue(keep ? typed.get(i) : values[i]);
			addRenderableWidget(box);
			form.add(box);
		}
		setInitialFocus(form.getFirst());
		int by = top + H + 4;
		addRenderableWidget(Button.builder(Component.translatable(KEY + "save"), b -> saveForm()).bounds(left + W / 2 - 104, by, 100, 20).build());
		addRenderableWidget(Button.builder(Component.translatable("gui.cancel"), b -> closeForm()).bounds(left + W / 2 + 4, by, 100, 20).build());
	}

	/** A new contact now (UTC): a phone report of 59 given. */
	private static Logbook.Entry fresh() {
		Minecraft mc = Minecraft.getInstance();
		String game = mc.level == null ? "" : WeatherReports.timestamp(mc.level.getDayTime());
		return new Logbook.Entry(System.currentTimeMillis(), game, "", 0.0D, "USB", "59", "", "");
	}

	private void saveForm() {
		String call = form.get(0).getValue().strip();
		if(call.isEmpty()) {
			flash = Component.translatable(KEY + "msg.need_call");
			return;
		}
		long utc = Logbook.parseUtc(form.get(1).getValue(), form.get(2).getValue());
		if(utc < 0L) {
			flash = Component.translatable(KEY + "msg.bad_time");
			return;
		}
		double mhz = FrequencyList.parseMhz(form.get(3).getValue());
		if(mhz < 0.0D) {
			flash = Component.translatable(KEY + "msg.bad_freq");
			return;
		}
		Logbook.Entry base = formOld != null ? formOld : fresh();
		Logbook.Entry made = new Logbook.Entry(utc, base.gameTime(), call, mhz, form.get(4).getValue(), form.get(5).getValue(), form.get(6).getValue(),
				form.get(7).getValue(), base.where(), base.flags(), base.myRef(), base.theirRef());
		if(formOld == null)
			send(SLogbookPacket.ADD, -1, null, made);
		else
			send(SLogbookPacket.EDIT, formIndex, formOld, made);
		closeForm();
	}

	private void closeForm() {
		form = null;
		formOld = null;
		rebuildWidgets();
	}

	// -------------------- TICKING AND INPUT --------------------

	@Override
	public void tick() {
		super.tick();
		if(form == null && ++ticks % POLL_TICKS == 0) // A contact that went in by itself shows.
			SLogbookPacket.send(hand(), SLogbookPacket.PAGE, data.getInt("page"), 0, null, null);
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		if(form == null && mouseX >= left + 8 && mouseX < left + W - 8) {
			int row = (int)Math.floor((mouseY - (top + TOP)) / ROW_H);
			if(mouseY >= top + TOP && row >= 0 && row < rows.size()) {
				if(picked != row) {
					picked = row;
					deleteArmed = false;
					rebuildWidgets();
				}
				return true;
			}
		}
		return super.mouseClicked(mouseX, mouseY, button);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		if(form == null && scrollY != 0.0D) {
			int page = data.getInt("page") + (scrollY > 0 ? 1 : -1);
			if(page >= 0 && page < data.getInt("pages"))
				turn(page);
			return true;
		}
		return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
	}

	@Override
	public boolean keyPressed(int key, int scanCode, int modifiers) {
		if(form != null && key == org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER) {
			saveForm();
			return true;
		}
		if(form != null && key == org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE) {
			closeForm();
			return true;
		}
		return super.keyPressed(key, scanCode, modifiers);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	// -------------------- DRAWING --------------------

	@Override
	public void render(@NotNull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		super.render(g, mouseX, mouseY, partialTick); // The book (renderBackground), then the buttons and boxes on it.
		String owner = data.getString("owner");
		int total = data.getInt("total");
		g.drawString(font, Component.translatable(KEY + "heading", owner), left + 8, top + 5, TEXT, false);
		Component count = Component.translatable(KEY + "count", total, data.getInt("capacity"), data.getInt("page") + 1, data.getInt("pages"));
		g.drawString(font, count, left + W - 8 - font.width(count), top + 5, DIM, false);
		String ref = data.getString("ref");
		if(!ref.isEmpty()) {
			Component here = Component.translatable(KEY + "here", ref);
			g.drawString(font, here, left + W / 2 + 6, top + 5, 0xFF8A3E1C, false);
		}
		if(form != null) {
			renderForm(g);
			return;
		}
		int x0 = left + 8, y = top + 18;
		String[] heads = { "date", "utc", "call", "mhz", "mode", "sent", "rcvd", "marks", "ref" };
		for(int i = 0; i < heads.length; i++)
			g.drawString(font, Component.translatable(KEY + "col." + heads[i]), x0 + COLS[i], y, DIM, false);
		g.fill(left + 4, top + TOP - 1, left + W - 4, top + TOP, MARGIN);
		for(int r = 0; r < SLogbookPacket.ROWS; r++) {
			int ry = top + TOP + r * ROW_H;
			g.fill(left + 4, ry + ROW_H - 1, left + W - 4, ry + ROW_H, RULE);
			if(r == picked)
				g.fill(left + 4, ry, left + W - 4, ry + ROW_H - 1, PICKED);
			if(r >= rows.size())
				continue;
			Logbook.Entry e = rows.get(r);
			int colour = e.verified() ? TEXT : PENCIL; // Typed by hand: pencil.
			String[] cells = { e.date(), e.time(), e.call(), e.frequencyMhz() > 0.0D ? FrequencyList.mhz(e.frequencyMhz()) : "", e.mode(), e.rstSent(),
					e.rstReceived(), (e.verified() ? "V" : "") + (e.qslSent() ? "Q" : ""), e.theirRef() };
			for(int i = 0; i < cells.length; i++)
				g.drawString(font, fit(cells[i], (i + 1 < COLS.length ? COLS[i + 1] : W - 16) - COLS[i] - 2), x0 + COLS[i], ry + 2, colour, false);
		}
		if(rows.isEmpty()) { // On the left page, a ruled line each.
			List<net.minecraft.util.FormattedCharSequence> lines = font.split(
					Component.translatable(editable() ? KEY + "empty" : KEY + "empty_other").withStyle(ChatFormatting.ITALIC), W / 2 - 16);
			for(int i = 0; i < lines.size(); i++)
				g.drawString(font, lines.get(i), x0, top + TOP + 2 + i * ROW_H, DIM, false);
		}
		int dy = top + TOP + SLogbookPacket.ROWS * ROW_H + 3;
		if(picked >= 0 && picked < rows.size())
			for(String line : details(rows.get(picked)))
				g.drawString(font, fit(line, W - 16), x0, (dy += 10) - 10, TEXT, false);
		if(!flash.getString().isEmpty())
			g.drawString(font, flash, left + W / 2 - font.width(flash) / 2, top + H - 12, 0xFF6A3010, false);
	}

	/** The contact picked, written out: notes, where the other station was, the villages. */
	private List<String> details(Logbook.Entry e) {
		List<String> out = new ArrayList<>();
		Logbook.Where w = e.where();
		StringBuilder where = new StringBuilder();
		if(!w.grid().isEmpty())
			where.append(Component.translatable(KEY + "grid", w.grid()).getString()).append("  ");
		if(!w.biome().isEmpty())
			where.append(biome(w.biome())).append("  ");
		if(w.distance() >= 0)
			where.append(Component.translatable(KEY + "distance", w.distance()).getString()).append("  ");
		if(!e.myRef().isEmpty())
			where.append(Component.translatable(KEY + "from_ref", e.myRef()).getString());
		out.add(Component.translatable(KEY + "notes", e.notes().isEmpty() ? "-" : e.notes()).getString());
		if(!where.isEmpty())
			out.add(where.toString().strip());
		return out;
	}

	private static String biome(String id) {
		String key = "biome." + id.replace(':', '.');
		return net.minecraft.client.resources.language.I18n.exists(key) ? net.minecraft.client.resources.language.I18n.get(key) : id;
	}

	private String fit(String text, int width) {
		return font.width(text) <= width ? text : font.plainSubstrByWidth(text, Math.max(0, width - font.width(".."))) + "..";
	}

	private static final int LABEL_W = 72;

	/** Where field {@code i}'s label starts: the call and the notes across the page, the rest two to a row. */
	private int[] fieldAt(int i) {
		int x = left + 24, y = top + TOP + 4;
		if(i == 0)
			return new int[] { x, y };
		if(i == 7)
			return new int[] { x, y + 4 * 22 };
		return new int[] { x + ((i - 1) % 2) * 172, y + (1 + (i - 1) / 2) * 22 };
	}

	private void renderForm(GuiGraphics g) {
		g.drawString(font, Component.translatable(formOld == null ? KEY + "add_title" : KEY + "edit_title"), left + 24, top + 18, TEXT, false);
		for(int i = 0; i < FIELDS.length; i++) {
			int[] at = fieldAt(i);
			g.drawString(font, Component.translatable(KEY + "f." + FIELDS[i]), at[0], at[1] + 4, TEXT, false);
		}
		int y = top + TOP + 4 + 5 * 22;
		g.drawString(font, Component.translatable(KEY + "form_hint"), left + 24, y + 4, DIM, false);
		String grid = formOld == null ? "" : formOld.where().grid();
		if(!grid.isEmpty() && Ft8.isGrid(grid))
			g.drawString(font, Component.translatable(KEY + "grid", grid), left + 24, y + 18, DIM, false);
		if(!flash.getString().isEmpty())
			g.drawString(font, flash, left + W / 2 - font.width(flash) / 2, top + H - 12, 0xFF6A3010, false);
	}

	@Override
	public void renderBackground(@NotNull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		renderTransparentBackground(g);
		g.fill(left - 4, top - 4, left + W + 4, top + H + 2, COVER_EDGE);
		g.fill(left - 3, top - 3, left + W + 3, top + H + 1, COVER);
		g.fill(left, top, left + W, top + H - 2, PAPER);
		if(form == null) // The spine; the form is one page across the spread.
			g.fill(left + W / 2, top, left + W / 2 + 1, top + H - 2, 0x40000000);
	}
}
