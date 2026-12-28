package ch.scrims.compat;

import ch.scrims.core.ui.Canvas;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public record McCanvas(GuiGraphicsExtractor graphics) implements Canvas {
	@Override
	public int width() {
		return graphics.guiWidth();
	}

	@Override
	public int height() {
		return graphics.guiHeight();
	}

	@Override
	public void fill(int x1, int y1, int x2, int y2, int color) {
		graphics.fill(x1, y1, x2, y2, color);
	}

	@Override
	public void text(String text, int x, int y, int color) {
		graphics.text(Minecraft.getInstance().font, text, x, y, color, false);
	}

	@Override
	public int textWidth(String text) {
		return Minecraft.getInstance().font.width(text);
	}

	@Override
	public void clip(int x1, int y1, int x2, int y2) {
		graphics.enableScissor(x1, y1, x2, y2);
	}

	@Override
	public void unclip() {
		graphics.disableScissor();
	}
}
