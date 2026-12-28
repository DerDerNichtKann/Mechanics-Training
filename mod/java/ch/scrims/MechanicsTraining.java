package ch.scrims;

import ch.scrims.compat.HudHook;
import ch.scrims.compat.Keys;
import ch.scrims.compat.OptionsButton;
import ch.scrims.compat.Sounds;
import ch.scrims.compat.ViewScreen;
import ch.scrims.core.Attempt;
import ch.scrims.core.AttemptStore;
import ch.scrims.core.Settings;
import ch.scrims.core.ui.Popup;
import ch.scrims.core.ui.Texts;
import ch.scrims.core.ui.Translations;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.resources.language.I18n;

import java.nio.file.Path;

public class MechanicsTraining implements ClientModInitializer {
	public static final Texts TEXTS = new Translations(() -> MechanicsTraining.settings.language, I18n::get);

	private static AttemptStore store;
	private static Settings settings;
	private static Tracker tracker;
	private static final Popup POPUP = new Popup();

	@Override
	public void onInitializeClient() {
		Path directory = Path.of(System.getProperty("mechanicstraining.dir",
				Path.of(System.getProperty("user.home"), ".mechanicstraining").toString()));
		store = new AttemptStore(directory);
		settings = Settings.load(directory);
		tracker = new Tracker(settings, MechanicsTraining::record);

		KeyMapping open = Keys.register("key.mechanicstraining.open", InputConstants.KEY_K);
		ClientTickEvents.START_CLIENT_TICK.register(client -> tracker.startTick());
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			tracker.endTick(client);
			while (open.consumeClick()) {
				ViewScreen.open(null);
			}
		});
		OptionsButton.register();
		HudHook.register(canvas -> POPUP.render(canvas, settings, System.currentTimeMillis()));
	}

	public static void record(Attempt attempt) {
		if (!settings.tracks(attempt.mechanic())) {
			return;
		}
		store.add(attempt);
		POPUP.show(TEXTS, settings, attempt, store.of(attempt.mechanic(), 0), System.currentTimeMillis());
		if (settings.sound && attempt.success()) {
			Sounds.success();
		}
	}

	public static AttemptStore store() {
		return store;
	}

	public static Settings settings() {
		return settings;
	}

	public static Tracker tracker() {
		return tracker;
	}
}
