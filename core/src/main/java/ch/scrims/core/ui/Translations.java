package ch.scrims.core.ui;

import ch.scrims.core.Settings;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

public final class Translations implements Texts {
	private final Supplier<Settings.Language> language;
	private final Texts game;
	private final Map<Settings.Language, Map<String, String>> loaded = new HashMap<>();

	public Translations(Supplier<Settings.Language> language, Texts game) {
		this.language = language;
		this.game = game;
	}

	@Override
	public String get(String key, Object... args) {
		Settings.Language chosen = language.get();
		if (chosen.file() == null) {
			return game.get(key, args);
		}
		String pattern = loaded.computeIfAbsent(chosen, Translations::load).get(key);
		return pattern == null ? game.get(key, args) : String.format(pattern, args);
	}

	private static Map<String, String> load(Settings.Language language) {
		String path = "/assets/mechanicstraining/lang/" + language.file() + ".json";
		try (InputStream stream = Translations.class.getResourceAsStream(path)) {
			Map<String, String> entries = new HashMap<>();
			if (stream != null) {
				JsonObject json = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
				json.entrySet().forEach(entry -> entries.put(entry.getKey(), entry.getValue().getAsString()));
			}
			return entries;
		} catch (IOException exception) {
			throw new UncheckedIOException(exception);
		}
	}
}
