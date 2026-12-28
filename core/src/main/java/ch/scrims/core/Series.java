package ch.scrims.core;

import java.util.ArrayList;
import java.util.List;

public final class Series {
	public record Candle(int from, int to, double open, double close, double high, double low) {
	}

	private static final int WINDOW = 10;

	private final double[] smoothed;

	private Series(double[] smoothed) {
		this.smoothed = smoothed;
	}

	public static Series of(List<Double> values) {
		double[] smoothed = new double[values.size()];
		double sum = 0;
		for (int i = 0; i < smoothed.length; i++) {
			sum += values.get(i);
			if (i >= WINDOW) {
				sum -= values.get(i - WINDOW);
			}
			smoothed[i] = sum / Math.min(i + 1, WINDOW);
		}
		return new Series(smoothed);
	}

	public int size() {
		return smoothed.length;
	}

	public double at(int index) {
		return smoothed[index];
	}

	public double first() {
		return smoothed[Math.max(0, Math.min(WINDOW, smoothed.length / 2) - 1)];
	}

	public double last() {
		return smoothed[smoothed.length - 1];
	}

	public double change(boolean lowerIsBetter) {
		if (smoothed.length < 2 || first() == 0) {
			return Double.NaN;
		}
		double change = (last() - first()) / first();
		return lowerIsBetter ? -change : change;
	}

	public List<Candle> candles(int limit) {
		int count = Math.min(Math.max(1, limit), smoothed.length);
		List<Candle> candles = new ArrayList<>(count);
		for (int i = 0; i < count; i++) {
			int from = i * smoothed.length / count;
			int to = (i + 1) * smoothed.length / count;
			double open = smoothed[from == 0 ? 0 : from - 1];
			double high = open;
			double low = open;
			for (int index = from; index < to; index++) {
				high = Math.max(high, smoothed[index]);
				low = Math.min(low, smoothed[index]);
			}
			candles.add(new Candle(from, to, open, smoothed[to - 1], high, low));
		}
		return candles;
	}
}
