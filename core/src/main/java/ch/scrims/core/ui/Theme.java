package ch.scrims.core.ui;

public final class Theme {
	public static final int BACKDROP = 0xD90B0D12;
	public static final int PANEL = 0xF2141821;
	public static final int CARD = 0xFF1C2230;
	public static final int CARD_HOVER = 0xFF262E40;
	public static final int BORDER = 0xFF2C3447;
	public static final int TEXT = 0xFFF2F4F8;
	public static final int MUTED = 0xFF8B94A8;
	public static final int ACCENT = 0xFFFFB547;
	public static final int ACCENT_DIM = 0xFF6B5130;
	public static final int GOOD = 0xFF4ADE80;
	public static final int BAD = 0xFFF87171;
	public static final int NEUTRAL = 0xFF60A5FA;

	private Theme() {
	}

	static int withOpacity(int color, int percent) {
		int alpha = Math.clamp(percent, 0, 100) * 255 / 100;
		return alpha << 24 | color & 0xFFFFFF;
	}

	static void card(Canvas canvas, int x, int y, int width, int height, int color) {
		canvas.fill(x + 1, y, x + width - 1, y + 1, color);
		canvas.fill(x, y + 1, x + width, y + height - 1, color);
		canvas.fill(x + 1, y + height - 1, x + width - 1, y + height, color);
	}

	static String fit(Canvas canvas, String text, int width) {
		if (canvas.textWidth(text) <= width) {
			return text;
		}
		String shortened = text;
		while (!shortened.isEmpty() && canvas.textWidth(shortened + "..") > width) {
			shortened = shortened.substring(0, shortened.length() - 1);
		}
		return shortened + "..";
	}
}
