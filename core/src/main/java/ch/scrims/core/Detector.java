package ch.scrims.core;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.LongSupplier;

public final class Detector {
	private static final long NONE = Long.MIN_VALUE / 2;
	private static final double SMASH_HEIGHT = 1.5;

	private final Consumer<Attempt> sink;
	private final LongSupplier clock;
	private final Map<Integer, Long> blockingSince = new HashMap<>();

	private long swapTick;
	private long stunTick;
	private int stunTarget;
	private boolean stunMaceAvailable;
	private long windTick;
	private long pearlTick;
	private long glideEndTick;
	private long hurtTick;
	private long wHitTick;
	private long wReleaseTick;
	private long sHitTick;
	private long obsidianTick;
	private long crystalTick;
	private long anchorTick;
	private boolean anchorCharged;
	private long totemTick;
	private long waterTick;
	private long railTick;
	private long cartTick;
	private long igniteTick;

	public Detector(Consumer<Attempt> sink, LongSupplier clock) {
		this.sink = sink;
		this.clock = clock;
		reset();
	}

	public void reset() {
		swapTick = stunTick = windTick = pearlTick = glideEndTick = hurtTick = NONE;
		wHitTick = wReleaseTick = sHitTick = obsidianTick = crystalTick = anchorTick = totemTick = waterTick = NONE;
		railTick = cartTick = igniteTick = NONE;
		anchorCharged = false;
		blockingSince.clear();
	}

	public void swap(long tick, Item from, Item to) {
		if (from.isWeapon() && to.isWeapon() && from != to) {
			swapTick = tick;
		}
	}

	public void attack(long tick, Hit hit) {
		if (hit.crystal()) {
			if (within(tick, crystalTick, 20)) {
				emit(Mechanic.CRYSTAL_BREAK, tick - crystalTick, tick - crystalTick <= 4);
				crystalTick = NONE;
			}
			return;
		}
		if (!hit.living()) {
			return;
		}
		boolean stunSlam = hit.weapon() == Item.MACE && hit.target() == stunTarget && within(tick, stunTick, 20);
		if (stunSlam) {
			emit(Mechanic.STUN_SLAM, tick - stunTick, true);
			stunTick = NONE;
		} else if (hit.weapon().isWeapon() && within(tick, swapTick, 3)) {
			emit(Mechanic.ATTRIBUTE_SWAP, tick - swapTick, tick == swapTick);
		}
		swapTick = NONE;

		if (hit.weapon() == Item.AXE && hit.blocking()) {
			Long since = blockingSince.remove(hit.target());
			if (since != null && within(tick, since, 100)) {
				emit(Mechanic.SHIELD_BREAK, tick - since, tick - since <= 10);
			}
			stunTick = tick;
			stunTarget = hit.target();
			stunMaceAvailable = hit.maceAvailable();
		}
		if (hit.weapon() == Item.MACE) {
			maceHit(tick, hit.fallDistance());
		}
		if (hit.weapon() == Item.SWORD || hit.weapon() == Item.AXE) {
			long percent = Math.round(Math.max(0, Math.min(1, hit.charge())) * 100);
			emit(Mechanic.HIT_CHARGE, percent, percent >= 90);
		}
		if (hit.sprinting()) {
			wHitTick = tick;
			wReleaseTick = NONE;
			sHitTick = tick;
		}
	}

	private void maceHit(long tick, double fall) {
		boolean smashed = fall > SMASH_HEIGHT;
		if (within(tick, windTick, 60)) {
			emit(Mechanic.WIND_SMASH, tick - windTick, smashed);
			windTick = NONE;
		}
		if (within(tick, glideEndTick, 60)) {
			emit(Mechanic.ELYTRA_SMASH, tick - glideEndTick, smashed);
			glideEndTick = NONE;
		}
	}

