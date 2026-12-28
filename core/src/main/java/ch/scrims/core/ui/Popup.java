package ch.scrims.core.ui;

import ch.scrims.core.Attempt;
import ch.scrims.core.Mechanic;
import ch.scrims.core.Settings;
import ch.scrims.core.Summary;

import java.util.ArrayList;
import java.util.List;

public final class Popup {
	private record Line(String text, int color) {
	}

	private record Entry(String title, String value, int color, List<Line> details, long until) {
	}

	private static final int LIMIT = 3;

	private final List<Entry> entries = new ArrayList<>();

	public void show(Texts texts, Settings settings, Attempt attempt, List<Attempt> history, long now) {
		if (!settings.showsPopup(attempt.success())) {
			return;
		}
		Mechanic mechanic = attempt.mechanic();
		boolean lower = mechanic.lowerIsBetter();
		Summary all = Summary.of(history, lower);
		String value = attempt.hasValue()
				? Format.value(texts, mechanic, attempt.value())
				: texts.get("mechanicstraining.popup.missed");
		int color = attempt.success() ? Theme.GOOD : Theme.BAD;
		List<Line> details = new ArrayList<>();
		if (!settings.compact && attempt.hasValue() && all.measured() > 1) {
			details.add(new Line(texts.get("mechanicstraining.popup.median",
					Format.number(all.median()), Format.number(all.average())), Theme.MUTED));
			double percentile = all.percentile(attempt.value(), lower);
			details.add(new Line(texts.get("mechanicstraining.popup.percentile", Format.percent(percentile)),
					percentile >= 0.5 ? Theme.GOOD : Theme.MUTED));
			List<Double> before = all.values().subList(0, all.values().size() - 1);
			boolean record = before.stream().allMatch(other -> Summary.isBetter(attempt.value(), other, lower));
			if (record) {
				details.add(new Line(texts.get("mechanicstraining.popup.record"), Theme.ACCENT));
			}
		}
		entries.removeIf(entry -> entry.title().equals(texts.get("mechanicstraining.mechanic." + mechanic.id())));
		entries.addFirst(new Entry(texts.get("mechanicstraining.mechanic." + mechanic.id()), value, color, details,
				now + settings.popupSeconds * 1000L));
		while (entries.size() > LIMIT) {
			entries.removeLast();
		}
	}

	public void render(Canvas canvas, Settings settings, long now) {
		entries.removeIf(entry -> entry.until() <= now);
		if (entries.isEmpty() || !settings.popup || !settings.enabled) {
			return;
		}
		int width = 118;
		for (Entry entry : entries) {
			width = Math.max(width, canvas.textWidth(entry.title()) + canvas.textWidth(entry.value()) + 24);
			for (Line line : entry.details()) {
				width = Math.max(width, canvas.textWidth(line.text()) + 16);
			}
		}
		int total = entries.stream().mapToInt(entry -> height(entry) + 3).sum() - 3;
		int x = switch (settings.position) {
			case TOP_LEFT, MIDDLE_LEFT -> 6;
			case TOP_CENTER, ABOVE_HOTBAR -> (canvas.width() - width) / 2;
			case TOP_RIGHT, MIDDLE_RIGHT -> canvas.width() - width - 6;
		};
		int y = switch (settings.position) {
			case TOP_LEFT, TOP_CENTER, TOP_RIGHT -> 6;
			case MIDDLE_LEFT, MIDDLE_RIGHT -> (canvas.height() - total) / 2;
			case ABOVE_HOTBAR -> canvas.height() - 62 - total;
		};
		for (Entry entry : entries) {
			int height = height(entry);
			Theme.card(canvas, x, y, width, height, Theme.withOpacity(Theme.PANEL, settings.popupOpacity));
			canvas.fill(x, y + 1, x + 2, y + height - 1, entry.color());
			canvas.text(entry.title(), x + 8, y + 5, Theme.TEXT);
			canvas.text(entry.value(), x + width - 8 - canvas.textWidth(entry.value()), y + 5, entry.color());
			int lineY = y + 17;
			for (Line line : entry.details()) {
				canvas.text(line.text(), x + 8, lineY, line.color());
				lineY += 10;
			}
			y += height + 3;
		}
	}

	private static int height(Entry entry) {
		return 17 + entry.details().size() * 10 + (entry.details().isEmpty() ? 0 : 2);
	}
}
