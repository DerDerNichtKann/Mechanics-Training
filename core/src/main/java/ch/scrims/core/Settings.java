package ch.scrims.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;

public final class Settings {
	public enum Position {
		TOP_LEFT, TOP_CENTER, TOP_RIGHT, MIDDLE_LEFT, MIDDLE_RIGHT, ABOVE_HOTBAR
	}

	public enum Language {
		AUTO(null), DEUTSCH("de_de"), ENGLISH("en_us");

		private final String file;

		Language(String file) {
			this.file = file;
		}

		public String file() {
			return file;
		}
	}

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	public boolean enabled = true;
	public boolean popup = true;
	public boolean popupSuccess = true;
	public boolean popupFailure = true;
	public boolean sound = false;
	public boolean optionsButton = true;
	public boolean compact = false;
	public int popupSeconds = 3;
	public int popupOpacity = 50;
	public Position position = Position.MIDDLE_RIGHT;
	public Language language = Language.AUTO;
	public Set<String> disabled = new HashSet<>();

	private transient Path file;

	public static Settings load(Path directory) {
		Path file = directory.resolve("config.json");
		Settings settings = null;
		if (Files.exists(file)) {
			try {
				settings = GSON.fromJson(Files.readString(file, StandardCharsets.UTF_8), Settings.class);
			} catch (IOException | RuntimeException ignored) {
				settings = null;
			}
		}
		if (settings == null) {
			settings = new Settings();
		}
		if (settings.position == null) {
			settings.position = Position.MIDDLE_RIGHT;
		}
		if (settings.language == null) {
			settings.language = Language.AUTO;
		}
		if (settings.disabled == null) {
			settings.disabled = new HashSet<>();
		}
		settings.file = file;
		return settings;
	}

	public boolean tracks(Mechanic mechanic) {
		return enabled && !disabled.contains(mechanic.id());
	}

	public boolean showsPopup(boolean success) {
		return popup && (success ? popupSuccess : popupFailure);
	}

	public void toggle(Mechanic mechanic) {
		if (!disabled.remove(mechanic.id())) {
			disabled.add(mechanic.id());
		}
	}

	public void save() {
		try {
			Files.createDirectories(file.getParent());
			Files.writeString(file, GSON.toJson(this), StandardCharsets.UTF_8);
		} catch (IOException exception) {
			throw new UncheckedIOException(exception);
		}
	}
}
