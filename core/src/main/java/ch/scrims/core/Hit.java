package ch.scrims.core;

public record Hit(
		int target,
		Item weapon,
		boolean living,
		boolean crystal,
		boolean blocking,
		double fallDistance,
		double charge,
		boolean sprinting,
		boolean maceAvailable
) {
}
