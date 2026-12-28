package ch.scrims.compat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

public final class Screens {
	private Screens() {
	}

	public static void open(Screen screen) {
		Minecraft.getInstance().gui.setScreen(screen);
	}
}
