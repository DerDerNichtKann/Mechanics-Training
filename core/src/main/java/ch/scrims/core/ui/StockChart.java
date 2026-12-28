package ch.scrims.core.ui;

import ch.scrims.core.Attempt;
import ch.scrims.core.Mechanic;
import ch.scrims.core.Series;
import ch.scrims.core.Summary;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

final class StockChart {
	enum Mode {
		LINE, CANDLES
	}

	private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd.MM.");
	private static final DateTimeFormatter MOMENT = DateTimeFormatter.ofPattern("dd.MM. HH:mm");
	private static final int CANDLE_SLOT = 8;

	private final Canvas canvas;
	private final Texts texts;
	private final Mechanic mechanic;
	private final List<Attempt> attempts;
	private final Series series;
	private final int color;
	private int left;
	private int right;
	private int top;
	private int bottom;
	private double min;
	private double max;

	StockChart(Canvas canvas, Texts texts, Mechanic mechanic, List<Attempt> attempts) {
		this.canvas = canvas;
		this.texts = texts;
		this.mechanic = mechanic;
		this.attempts = attempts.stream().filter(Attempt::hasValue).toList();
		this.series = Series.of(this.attempts.stream().map(Attempt::value).toList());
		this.color = trendColor(series.change(mechanic.lowerIsBetter()));
	}

	static int trendColor(double change) {
		if (Double.isNaN(change) || Math.abs(change) < 0.005) {
			return Theme.NEUTRAL;
		}
		return change > 0 ? Theme.GOOD : Theme.BAD;
	}

	static void sparkline(Canvas canvas, List<Attempt> attempts, boolean lowerIsBetter, int x, int y, int width, int height) {
		List<Double> values = attempts.stream().filter(Attempt::hasValue).map(Attempt::value).toList();
		if (values.size() < 2) {
			canvas.fill(x, y + height / 2, x + width, y + height / 2 + 1, Theme.BORDER);
			return;
		}
		Series series = Series.of(values);
		double low = series.at(0);
		double high = low;
		for (int i = 1; i < series.size(); i++) {
			low = Math.min(low, series.at(i));
			high = Math.max(high, series.at(i));
		}
		double range = Math.max(high - low, 0.001);
		int color = trendColor(series.change(lowerIsBetter));
		int previous = -1;
		for (int column = 0; column < width; column++) {
			double share = (series.at(column * (series.size() - 1) / (width - 1)) - low) / range;
			int pointY = y + height - 1 - (int) Math.round(share * (height - 1));
			int from = previous < 0 ? pointY : previous;
			if (pointY != from) {
				color = stepColor(from, pointY, lowerIsBetter);
			}
			canvas.fill(x + column, Math.min(from, pointY), x + column + 1, Math.max(from, pointY) + 1, color);
			previous = pointY;
		}
	}

	private static int stepColor(int fromY, int toY, boolean lowerIsBetter) {
		return (toY > fromY) == lowerIsBetter ? Theme.GOOD : Theme.BAD;
	}

	void render(int x, int y, int width, int height, Mode mode, int mouseX, int mouseY) {
		if (series.size() == 0) {
			return;
		}
		String price = Format.value(texts, mechanic, Math.round(series.last() * 10) / 10.0);
		canvas.text(price, x + 6, y + 5, Theme.TEXT);
		double change = series.change(mechanic.lowerIsBetter());
		if (!Double.isNaN(change)) {
			canvas.text(Format.signed(mechanic.lowerIsBetter() ? -change : change), x + 12 + canvas.textWidth(price), y + 5, color);
		}
		canvas.text(Theme.fit(canvas, texts.get(mechanic.lowerIsBetter() ? "mechanicstraining.chart.down_better" : "mechanicstraining.chart.up_better"), width - 12), x + 6, y + 16, Theme.MUTED);

		left = x + 30;
		right = x + width - 8;
		top = y + 30;
		bottom = y + height - 14;
		List<Series.Candle> candles = series.candles((right - left) / CANDLE_SLOT);
		range(candles);
		grid(x);
		if (mode == Mode.LINE) {
			line();
		} else {
			candles(candles);
		}
		median(x);
		axis(y + height - 10);

		if (mouseX >= left && mouseX < right && mouseY >= top && mouseY <= bottom) {
			if (mode == Mode.LINE) {
				pointTooltip(mouseX);
			} else {
				candleTooltip(candles, mouseX);
			}
		}
	}

	private void range(List<Series.Candle> candles) {
		min = candles.stream().mapToDouble(Series.Candle::low).min().orElse(0);
		max = candles.stream().mapToDouble(Series.Candle::high).max().orElse(1);
		double padding = Math.max((max - min) * 0.1, 0.5);
		min = Math.max(0, min - padding);
		max += padding;
	}

	private int screenY(double value) {
		double share = (value - min) / (max - min);
		return bottom - (int) Math.round(Math.max(0, Math.min(1, share)) * (bottom - top));
	}

	private void grid(int x) {
		for (int step = 0; step <= 4; step++) {
			double value = min + (max - min) * step / 4;
			int lineY = screenY(value);
			canvas.fill(left, lineY, right, lineY + 1, Theme.BORDER);
			canvas.text(Format.number(value), x + 6, lineY - 4, Theme.MUTED);
		}
	}

	private int pointX(int index) {
		return series.size() == 1 ? (left + right) / 2 : left + (int) ((long) (right - left - 1) * index / (series.size() - 1));
	}

