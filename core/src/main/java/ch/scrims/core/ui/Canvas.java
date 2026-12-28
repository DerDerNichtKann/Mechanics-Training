package ch.scrims.core.ui;

public interface Canvas {
	int width();

	int height();

	void fill(int x1, int y1, int x2, int y2, int color);

	void text(String text, int x, int y, int color);

	int textWidth(String text);

	void clip(int x1, int y1, int x2, int y2);

	void unclip();
}
