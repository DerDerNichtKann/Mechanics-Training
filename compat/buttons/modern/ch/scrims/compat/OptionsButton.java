package ch.scrims.compat;

import ch.scrims.MechanicsTraining;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.network.chat.Component;

import java.util.Comparator;

public final class OptionsButton {
	private OptionsButton() {
	}

	public static void register() {
		ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
			if (!(screen instanceof OptionsScreen) || !MechanicsTraining.settings().optionsButton) {
				return;
			}
			var widgets = net.fabricmc.fabric.api.client.screen.v1.Screens.getWidgets(screen);
			widgets.stream().max(Comparator.comparingInt(AbstractWidget::getY)).ifPresent(done -> widgets.add(Button
					.builder(Component.literal("MT"), button -> ViewScreen.open(screen))
					.bounds(done.getX() + done.getWidth() + 4, done.getY(), 20, 20)
					.tooltip(Tooltip.create(Component.literal("Mechanics Training")))
					.build()));
		});
	}
}
