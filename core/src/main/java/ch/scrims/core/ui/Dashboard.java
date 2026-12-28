package ch.scrims.core.ui;

import ch.scrims.core.Attempt;
import ch.scrims.core.AttemptStore;
import ch.scrims.core.Mechanic;
import ch.scrims.core.Settings;
import ch.scrims.core.Summary;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public final class Dashboard {
	public enum Tab {
		OVERVIEW, STATISTICS, SETTINGS
	}

	public enum Period {
		TODAY, WEEK, MONTH, ALL
	}

	private record Area(int x, int y, int width, int height, Runnable action) {
		boolean contains(double px, double py) {
			return px >= x && px < x + width && py >= y && py < y + height;
		}
	}

	private static final int HEADER = 24;
	private static final int ROW = 16;
	private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd.MM.");
	private static final DateTimeFormatter MOMENT = DateTimeFormatter.ofPattern("dd.MM. HH:mm");

	private final Texts texts;
	private final AttemptStore store;
	private final Settings settings;
	private final Runnable close;
	private final List<Area> areas = new ArrayList<>();

	private Tab tab = Tab.OVERVIEW;
	private Period period = Period.ALL;
	private StockChart.Mode mode = StockChart.Mode.LINE;
	private Mechanic selected = Mechanic.STUN_SLAM;
	private Mechanic confirmReset;
	private String notice = "";
	private int scroll;
	private int sidebarScroll;
	private int maxScroll;
	private int maxSidebarScroll;
	private int sidebarRight;
	private boolean draggingSlider;
	private int trackLeft;
	private int trackWidth;

	private Canvas canvas;
	private int mouseX;
	private int mouseY;
	private int clipTop;
	private int clipBottom;

	public Dashboard(Texts texts, AttemptStore store, Settings settings, Runnable close) {
		this.texts = texts;
		this.store = store;
		this.settings = settings;
		this.close = close;
	}

	public void open(Tab tab, Mechanic mechanic) {
		this.tab = tab;
		this.selected = mechanic;
		this.scroll = 0;
	}

	public void render(Canvas canvas, int mouseX, int mouseY) {
		this.canvas = canvas;
		this.mouseX = mouseX;
		this.mouseY = mouseY;
		areas.clear();
		int width = canvas.width();
		int height = canvas.height();
		canvas.fill(0, 0, width, height, Theme.BACKDROP);
		clipTop = 0;
		clipBottom = height;
		header(width);

		int top = HEADER + 4;
		int left = 6;
		sidebarRight = 0;
		if (tab == Tab.STATISTICS) {
			int sidebar = Math.clamp(width / 4, 92, 140);
			sidebar(left, top, sidebar, height - top - 6);
			sidebarRight = left + sidebar;
			left = sidebarRight + 6;
		}
		int contentWidth = width - left - 6;
		int contentHeight = height - top - 6;
		scroll = Math.clamp(scroll, 0, maxScroll);
		clip(left, top, left + contentWidth, top + contentHeight);
		int end = switch (tab) {
			case OVERVIEW -> overview(left, top - scroll, contentWidth);
			case STATISTICS -> statistics(left, top - scroll, contentWidth);
			case SETTINGS -> settingsPage(left, top - scroll, contentWidth);
		};
		unclip();
		maxScroll = Math.max(0, end + scroll - top - contentHeight);
		if (maxScroll > 0) {
			int bar = Math.max(12, contentHeight * contentHeight / (contentHeight + maxScroll));
			int barY = top + (contentHeight - bar) * scroll / maxScroll;
			canvas.fill(width - 4, barY, width - 2, barY + bar, Theme.BORDER);
		}
	}

	public boolean click(double x, double y) {
		mouseX = (int) x;
		for (int i = areas.size() - 1; i >= 0; i--) {
			Area area = areas.get(i);
			if (area.contains(x, y)) {
				area.action().run();
				return true;
			}
		}
		return false;
	}

	public boolean drag(double x) {
		if (!draggingSlider) {
			return false;
		}
		int percent = (int) Math.round((x - trackLeft) * 100 / trackWidth);
		settings.popupOpacity = Math.clamp(percent, 0, 100);
		return true;
	}

	public boolean release() {
		if (!draggingSlider) {
			return false;
		}
		draggingSlider = false;
		settings.save();
		return true;
	}

	public void scroll(double x, double amount) {
		if (x < sidebarRight) {
			sidebarScroll = Math.clamp(sidebarScroll - (int) (amount * ROW), 0, maxSidebarScroll);
		} else {
			scroll = Math.clamp(scroll - (int) (amount * 20), 0, maxScroll);
		}
	}

	private String t(String key, Object... args) {
		return texts.get("mechanicstraining." + key, args);
	}

	private String name(Mechanic mechanic) {
		return t("mechanic." + mechanic.id());
	}

	private void header(int width) {
		canvas.fill(0, 0, width, HEADER, Theme.PANEL);
		canvas.fill(0, HEADER - 1, width, HEADER, Theme.BORDER);
		int x = 8;
		if (width >= 420) {
			canvas.text(t("title"), x, 8, Theme.ACCENT);
			x += canvas.textWidth(t("title")) + 14;
		}
		for (Tab other : Tab.values()) {
			String label = t("tab." + other.name().toLowerCase());
			x += chip(x, 5, label, other == tab, () -> {
				tab = other;
				scroll = 0;
				notice = "";
			}) + 4;
		}
		int closeWidth = 14;
		chip(width - closeWidth - 6, 5, "x", false, close);
		String power = t(settings.enabled ? "on" : "off");
		int powerWidth = canvas.textWidth(power) + 10;
		chip(width - closeWidth - 10 - powerWidth, 5, power, settings.enabled, () -> {
			settings.enabled = !settings.enabled;
			settings.save();
		});
	}

	private int chip(int x, int y, String label, boolean active, Runnable action) {
		int width = canvas.textWidth(label) + 10;
		int color = active ? Theme.ACCENT_DIM : hovered(x, y, width, 14) ? Theme.CARD_HOVER : Theme.CARD;
		Theme.card(canvas, x, y, width, 14, color);
		canvas.text(label, x + 5, y + 3, active ? Theme.ACCENT : Theme.TEXT);
		area(x, y, width, 14, action);
		return width;
	}

	private boolean hovered(int x, int y, int width, int height) {
		return mouseX >= x && mouseX < x + width && mouseY >= Math.max(y, clipTop) && mouseY < Math.min(y + height, clipBottom);
	}

	private void area(int x, int y, int width, int height, Runnable action) {
		int top = Math.max(y, clipTop);
		int bottom = Math.min(y + height, clipBottom);
		if (bottom > top) {
			areas.add(new Area(x, top, width, bottom - top, action));
		}
	}

	private void clip(int x1, int y1, int x2, int y2) {
		clipTop = y1;
		clipBottom = y2;
		canvas.clip(x1, y1, x2, y2);
	}

	private void unclip() {
		canvas.unclip();
		clipTop = 0;
		clipBottom = canvas.height();
	}

	private void sidebar(int x, int y, int width, int height) {
		Theme.card(canvas, x, y, width, height, Theme.PANEL);
		maxSidebarScroll = Math.max(0, Mechanic.values().length * ROW + 4 - height);
		sidebarScroll = Math.clamp(sidebarScroll, 0, maxSidebarScroll);
		clip(x, y + 2, x + width, y + height - 2);
		int rowY = y + 2 - sidebarScroll;
		for (Mechanic mechanic : Mechanic.values()) {
			boolean active = mechanic == selected;
			if (active || hovered(x, rowY, width, ROW)) {
				canvas.fill(x + 2, rowY, x + width - 2, rowY + ROW, active ? Theme.ACCENT_DIM : Theme.CARD_HOVER);
			}
			canvas.fill(x + 6, rowY + 6, x + 9, rowY + 9, settings.tracks(mechanic) ? Theme.GOOD : Theme.BORDER);
			canvas.text(Theme.fit(canvas, name(mechanic), width - 18), x + 13, rowY + 4, active ? Theme.ACCENT : Theme.TEXT);
			area(x, rowY, width, ROW, () -> {
				selected = mechanic;
				scroll = 0;
				notice = "";
				confirmReset = null;
			});
			rowY += ROW;
		}
		unclip();
	}

	private long since() {
		ZoneId zone = ZoneId.systemDefault();
		LocalDate today = LocalDate.now(zone);
		return switch (period) {
			case TODAY -> today.atStartOfDay(zone).toInstant().toEpochMilli();
			case WEEK -> today.minusDays(6).atStartOfDay(zone).toInstant().toEpochMilli();
			case MONTH -> today.minusDays(29).atStartOfDay(zone).toInstant().toEpochMilli();
			case ALL -> 0;
		};
	}

	private int periods(int x, int y) {
		for (Period other : Period.values()) {
			x += chip(x, y, t("period." + other.name().toLowerCase()), other == period, () -> period = other) + 4;
		}
		return y + 18;
	}

	private int tiles(int x, int y, int width, List<String[]> tiles) {
		int columns = Math.clamp(width / 92, 2, tiles.size());
		int tileWidth = (width - (columns - 1) * 4) / columns;
		for (int i = 0; i < tiles.size(); i++) {
			int tileX = x + (i % columns) * (tileWidth + 4);
			int tileY = y + (i / columns) * 32;
			Theme.card(canvas, tileX, tileY, tileWidth, 28, Theme.CARD);
			canvas.text(Theme.fit(canvas, tiles.get(i)[0], tileWidth - 8), tileX + 5, tileY + 4, Theme.MUTED);
			canvas.text(Theme.fit(canvas, tiles.get(i)[1], tileWidth - 8), tileX + 5, tileY + 16, Theme.TEXT);
		}
		return y + ((tiles.size() + columns - 1) / columns) * 32;
	}

	private String[] tile(String key, String value) {
		return new String[]{t("stat." + key), value};
	}

	private int overview(int x, int y, int width) {
		y = periods(x, y);
		long since = since();
		List<Attempt> attempts = store.all().stream().filter(attempt -> attempt.time() >= since).toList();
		long successes = attempts.stream().filter(Attempt::success).count();
		List<Summary.Day> days = Summary.days(store.all(), ZoneId.systemDefault());
		int todays = days.stream().filter(day -> day.date().equals(LocalDate.now())).mapToInt(Summary.Day::attempts).sum();
		y = tiles(x, y, width, List.of(
				tile("attempts", String.valueOf(attempts.size())),
				tile("success", attempts.isEmpty() ? "-" : Format.percent(successes / (double) attempts.size())),
				tile("today", String.valueOf(todays)),
				tile("days", String.valueOf(days.size()))));

		y += 2;
		boolean sparklines = width >= 340;
		int nameWidth = Math.max(80, width - (sparklines ? 5 : 4) * 52);
		String[] columns = {t("stat.attempts"), t("stat.success"), t("stat.median"), t("stat.trend")};
		canvas.text(t("overview.mechanic"), x + 6, y + 2, Theme.MUTED);
		for (int i = 0; i < columns.length; i++) {
			canvas.text(Theme.fit(canvas, columns[i], 50), x + nameWidth + i * 52, y + 2, Theme.MUTED);
		}
		if (sparklines) {
			canvas.text(t("overview.chart"), x + nameWidth + 208, y + 2, Theme.MUTED);
		}
		y += 13;
		for (Mechanic mechanic : Mechanic.values()) {
			Summary summary = Summary.of(store.of(mechanic, since), mechanic.lowerIsBetter());
			Theme.card(canvas, x, y, width, 14, hovered(x, y, width, 14) ? Theme.CARD_HOVER : Theme.CARD);
			canvas.text(Theme.fit(canvas, name(mechanic), nameWidth - 10), x + 6, y + 3,
					settings.tracks(mechanic) ? Theme.TEXT : Theme.MUTED);
			boolean empty = summary.attempts() == 0;
			canvas.text(String.valueOf(summary.attempts()), x + nameWidth, y + 3, empty ? Theme.MUTED : Theme.TEXT);
			canvas.text(empty ? "-" : Format.percent(summary.successRate()), x + nameWidth + 52, y + 3, Theme.TEXT);
			canvas.text(Format.number(summary.median()), x + nameWidth + 104, y + 3, Theme.TEXT);
			canvas.text(Format.signed(mechanic.lowerIsBetter() ? -summary.trend() : summary.trend()), x + nameWidth + 156, y + 3, trendColor(summary.trend()));
			if (sparklines) {
				StockChart.sparkline(canvas, store.of(mechanic, since), mechanic.lowerIsBetter(), x + nameWidth + 208, y + 2, 44, 10);
			}
			area(x, y, width, 14, () -> {
				tab = Tab.STATISTICS;
				selected = mechanic;
				scroll = 0;
			});
			y += 16;
		}

		y += 4;
		List<Summary.Day> recent = days.subList(Math.max(0, days.size() - 14), days.size());
		return bars(x, y, width, t("chart.activity"),
				recent.stream().map(day -> day.date().format(DAY)).toList(),
				recent.stream().map(day -> (double) day.attempts()).toList());
	}

	private static int trendColor(double trend) {
		if (Double.isNaN(trend) || Math.abs(trend) < 0.005) {
			return Theme.MUTED;
		}
		return trend > 0 ? Theme.GOOD : Theme.BAD;
	}

	private int statistics(int x, int y, int width) {
		Mechanic mechanic = selected;
		canvas.text(name(mechanic), x + 2, y + 2, Theme.ACCENT);
		String toggle = t(settings.disabled.contains(mechanic.id()) ? "off" : "on");
		chip(x + width - canvas.textWidth(toggle) - 10, y, toggle, !settings.disabled.contains(mechanic.id()), () -> {
			settings.toggle(mechanic);
			settings.save();
		});
		y += 14;
		y = wrapped(x + 2, y, width - 4, t("mechanic." + mechanic.id() + ".desc"), Theme.MUTED) + 4;
		y = periods(x, y);

		boolean lower = mechanic.lowerIsBetter();
		List<Attempt> attempts = store.of(mechanic, since());
		if (attempts.isEmpty()) {
			Theme.card(canvas, x, y, width, 30, Theme.CARD);
			canvas.text(Theme.fit(canvas, t("empty"), width - 12), x + 6, y + 11, Theme.MUTED);
			return y + 34;
		}
		Summary summary = Summary.of(attempts, lower);
		y = tiles(x, y, width, List.of(
				tile("attempts", String.valueOf(summary.attempts())),
				tile("success", Format.percent(summary.successRate())),
				tile("best", Format.value(texts, mechanic, summary.best())),
				tile("median", Format.value(texts, mechanic, summary.median())),
				tile("average", Format.value(texts, mechanic, summary.average())),
				tile("deviation", Format.number(summary.deviation())),
				tile("beats_average", Format.percent(summary.betterThanAverage())),
				tile("trend", Format.signed(lower ? -summary.trend() : summary.trend()))));

		if (summary.measured() > 0) {
			y = stock(x, y, width, mechanic, attempts);
		}

		Attempt last = attempts.getLast();
		Theme.card(canvas, x, y, width, 26, Theme.CARD);
		String lastText = last.hasValue()
				? t("last", Format.value(texts, mechanic, last.value()), Format.percent(summary.percentile(last.value(), lower)))
				: t("last_missed");
		canvas.text(Theme.fit(canvas, lastText, width - 12), x + 6, y + 4, last.success() ? Theme.GOOD : Theme.BAD);
		canvas.text(Theme.fit(canvas, trendText(summary.trend()), width - 12), x + 6, y + 15, trendColor(summary.trend()));
		y += 30;

		if (summary.measured() == 0) {
			return actions(x, y, mechanic);
		}
		y = split(x, y, width, summary);
		y = histogram(x, y, width, mechanic, summary.values());
		y = daily(x, y, width, mechanic, attempts);
		y = recent(x, y, width, mechanic, attempts, summary);
		return actions(x, y, mechanic);
	}

	private String trendText(double trend) {
		if (Double.isNaN(trend)) {
			return t("trend.unknown");
		}
		if (Math.abs(trend) < 0.005) {
			return t("trend.same");
		}
		return t(trend > 0 ? "trend.better" : "trend.worse", Format.percent(Math.abs(trend)));
	}

	private int split(int x, int y, int width, Summary summary) {
		Theme.card(canvas, x, y, width, 40, Theme.CARD);
		canvas.text(Theme.fit(canvas, t("chart.split"), width - 12), x + 6, y + 4, Theme.MUTED);
		int inner = width - 12;
		int better = (int) Math.round(inner * summary.betterThanMedian());
		int equal = (int) Math.round(inner * summary.equalToMedian());
		canvas.fill(x + 6, y + 16, x + 6 + better, y + 23, Theme.GOOD);
		canvas.fill(x + 6 + better, y + 16, x + 6 + better + equal, y + 23, Theme.NEUTRAL);
		canvas.fill(x + 6 + better + equal, y + 16, x + 6 + inner, y + 23, Theme.BAD);
		int legend = x + 6;
		legend += legend(legend, y + 28, Theme.GOOD, t("split.better", Format.percent(summary.betterThanMedian())));
		legend += legend(legend, y + 28, Theme.NEUTRAL, t("split.equal", Format.percent(summary.equalToMedian())));
		legend(legend, y + 28, Theme.BAD, t("split.worse", Format.percent(summary.worseThanMedian())));
		return y + 44;
	}

	private int legend(int x, int y, int color, String label) {
		canvas.fill(x, y + 2, x + 4, y + 6, color);
		canvas.text(label, x + 7, y, Theme.TEXT);
		return canvas.textWidth(label) + 17;
	}

	private int stock(int x, int y, int width, Mechanic mechanic, List<Attempt> attempts) {
		int height = Math.clamp(canvas.height() - 110, 120, 170);
		Theme.card(canvas, x, y, width, height, Theme.CARD);
		new StockChart(canvas, texts, mechanic, attempts).render(x, y, width, height, mode, mouseX,
				mouseY >= clipTop && mouseY < clipBottom ? mouseY : -1);
		int right = x + width - 4;
		for (StockChart.Mode other : new StockChart.Mode[]{StockChart.Mode.CANDLES, StockChart.Mode.LINE}) {
			String label = t("chart." + other.name().toLowerCase());
			right -= canvas.textWidth(label) + 10;
			chip(right, y + 2, label, other == mode, () -> mode = other);
			right -= 3;
		}
		return y + height + 4;
	}

	private int histogram(int x, int y, int width, Mechanic mechanic, List<Double> values) {
		double min = values.stream().mapToDouble(Double::doubleValue).min().orElse(0);
		double max = values.stream().mapToDouble(Double::doubleValue).max().orElse(0);
		double size = Math.max(1, Math.ceil((max - min + 1) / 12));
		int buckets = (int) Math.floor((max - min) / size) + 1;
		double[] counts = new double[buckets];
		for (double value : values) {
			counts[(int) Math.floor((value - min) / size)]++;
		}
		List<String> labels = new ArrayList<>();
		List<Double> amounts = new ArrayList<>();
		for (int i = 0; i < buckets; i++) {
			labels.add(Format.number(min + i * size));
			amounts.add(counts[i]);
		}
		return bars(x, y, width, t("chart.distribution." + mechanic.unit().name().toLowerCase()), labels, amounts);
	}

	private int bars(int x, int y, int width, String title, List<String> labels, List<Double> values) {
		int height = 78;
		Theme.card(canvas, x, y, width, height, Theme.CARD);
		canvas.text(Theme.fit(canvas, title, width - 12), x + 6, y + 4, Theme.MUTED);
		if (values.isEmpty()) {
			canvas.text(Theme.fit(canvas, t("empty"), width - 12), x + 6, y + 34, Theme.MUTED);
			return y + height + 4;
		}
		double top = Math.max(1, values.stream().mapToDouble(Double::doubleValue).max().orElse(1));
		int slot = Math.min(44, (width - 12) / values.size());
		int base = y + height - 14;
		int plot = height - 40;
		for (int i = 0; i < values.size(); i++) {
			int barX = x + 6 + i * slot;
			int barHeight = (int) Math.round(plot * values.get(i) / top);
			canvas.fill(barX + 1, base - barHeight, barX + slot - 1, base, Theme.ACCENT);
			String amount = Format.number(values.get(i));
			if (canvas.textWidth(amount) < slot) {
				canvas.text(amount, barX + (slot - canvas.textWidth(amount)) / 2, base - barHeight - 9, Theme.TEXT);
			}
			int every = Math.max(1, (canvas.textWidth("00.00.") + 4 + slot - 1) / Math.max(1, slot));
			if (i % every == 0) {
				canvas.text(labels.get(i), barX + 1, base + 3, Theme.MUTED);
			}
		}
		return y + height + 4;
	}

	private int daily(int x, int y, int width, Mechanic mechanic, List<Attempt> attempts) {
		List<Summary.Day> days = Summary.days(attempts, ZoneId.systemDefault());
		List<Summary.Day> recent = days.subList(Math.max(0, days.size() - 7), days.size());
		int height = 16 + recent.size() * 11;
		Theme.card(canvas, x, y, width, height, Theme.CARD);
		canvas.text(t("chart.daily"), x + 6, y + 4, Theme.MUTED);
		int rowY = y + 15;
		double previous = Double.NaN;
		for (Summary.Day day : recent) {
			canvas.text(day.date().format(DAY), x + 6, rowY, Theme.TEXT);
			canvas.text(day.attempts() + "x", x + 48, rowY, Theme.MUTED);
			canvas.text(Format.percent(day.successes() / (double) day.attempts()), x + 82, rowY, Theme.TEXT);
			int color = Theme.TEXT;
			if (!Double.isNaN(previous) && !Double.isNaN(day.median()) && previous != day.median()) {
				color = Summary.isBetter(day.median(), previous, mechanic.lowerIsBetter()) ? Theme.GOOD : Theme.BAD;
			}
			canvas.text(Theme.fit(canvas, Format.value(texts, mechanic, day.median()), width - 120), x + 116, rowY, color);
			previous = day.median();
			rowY += 11;
		}
		return y + height + 4;
	}

	private int recent(int x, int y, int width, Mechanic mechanic, List<Attempt> attempts, Summary summary) {
		List<Attempt> last = attempts.subList(Math.max(0, attempts.size() - 10), attempts.size()).reversed();
		int height = 16 + last.size() * 11;
		Theme.card(canvas, x, y, width, height, Theme.CARD);
		canvas.text(t("chart.recent"), x + 6, y + 4, Theme.MUTED);
		int rowY = y + 15;
		for (Attempt attempt : last) {
			canvas.fill(x + 6, rowY + 2, x + 9, rowY + 5, attempt.success() ? Theme.GOOD : Theme.BAD);
			canvas.text(Instant.ofEpochMilli(attempt.time()).atZone(ZoneId.systemDefault()).format(MOMENT), x + 13, rowY, Theme.MUTED);
			canvas.text(attempt.hasValue() ? Format.value(texts, mechanic, attempt.value()) : t("popup.missed"),
					x + 80, rowY, Theme.TEXT);
			if (attempt.hasValue() && width >= 180) {
				String rank = Format.percent(summary.percentile(attempt.value(), mechanic.lowerIsBetter()));
				canvas.text(rank, x + width - 6 - canvas.textWidth(rank), rowY, Theme.MUTED);
			}
			rowY += 11;
		}
		return y + height + 4;
	}

	private int actions(int x, int y, Mechanic mechanic) {
		int left = x;
		left += chip(left, y, t("export"), false, () -> notice = t("exported", store.exportCsv().toString())) + 4;
		boolean confirm = confirmReset == mechanic;
		chip(left, y, t(confirm ? "reset.confirm" : "reset"), confirm, () -> {
			if (confirmReset == mechanic) {
				store.clear(mechanic);
				confirmReset = null;
			} else {
				confirmReset = mechanic;
			}
		});
		y += 18;
		if (!notice.isEmpty()) {
			y = wrapped(x, y, canvas.width() - x - 6, notice, Theme.MUTED);
		}
		return y;
	}

	private int settingsPage(int x, int y, int width) {
		String language = switch (settings.language) {
			case AUTO -> t("language.auto");
			case DEUTSCH -> "Deutsch";
			case ENGLISH -> "English";
		};
		y = option(x, y, width, t("setting.language"), language, () -> {
			Settings.Language[] languages = Settings.Language.values();
			settings.language = languages[(settings.language.ordinal() + 1) % languages.length];
		});
		y = toggle(x, y, width, t("setting.enabled"), null, settings.enabled, () -> settings.enabled = !settings.enabled);
		y = toggle(x, y, width, t("setting.popup"), null, settings.popup, () -> settings.popup = !settings.popup);
		y = toggle(x, y, width, t("setting.popup_success"), null, settings.popupSuccess, () -> settings.popupSuccess = !settings.popupSuccess);
		y = toggle(x, y, width, t("setting.popup_failure"), null, settings.popupFailure, () -> settings.popupFailure = !settings.popupFailure);
		y = toggle(x, y, width, t("setting.compact"), null, settings.compact, () -> settings.compact = !settings.compact);
		y = toggle(x, y, width, t("setting.sound"), null, settings.sound, () -> settings.sound = !settings.sound);
		y = toggle(x, y, width, t("setting.options_button"), null, settings.optionsButton, () -> settings.optionsButton = !settings.optionsButton);
		y = option(x, y, width, t("setting.position"), t("position." + settings.position.name().toLowerCase()), () -> {
			Settings.Position[] positions = Settings.Position.values();
			settings.position = positions[(settings.position.ordinal() + 1) % positions.length];
		});
		y = option(x, y, width, t("setting.duration"), settings.popupSeconds + " s", () ->
				settings.popupSeconds = switch (settings.popupSeconds) {
					case 2 -> 3;
					case 3 -> 5;
					case 5 -> 8;
					default -> 2;
				});
		y = opacitySlider(x, y, width);
		y += 6;
		canvas.text(t("setting.mechanics"), x + 2, y, Theme.ACCENT);
		y += 12;
		for (Mechanic mechanic : Mechanic.values()) {
			y = toggle(x, y, width, name(mechanic), t("mechanic." + mechanic.id() + ".desc"),
					!settings.disabled.contains(mechanic.id()), () -> settings.toggle(mechanic));
		}
		y += 4;
		return wrapped(x + 2, y, width - 4, t("setting.folder", store.directory().toString()), Theme.MUTED);
	}

	private int toggle(int x, int y, int width, String label, String description, boolean value, Runnable change) {
		List<String> lines = description == null ? List.of() : wrap(description, width - 46);
		int height = 18 + lines.size() * 10;
		Theme.card(canvas, x, y, width, height, hovered(x, y, width, height) ? Theme.CARD_HOVER : Theme.CARD);
		canvas.text(Theme.fit(canvas, label, width - 40), x + 6, y + 5, Theme.TEXT);
		int switchX = x + width - 28;
		Theme.card(canvas, switchX, y + 4, 22, 10, value ? Theme.GOOD : Theme.BORDER);
		int knob = value ? switchX + 13 : switchX + 1;
		canvas.fill(knob, y + 5, knob + 8, y + 13, Theme.TEXT);
		int lineY = y + 16;
		for (String line : lines) {
			canvas.text(line, x + 6, lineY, Theme.MUTED);
			lineY += 10;
		}
		area(x, y, width, height, () -> {
			change.run();
			settings.save();
		});
		return y + height + 2;
	}

	private int opacitySlider(int x, int y, int width) {
		int height = 30;
		boolean highlighted = draggingSlider || hovered(x, y, width, height);
		Theme.card(canvas, x, y, width, height, highlighted ? Theme.CARD_HOVER : Theme.CARD);
		String value = settings.popupOpacity + " %";
		canvas.text(Theme.fit(canvas, t("setting.opacity"), width - canvas.textWidth(value) - 18), x + 6, y + 5, Theme.TEXT);
		canvas.text(value, x + width - 6 - canvas.textWidth(value), y + 5, Theme.ACCENT);
		trackLeft = x + 10;
		trackWidth = Math.max(1, width - 20);
		int knob = trackLeft + trackWidth * Math.clamp(settings.popupOpacity, 0, 100) / 100;
		canvas.fill(trackLeft, y + 20, trackLeft + trackWidth, y + 23, Theme.BORDER);
		canvas.fill(trackLeft, y + 20, knob, y + 23, Theme.ACCENT);
		Theme.card(canvas, knob - 3, y + 17, 7, 9, Theme.TEXT);
		area(x, y, width, height, () -> {
			draggingSlider = true;
			drag(mouseX);
		});
		return y + height + 2;
	}

	private int option(int x, int y, int width, String label, String value, Runnable change) {
		Theme.card(canvas, x, y, width, 18, hovered(x, y, width, 18) ? Theme.CARD_HOVER : Theme.CARD);
		canvas.text(Theme.fit(canvas, label, width - canvas.textWidth(value) - 18), x + 6, y + 5, Theme.TEXT);
		canvas.text(value, x + width - 6 - canvas.textWidth(value), y + 5, Theme.ACCENT);
		area(x, y, width, 18, () -> {
			change.run();
			settings.save();
		});
		return y + 20;
	}

	private List<String> wrap(String text, int width) {
		List<String> lines = new ArrayList<>();
		StringBuilder line = new StringBuilder();
		for (String word : text.split(" ")) {
			if (!line.isEmpty() && canvas.textWidth(line + " " + word) > width) {
				lines.add(line.toString());
				line.setLength(0);
			}
			if (!line.isEmpty()) {
				line.append(' ');
			}
			line.append(word);
		}
		lines.add(line.toString());
		return lines;
	}

	private int wrapped(int x, int y, int width, String text, int color) {
		for (String line : wrap(text, width)) {
			canvas.text(line, x, y, color);
			y += 10;
		}
		return y;
	}
}
