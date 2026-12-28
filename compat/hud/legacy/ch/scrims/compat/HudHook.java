package ch.scrims.compat;

import ch.scrims.core.ui.Canvas;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;

import java.util.function.Consumer;

public final class HudHook {
	private HudHook() {
	}

	public static void register(Consumer<Canvas> renderer) {
		HudRenderCallback.EVENT.register((graphics, delta) -> renderer.accept(new McCanvas(graphics)));
	}
}
