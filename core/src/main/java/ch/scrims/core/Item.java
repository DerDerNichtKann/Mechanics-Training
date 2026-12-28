package ch.scrims.core;

public enum Item {
	OTHER,
	SWORD,
	AXE,
	MACE,
	WIND_CHARGE,
	ENDER_PEARL,
	END_CRYSTAL,
	OBSIDIAN,
	RESPAWN_ANCHOR,
	GLOWSTONE,
	WATER_BUCKET,
	EMPTY_BUCKET,
	LAVA_BUCKET,
	RAIL,
	TNT_MINECART,
	IGNITER,
	LOADED_CROSSBOW;

	public boolean isWeapon() {
		return this == SWORD || this == AXE || this == MACE;
	}
}
