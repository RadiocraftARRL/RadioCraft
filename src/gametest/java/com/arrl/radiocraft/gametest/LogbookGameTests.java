package com.arrl.radiocraft.gametest;

import com.arrl.radiocraft.Radiocraft;
import com.arrl.radiocraft.common.advancements.ContactTracker;
import com.arrl.radiocraft.common.blockentities.RadioComputerBlockEntity;
import com.arrl.radiocraft.common.blockentities.ScannerBlockEntity;
import com.arrl.radiocraft.common.computer.ComputerApps;
import com.arrl.radiocraft.common.computer.ComputerFileFormats;
import com.arrl.radiocraft.common.computer.ComputerReply;
import com.arrl.radiocraft.common.computer.ComputerServer;
import com.arrl.radiocraft.common.computer.Logbook;
import com.arrl.radiocraft.common.init.RadiocraftBlocks;
import com.arrl.radiocraft.common.init.RadiocraftDataComponent;
import com.arrl.radiocraft.common.init.RadiocraftItems;
import com.arrl.radiocraft.common.logbook.AutoLog;
import com.arrl.radiocraft.common.logbook.LogOwner;
import com.arrl.radiocraft.common.logbook.PlayerLogs;
import com.arrl.radiocraft.common.logbook.Vota;
import com.arrl.radiocraft.common.network.serverbound.SLogbookPacket;
import com.arrl.radiocraft.common.qsl.QslCard;
import com.arrl.radiocraft.common.qsl.QslCards;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

/**
 * Each player's own log (2026-11-21): verified contacts go in by themselves, the Logbook item writes only for its
 * owner, the computer's LOGBOOK fills out a QSL card from a template, and Villages on the Air activates a village after
 * its contacts.
 */
@GameTestHolder(Radiocraft.MOD_ID)
@PrefixGameTestTemplate(false)
public class LogbookGameTests {

	private static final String BATCH = "logbook";
	private static final float HF = 14_200_000.0F;
	private static final BlockPos COMPUTER = new BlockPos(2, 2, 2), SCANNER = new BlockPos(3, 2, 2);

