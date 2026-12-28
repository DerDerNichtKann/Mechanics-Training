package ch.scrims.core;

import ch.scrims.core.ui.Translations;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LanguageTest {
	private static java.util.Set<String> keys(String language) throws Exception {
		Path file = Path.of("mod/resources/assets/mechanicstraining/lang", language + ".json");
		return JsonParser.parseString(Files.readString(file)).getAsJsonObject().keySet();
	}

	@Test
	void bothLanguagesHaveTheSameKeys() throws Exception {
		assertEquals(keys("de_de"), keys("en_us"));
	}

	@Test
	void automaticUsesTheGameLanguage() {
		Translations translations = new Translations(() -> Settings.Language.AUTO, (key, args) -> "game");
		assertEquals("game", translations.get("mechanicstraining.title"));
	}
}
