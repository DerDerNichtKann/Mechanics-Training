package ch.scrims.compat;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.network.chat.Component;

public final class OptionsButton {
	private OptionsButton() {
	}

	public static void register() {
		ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
			if (screen instanceof OptionsScreen) {
				net.fabricmc.fabric.api.client.screen.v1.Screens.getWidgets(screen).add(Button
						.builder(Component.literal("Mechanics Training"), button -> ViewScreen.open(screen))
						.bounds(width - 110, 6, 104, 20)
						.build());
			}
		});
	}
}