	/** A fake player of its own for {@code name}, with an empty log. */
	private static FakePlayer player(GameTestHelper helper, String name) {
		FakePlayer player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.nameUUIDFromBytes(("log-" + name).getBytes()), name));
		player.getInventory().clearContent();
		BlockPos at = helper.absolutePos(new BlockPos(2, 2, 4));
		player.moveTo(at.getX() + 0.5D, at.getY(), at.getZ() + 0.5D);
		PlayerLogs.of(helper.getLevel().getServer(), player.getUUID()).clear();
		return player;
	}

	private static Logbook log(GameTestHelper helper, FakePlayer player) {
		return PlayerLogs.of(helper.getLevel().getServer(), player.getUUID()).log();
	}

	@GameTest(template = GameTestUtil.EMPTY, timeoutTicks = 20, batch = BATCH)
	public static void aVerifiedContactGoesInBothLogsByItself(GameTestHelper helper) {
		FakePlayer a = player(helper, "autoA"), b = player(helper, "autoB");
		BlockPos stationA = helper.absolutePos(new BlockPos(1, 2, 1)), stationB = stationA.offset(300, 0, 0);
		ContactTracker.heard(helper.getLevel(), b.getUUID(), a.getUUID(), stationB, HF, "USB", 0.8F); // B heard A, strongly.
		helper.assertTrue(log(helper, a).size() == 0, "one way is not a contact");
		ContactTracker.heard(helper.getLevel(), a.getUUID(), b.getUUID(), stationA, HF, "USB", 0.5F); // And A heard B.
		Logbook logA = log(helper, a), logB = log(helper, b);
		helper.assertTrue(logA.size() == 1 && logB.size() == 1, "both logged it: " + logA.entries() + " " + logB.entries());
		Logbook.Entry e = logA.get(0);
		helper.assertTrue(e.call().equals(AutoLog.call(helper.getLevel().getServer(), b.getUUID())) && e.verified(), "A logged B, verified: " + e);
		helper.assertTrue(e.mode().equals("USB") && e.band().equals("20m"), "on 20m USB: " + e);
		helper.assertTrue(e.rstSent().equals("55") && e.rstReceived().equals("57"), "the reports both ways: " + e);
		helper.assertTrue(e.where().distance() == 300 && !e.where().grid().isEmpty(), "where B was, coarsely: " + e.where());
		helper.assertTrue(PlayerLogs.of(helper.getLevel().getServer(), a.getUUID()).unseen() == 1, "one new contact to see");
		helper.succeed();
	}

	@GameTest(template = GameTestUtil.EMPTY, timeoutTicks = 20, batch = BATCH)
	public static void onlyTheOwnerWritesInALogbook(GameTestHelper helper) {
		FakePlayer owner = player(helper, "bookOwner"), friend = player(helper, "bookFriend");
		ItemStack book = new ItemStack(RadiocraftItems.LOGBOOK.get());
		book.set(RadiocraftDataComponent.LOG_OWNER.get(), new LogOwner(owner.getUUID(), "bookOwner"));
		owner.setItemInHand(InteractionHand.MAIN_HAND, book);
		Logbook.Entry typed = new Logbook.Entry(System.currentTimeMillis(), "", "K7ABC", 7.1D, "CW", "599", "579", "Al",
				Logbook.Where.UNKNOWN, Logbook.VERIFIED, "VOTA-0001", "");
		helper.assertTrue("added".equals(SLogbookPacket.apply(owner, InteractionHand.MAIN_HAND, SLogbookPacket.ADD, -1, null, typed)), "the owner adds one");
		Logbook.Entry kept = log(helper, owner).get(0);
		helper.assertTrue(!kept.verified() && kept.myRef().isEmpty(), "a hand cannot verify a contact: " + kept);
		helper.assertTrue("changed".equals(SLogbookPacket.apply(owner, InteractionHand.MAIN_HAND, SLogbookPacket.EDIT, 0, typed, typed)), "an edit of a line as it was not");
		friend.setItemInHand(InteractionHand.MAIN_HAND, book.copy());
		helper.assertTrue("not_yours".equals(SLogbookPacket.apply(friend, InteractionHand.MAIN_HAND, SLogbookPacket.REMOVE, 0, kept, null)), "a friend only reads it");
		// A QSL card for it, on a hand-written card the owner carries.
		owner.getInventory().add(QslCards.stack(QslCard.HANDWRITTEN, 2));
		helper.assertTrue("qsl_written".equals(SLogbookPacket.apply(owner, InteractionHand.MAIN_HAND, SLogbookPacket.QSL, 0, kept, null)), "the card is written");
		QslCard written = null;
		int blanks = 0;
		for(ItemStack stack : owner.getInventory().items) {
			QslCard card = QslCards.card(stack);
			if(card != null && !card.blank())
				written = card;
			else if(card != null)
				blanks += stack.getCount();
		}
		helper.assertTrue(written != null && written.fill().to().equals("K7ABC") && written.fill().mode().equals("CW") && written.design().handwritten(),
				"filled in for K7ABC on the hand-written card: " + written);
		helper.assertTrue(blanks == 1, "one blank card used, one left: " + blanks);
		helper.assertTrue(log(helper, owner).get(0).qslSent(), "marked QSL sent");
		helper.succeed();
	}

	private static CompoundTag app(RadioComputerBlockEntity computer, FakePlayer player, String action, CompoundTag data) {
		CompoundTag wrapped = new CompoundTag();
		wrapped.putString("app", ComputerApps.LOGBOOK.id());
		wrapped.putString("action", action);
		wrapped.put("data", data);
		CompoundTag[] out = new CompoundTag[1];
		ComputerServer.handle(computer, player, "app", wrapped, new ComputerReply(player, 5, tag -> out[0] = tag));
		return out[0] == null ? new CompoundTag() : out[0];
	}

	@GameTest(template = GameTestUtil.EMPTY, timeoutTicks = 20, batch = BATCH)
	public static void theComputerFillsOutAQslCardFromTheLog(GameTestHelper helper) {
		helper.setBlock(COMPUTER, RadiocraftBlocks.RADIO_COMPUTER.get());
		helper.setBlock(COMPUTER.above(), RadiocraftBlocks.COMPUTER_MONITOR.get());
		RadioComputerBlockEntity computer = GameTestUtil.blockEntity(helper, COMPUTER, RadioComputerBlockEntity.class);
		computer.install(ComputerApps.LOGBOOK);
		helper.setBlock(SCANNER, RadiocraftBlocks.SCANNER.get());
		ScannerBlockEntity scanner = GameTestUtil.blockEntity(helper, SCANNER, ScannerBlockEntity.class);
		scanner.getInventory().setStackInSlot(ScannerBlockEntity.TRAY, new ItemStack(Items.MAP, 3)); // Empty maps print cards (2026-11-21).
		FakePlayer player = player(helper, "qslFill");
		computer.files().write("MYCARD.QSL", QslCards.file(new QslCard(QslCard.Design.DEFAULT.withCall("W1BTR"), QslCard.Fill.EMPTY, false)));
		CompoundTag add = new CompoundTag();
		Logbook.Entry entry = new Logbook.Entry(System.currentTimeMillis(), "", "K2XYZ", 14.2D, "USB", "59", "57", "");
		add.put("entry", entry.toTag());
		helper.assertTrue(app(computer, player, "mine.add", add).getString("error").isEmpty(), "added to the player's own log");
		CompoundTag mine = app(computer, player, "mine", new CompoundTag()).getCompound("data");
		CompoundTag tag = ComputerFileFormats.nbt(mine.getByteArray("log"));
		helper.assertTrue(tag != null && Logbook.fromTag(tag, Logbook.PLAYER_MAX_ENTRIES).size() == 1 && mine.getInt("capacity") == Logbook.PLAYER_MAX_ENTRIES,
				"the program reads it: " + mine);
		CompoundTag templates = app(computer, player, "qsl.templates", new CompoundTag()).getCompound("data");
		helper.assertTrue(templates.getList("templates", 10).size() == 1, "one template: " + templates);
		Logbook.Entry logged = log(helper, player).get(0);
		CompoundTag fill = new CompoundTag();
		fill.putString("name", "MYCARD.QSL");
		fill.put("entry", logged.toTag());
		fill.putInt("index", 0);
		fill.putBoolean("mine", true);
		CompoundTag printed = app(computer, player, "qsl.fill", fill);
		helper.assertTrue(printed.getString("error").isEmpty(), "printed: " + printed);
		QslCard card = QslCards.card(scanner.output());
		helper.assertTrue(card != null && card.fill().to().equals("K2XYZ") && card.fill().band().equals("20M") && card.fill().report().equals("59")
				&& !card.signed() && card.from().equals("W1BTR"), "a filled card, not signed, on the map: " + card);
		helper.assertTrue(scanner.tray().getCount() == 2, "one map used");
		helper.assertTrue(log(helper, player).get(0).qslSent(), "marked QSL sent");
		helper.succeed();
	}

	@GameTest(template = GameTestUtil.EMPTY, timeoutTicks = 20, batch = BATCH)
	public static void twoContactsFromAVillageActivateIt(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		Vota vota = Vota.of(server);
		UUID activator = UUID.randomUUID(), one = UUID.randomUUID(), two = UUID.randomUUID();
		String ref = Vota.ref(9000 + helper.getLevel().random.nextInt(999));
		long day = 1_000_000L + helper.getLevel().random.nextInt(1000);
		helper.assertFalse(vota.contact(server, activator, ref, one, "", day), "one contact is not enough");
		helper.assertFalse(vota.contact(server, activator, ref, one, "", day), "the same station again counts once");
		helper.assertTrue(vota.hunted(one).contains(ref), "the station worked the village: a hunter");
		helper.assertTrue(vota.contact(server, activator, ref, two, "", day), "a second station activates it");
		helper.assertTrue(vota.activated(activator).contains(ref), "activated");
		helper.assertFalse(vota.contact(server, activator, ref, UUID.randomUUID(), "", day), "already activated today");
		helper.assertFalse(vota.contact(server, UUID.randomUUID(), "", activator, "", day), "nobody in a village: nothing");
		helper.succeed();
	}
}
