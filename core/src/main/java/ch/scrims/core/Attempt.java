package ch.scrims.core;

public record Attempt(Mechanic mechanic, long time, double value, boolean success) {
	public boolean hasValue() {
		return !Double.isNaN(value);
	}
}
