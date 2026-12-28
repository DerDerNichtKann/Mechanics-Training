package ch.scrims.core;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public record Summary(
		int attempts,
		int successes,
		int measured,
		double best,
		double median,
		double average,
		double deviation,
		double betterThanMedian,
		double equalToMedian,
		double worseThanMedian,
		double betterThanAverage,
		double trend,
		List<Double> values
) {
	public record Day(LocalDate date, int attempts, int successes, double median) {
	}

	public static Summary of(List<Attempt> attempts, boolean lowerIsBetter) {
		List<Double> values = attempts.stream().filter(Attempt::hasValue).map(Attempt::value).toList();
		int successes = (int) attempts.stream().filter(Attempt::success).count();
		if (values.isEmpty()) {
			return new Summary(attempts.size(), successes, 0, Double.NaN, Double.NaN, Double.NaN, Double.NaN,
					0, 0, 0, 0, Double.NaN, values);
		}
		double median = median(values);
		double average = average(values);
		double best = values.getFirst();
		double variance = 0;
		int better = 0;
		int worse = 0;
		int betterAverage = 0;
		for (double value : values) {
			if (isBetter(value, best, lowerIsBetter)) {
				best = value;
			}
			variance += (value - average) * (value - average);
			if (isBetter(value, median, lowerIsBetter)) {
				better++;
			} else if (value != median) {
				worse++;
			}
			if (isBetter(value, average, lowerIsBetter)) {
				betterAverage++;
			}
		}
		double count = values.size();
		return new Summary(attempts.size(), successes, values.size(), best, median, average,
				Math.sqrt(variance / count), better / count, (count - better - worse) / count, worse / count,
				betterAverage / count, trend(values, lowerIsBetter), values);
	}

	public double successRate() {
		return attempts == 0 ? 0 : successes / (double) attempts;
	}

	public double percentile(double value, boolean lowerIsBetter) {
		if (values.isEmpty() || Double.isNaN(value)) {
			return Double.NaN;
		}
		double beaten = 0;
		for (double other : values) {
			if (isBetter(value, other, lowerIsBetter)) {
				beaten++;
			} else if (value == other) {
				beaten += 0.5;
			}
		}
		return beaten / values.size();
	}

	public static boolean isBetter(double value, double other, boolean lowerIsBetter) {
		return lowerIsBetter ? value < other : value > other;
	}

	public static double median(List<Double> values) {
		if (values.isEmpty()) {
			return Double.NaN;
		}
		double[] sorted = values.stream().mapToDouble(Double::doubleValue).sorted().toArray();
		int middle = sorted.length / 2;
		return sorted.length % 2 == 1 ? sorted[middle] : (sorted[middle - 1] + sorted[middle]) / 2;
	}

	public static double average(List<Double> values) {
		return values.stream().mapToDouble(Double::doubleValue).average().orElse(Double.NaN);
	}

	private static double trend(List<Double> values, boolean lowerIsBetter) {
		int window = Math.min(20, values.size() / 2);
		if (window < 5) {
			return Double.NaN;
		}
		double recent = average(values.subList(values.size() - window, values.size()));
		double before = average(values.subList(values.size() - 2 * window, values.size() - window));
		if (before == 0) {
			return Double.NaN;
		}
		double change = (recent - before) / before;
		return lowerIsBetter ? -change : change;
	}

	public static List<Day> days(List<Attempt> attempts, ZoneId zone) {
		Map<LocalDate, List<Attempt>> grouped = new TreeMap<>();
		for (Attempt attempt : attempts) {
			LocalDate date = Instant.ofEpochMilli(attempt.time()).atZone(zone).toLocalDate();
			grouped.computeIfAbsent(date, ignored -> new ArrayList<>()).add(attempt);
		}
		return grouped.entrySet().stream()
				.map(entry -> new Day(entry.getKey(), entry.getValue().size(),
						(int) entry.getValue().stream().filter(Attempt::success).count(),
						median(entry.getValue().stream().filter(Attempt::hasValue).map(Attempt::value).toList())))
				.toList();
	}
}
