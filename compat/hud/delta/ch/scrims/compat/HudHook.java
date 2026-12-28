package ch.scrims.compat;

import ch.scrims.core.ui.Canvas;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.resources.Identifier;

import java.util.function.Consumer;

public final class HudHook {
	private HudHook() {
	}

	public static void register(Consumer<Canvas> renderer) {
		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("mechanicstraining", "popup"),
				(graphics, delta) -> renderer.accept(new McCanvas(graphics)));
	}
}
