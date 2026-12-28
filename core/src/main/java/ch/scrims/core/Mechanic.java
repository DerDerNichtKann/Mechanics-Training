package ch.scrims.core;

public enum Mechanic {
	STUN_SLAM(Unit.TICKS),
	SHIELD_BREAK(Unit.TICKS),
	ATTRIBUTE_SWAP(Unit.TICKS),
	MACE_SMASH(Unit.BLOCKS),
	WIND_SMASH(Unit.TICKS),
	ELYTRA_SMASH(Unit.TICKS),
	PEARL_CATCH(Unit.TICKS),
	JUMP_RESET(Unit.TICKS),
	W_TAP(Unit.TICKS),
	S_TAP(Unit.TICKS),
	HIT_CHARGE(Unit.PERCENT),
	OBSIDIAN_CRYSTAL(Unit.TICKS),
	CRYSTAL_BREAK(Unit.TICKS),
	ANCHOR(Unit.TICKS),
	TOTEM_REFILL(Unit.TICKS),
	BUCKET_PICKUP(Unit.TICKS);

	public enum Unit {
		TICKS, BLOCKS, PERCENT
	}

	private final Unit unit;

	Mechanic(Unit unit) {
		this.unit = unit;
	}

	public Unit unit() {
		return unit;
	}

	public boolean lowerIsBetter() {
		return unit == Unit.TICKS;
	}

	public String id() {
		return name().toLowerCase(java.util.Locale.ROOT);
	}

	public static Mechanic byId(String id) {
		for (Mechanic mechanic : values()) {
			if (mechanic.id().equals(id)) {
				return mechanic;
			}
		}
		return null;
	}
}
