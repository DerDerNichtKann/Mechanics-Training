package ch.scrims.core.ui;

import ch.scrims.core.Mechanic;

import java.util.Locale;

public final class Format {
	private Format() {
	}

	public static String number(double value) {
		if (Double.isNaN(value)) {
			return "-";
		}
		double rounded = Math.round(value * 10) / 10.0;
		return rounded == Math.rint(rounded)
				? String.valueOf((long) rounded)
				: String.format(Locale.ROOT, "%.1f", rounded);
	}

	public static String value(Texts texts, Mechanic mechanic, double value) {
		if (Double.isNaN(value)) {
			return "-";
		}
		return switch (mechanic.unit()) {
			case TICKS -> texts.get(value == 1 ? "mechanicstraining.unit.tick" : "mechanicstraining.unit.ticks", number(value));
			case BLOCKS -> texts.get("mechanicstraining.unit.blocks", number(value));
			case PERCENT -> number(value) + "%";
		};
	}

	public static String percent(double share) {
		return Double.isNaN(share) ? "-" : Math.round(share * 100) + "%";
	}

	public static String signed(double share) {
		if (Double.isNaN(share)) {
			return "-";
		}
		long percent = Math.round(share * 100);
		return (percent > 0 ? "+" : "") + percent + "%";
	}
}