	public void useItem(long tick, Item item) {
		switch (item) {
			case ENDER_PEARL -> pearlTick = tick;
			case WIND_CHARGE -> {
				if (within(tick, pearlTick, 20)) {
					emit(Mechanic.PEARL_CATCH, tick - pearlTick, tick - pearlTick <= 6);
					pearlTick = NONE;
				}
				windTick = tick;
			}
			case WATER_BUCKET -> waterTick = tick;
			case EMPTY_BUCKET -> {
				if (within(tick, waterTick, 100)) {
					emit(Mechanic.BUCKET_PICKUP, tick - waterTick, tick - waterTick <= 10);
					waterTick = NONE;
				}
			}
			case LOADED_CROSSBOW -> {
				if (within(tick, cartTick, 60) && within(tick, igniteTick, 60)) {
					emit(Mechanic.XBOW_CART, tick - railTick, tick - railTick <= 15);
					railTick = cartTick = igniteTick = NONE;
				}
			}
			default -> {
			}
		}
	}

	public void useBlock(long tick, Item item, Block block) {
		if (item == Item.RAIL) {
			railTick = tick;
			cartTick = NONE;
		} else if (item == Item.TNT_MINECART && within(tick, railTick, 60)) {
			cartTick = tick;
		} else if (item == Item.IGNITER || item == Item.LAVA_BUCKET) {
			igniteTick = tick;
		}
		if (block == Block.ANCHOR) {
			if (item == Item.GLOWSTONE) {
				anchorCharged = within(tick, anchorTick, 60);
			} else if (anchorCharged && within(tick, anchorTick, 60)) {
				emit(Mechanic.ANCHOR, tick - anchorTick, tick - anchorTick <= 10);
				anchorCharged = false;
				anchorTick = NONE;
			}
			return;
		}
		if (item == Item.OBSIDIAN) {
			obsidianTick = tick;
		} else if (item == Item.RESPAWN_ANCHOR) {
			anchorTick = tick;
			anchorCharged = false;
		} else if (item == Item.END_CRYSTAL && block == Block.CRYSTAL_BASE) {
			if (within(tick, obsidianTick, 20)) {
				emit(Mechanic.OBSIDIAN_CRYSTAL, tick - obsidianTick, tick - obsidianTick <= 3);
				obsidianTick = NONE;
			}
			crystalTick = tick;
		}
	}

	public void hurt(long tick) {
		hurtTick = tick;
	}

	public void jump(long tick) {
		if (within(tick, hurtTick, 10)) {
			emit(Mechanic.JUMP_RESET, tick - hurtTick, tick - hurtTick <= 1);
			hurtTick = NONE;
		}
	}

	public void forward(long tick, boolean down) {
		if (!within(tick, wHitTick, 10)) {
			return;
		}
		if (!down) {
			wReleaseTick = tick;
		} else if (wReleaseTick != NONE) {
			emit(Mechanic.W_TAP, tick - wHitTick, wReleaseTick - wHitTick <= 5 && tick - wReleaseTick <= 3);
			wHitTick = NONE;
			wReleaseTick = NONE;
		}
	}

	public void backPressed(long tick) {
		if (within(tick, sHitTick, 8)) {
			emit(Mechanic.S_TAP, tick - sHitTick, tick - sHitTick <= 4);
			sHitTick = NONE;
		}
	}

	public void totemPopped(long tick) {
		totemTick = tick;
	}

	public void offhandTotem(long tick) {
		if (within(tick, totemTick, 200)) {
			emit(Mechanic.TOTEM_REFILL, tick - totemTick, tick - totemTick <= 10);
			totemTick = NONE;
		}
	}

	public void stoppedGlidingByArmorSwap(long tick) {
		glideEndTick = tick;
	}

	public void blocking(long tick, int entity, boolean active) {
		if (active) {
			blockingSince.putIfAbsent(entity, tick);
		} else {
			blockingSince.remove(entity);
		}
	}

	public void endTick(long tick) {
		if (stunTick != NONE && tick - stunTick > 20) {
			if (stunMaceAvailable) {
				emit(Mechanic.STUN_SLAM, Double.NaN, false);
			}
			stunTick = NONE;
		}
	}

	private static boolean within(long tick, long since, long window) {
		return since != NONE && tick - since >= 0 && tick - since <= window;
	}

	private void emit(Mechanic mechanic, double value, boolean success) {
		sink.accept(new Attempt(mechanic, clock.getAsLong(), value, success));
	}
}