	private int indexAt(int column) {
		return (int) Math.round((double) (column - left) * (series.size() - 1) / Math.max(1, right - left - 1));
	}

	private void line() {
		int area = color & 0x00FFFFFF | 0x30000000;
		if (series.size() == 1) {
			canvas.fill(pointX(0) - 1, screenY(series.at(0)) - 1, pointX(0) + 2, screenY(series.at(0)) + 2, color);
			return;
		}
		double step = (double) (series.size() - 1) / Math.max(1, right - left - 1);
		int previous = screenY(series.at(0));
		int stroke = color;
		for (int column = left; column < right; column++) {
			double position = (column - left) * step;
			int index = Math.min(series.size() - 2, (int) position);
			double value = series.at(index) + (series.at(index + 1) - series.at(index)) * (position - index);
			int pointY = screenY(value);
			canvas.fill(column, pointY, column + 1, bottom, area);
			if (pointY != previous) {
				stroke = stepColor(previous, pointY, mechanic.lowerIsBetter());
			}
			canvas.fill(column, Math.min(previous, pointY), column + 1, Math.max(previous, pointY) + 2, stroke);
			previous = pointY;
		}
	}

	private void candles(List<Series.Candle> candles) {
		int slot = Math.min(16, (right - left) / candles.size());
		for (int i = 0; i < candles.size(); i++) {
			Series.Candle candle = candles.get(i);
			double gain = mechanic.lowerIsBetter() ? candle.open() - candle.close() : candle.close() - candle.open();
			int body = Math.abs(gain) < 0.001 ? Theme.NEUTRAL : gain > 0 ? Theme.GOOD : Theme.BAD;
			int candleX = left + i * slot;
			int middle = candleX + slot / 2;
			int high = screenY(candle.high());
			int low = screenY(candle.low());
			canvas.fill(middle, Math.min(high, low), middle + 1, Math.max(high, low) + 1, body);
			int open = screenY(candle.open());
			int close = screenY(candle.close());
			canvas.fill(candleX + 1, Math.min(open, close), candleX + Math.max(2, slot - 1), Math.max(open, close) + 1, body);
		}
	}

	private void median(int x) {
		double median = Summary.median(attempts.stream().map(Attempt::value).toList());
		if (median < min || median > max) {
			return;
		}
		int lineY = screenY(median);
		for (int dash = left; dash < right; dash += 6) {
			canvas.fill(dash, lineY, Math.min(right, dash + 3), lineY + 1, Theme.ACCENT);
		}
		String label = texts.get("mechanicstraining.stat.median") + " " + Format.number(median);
		canvas.text(label, right - canvas.textWidth(label), lineY - 9, Theme.ACCENT);
	}

	private void axis(int y) {
		String first = date(attempts.getFirst(), DAY);
		String last = date(attempts.getLast(), DAY);
		canvas.text(first, left, y, Theme.MUTED);
		canvas.text(last, right - canvas.textWidth(last), y, Theme.MUTED);
	}

	private void pointTooltip(int mouseX) {
		int index = Math.max(0, Math.min(series.size() - 1, indexAt(mouseX)));
		int pointX = pointX(index);
		int pointY = screenY(series.at(index));
		crosshair(pointX, pointY);
		canvas.fill(pointX - 2, pointY - 2, pointX + 3, pointY + 3, Theme.TEXT);
		Attempt attempt = attempts.get(index);
		tooltip(pointX,
				date(attempt, MOMENT),
				texts.get("mechanicstraining.chart.tooltip.value", index + 1, Format.value(texts, mechanic, attempt.value())),
				texts.get("mechanicstraining.chart.tooltip.average", Format.number(series.at(index))));
	}

	private void candleTooltip(List<Series.Candle> candles, int mouseX) {
		int slot = Math.min(16, (right - left) / candles.size());
		int index = (mouseX - left) / slot;
		if (index >= candles.size()) {
			return;
		}
		Series.Candle candle = candles.get(index);
		int middle = left + index * slot + slot / 2;
		crosshair(middle, screenY(candle.close()));
		List<Double> values = attempts.subList(candle.from(), candle.to()).stream().map(Attempt::value).toList();
		double best = values.stream().reduce(values.getFirst(),
				(a, b) -> Summary.isBetter(b, a, mechanic.lowerIsBetter()) ? b : a);
		tooltip(middle,
				date(attempts.get(candle.from()), DAY) + " - " + date(attempts.get(candle.to() - 1), DAY),
				texts.get("mechanicstraining.chart.tooltip.count", values.size()),
				texts.get("mechanicstraining.chart.tooltip.best", Format.number(best)),
				texts.get("mechanicstraining.chart.tooltip.average", Format.number(candle.close())));
	}

	private void crosshair(int x, int y) {
		canvas.fill(x, top, x + 1, bottom, Theme.MUTED);
		canvas.fill(left, y, right, y + 1, Theme.MUTED);
	}

	private void tooltip(int anchor, String... lines) {
		int width = 0;
		for (String line : lines) {
			width = Math.max(width, canvas.textWidth(line) + 10);
		}
		int x = anchor + 8 + width > right ? anchor - 8 - width : anchor + 8;
		Theme.card(canvas, x, top, width, lines.length * 10 + 7, Theme.BORDER);
		int y = top + 4;
		for (String line : lines) {
			canvas.text(line, x + 5, y, Theme.TEXT);
			y += 10;
		}
	}

	private static String date(Attempt attempt, DateTimeFormatter format) {
		return Instant.ofEpochMilli(attempt.time()).atZone(ZoneId.systemDefault()).format(format);
	}
}
