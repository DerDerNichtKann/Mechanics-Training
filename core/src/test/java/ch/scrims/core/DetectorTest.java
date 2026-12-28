package ch.scrims.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DetectorTest {
	private final List<Attempt> attempts = new ArrayList<>();
	private final Detector detector = new Detector(attempts::add, () -> 1000);

	private static Hit hit(Item weapon, boolean blocking, double fall) {
		return new Hit(7, weapon, true, false, blocking, fall, 1, false, true);
	}

	private Attempt only(Mechanic mechanic) {
		List<Attempt> found = attempts.stream().filter(attempt -> attempt.mechanic() == mechanic).toList();
		assertEquals(1, found.size(), mechanic.id());
		return found.getFirst();
	}

	@Test
	void stunSlamCountsTicksBetweenAxeAndMace() {
		detector.blocking(5, 7, true);
		detector.attack(10, hit(Item.AXE, true, 0));
		detector.swap(12, Item.AXE, Item.MACE);
		detector.attack(12, hit(Item.MACE, false, 3));
		assertEquals(2, only(Mechanic.STUN_SLAM).value());
		assertEquals(5, only(Mechanic.SHIELD_BREAK).value());
		assertTrue(attempts.stream().noneMatch(attempt -> attempt.mechanic() == Mechanic.ATTRIBUTE_SWAP));
	}

	@Test
	void missedStunSlamIsRecordedAsFailure() {
		detector.attack(10, hit(Item.AXE, true, 0));
		detector.endTick(31);
		Attempt attempt = only(Mechanic.STUN_SLAM);
		assertTrue(!attempt.success() && !attempt.hasValue());
	}

	@Test
	void sameTickSwapIsASuccessfulAttributeSwap() {
		detector.swap(4, Item.SWORD, Item.AXE);
		detector.attack(4, hit(Item.AXE, false, 0));
		assertTrue(only(Mechanic.ATTRIBUTE_SWAP).success());
	}

	@Test
	void anchorNeedsPlaceChargeAndExplode() {
		detector.useBlock(1, Item.RESPAWN_ANCHOR, Block.OTHER);
		detector.useBlock(3, Item.GLOWSTONE, Block.ANCHOR);
		detector.useBlock(6, Item.SWORD, Block.ANCHOR);
		assertEquals(5, only(Mechanic.ANCHOR).value());
	}

	@Test
	void crossbowCartCountsFromRailToShot() {
		detector.useBlock(1, Item.RAIL, Block.OTHER);
		detector.useBlock(3, Item.TNT_MINECART, Block.OTHER);
		detector.useBlock(5, Item.IGNITER, Block.OTHER);
		detector.useItem(9, Item.LOADED_CROSSBOW);
		assertEquals(8, only(Mechanic.XBOW_CART).value());
		assertTrue(only(Mechanic.XBOW_CART).success());
	}

	@Test
	void crossbowShotWithoutFireIsNoCart() {
		detector.useBlock(1, Item.RAIL, Block.OTHER);
		detector.useBlock(3, Item.TNT_MINECART, Block.OTHER);
		detector.useItem(9, Item.LOADED_CROSSBOW);
		assertTrue(attempts.isEmpty());
	}

	@Test
	void wTapNeedsReleaseAndPress() {
		detector.attack(10, new Hit(1, Item.OTHER, true, false, false, 0, 1, true, false));
		detector.forward(12, false);
		detector.forward(14, true);
		assertEquals(4, only(Mechanic.W_TAP).value());
	}

	@Test
	void summaryComparesAgainstMedian() {
		List<Attempt> history = new ArrayList<>();
		for (double value : new double[]{1, 2, 3, 4, 10}) {
			history.add(new Attempt(Mechanic.STUN_SLAM, 0, value, true));
		}
		Summary summary = Summary.of(history, true);
		assertEquals(3, summary.median());
		assertEquals(4, summary.average());
		assertEquals(1, summary.best());
		assertEquals(0.4, summary.betterThanMedian());
		assertEquals(0.4, summary.worseThanMedian());
		assertEquals(0.9, summary.percentile(1, true));
	}

	@Test
	void storeSurvivesReloadAndBrokenLines(@TempDir Path directory) throws Exception {
		AttemptStore store = new AttemptStore(directory);
		store.add(new Attempt(Mechanic.STUN_SLAM, 5, Double.NaN, false));
		store.add(new Attempt(Mechanic.JUMP_RESET, 6, 1, true));
		java.nio.file.Files.writeString(directory.resolve("attempts.jsonl"), "broken\n", java.nio.file.StandardOpenOption.APPEND);
		AttemptStore reloaded = new AttemptStore(directory);
		assertEquals(2, reloaded.all().size());
		reloaded.clear(Mechanic.STUN_SLAM);
		assertEquals(1, new AttemptStore(directory).all().size());
	}
}
