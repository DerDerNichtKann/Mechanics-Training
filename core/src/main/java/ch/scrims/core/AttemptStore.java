package ch.scrims.core;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

public final class AttemptStore {
	private final Path file;
	private final List<Attempt> attempts = new ArrayList<>();

	public AttemptStore(Path directory) {
		this.file = directory.resolve("attempts.jsonl");
		load();
	}

	public Path directory() {
		return file.getParent();
	}

	public List<Attempt> all() {
		return attempts;
	}

	public List<Attempt> of(Mechanic mechanic, long since) {
		return attempts.stream()
				.filter(attempt -> attempt.mechanic() == mechanic && attempt.time() >= since)
				.toList();
	}

	public void add(Attempt attempt) {
		attempts.add(attempt);
		write(encode(attempt) + "\n", StandardOpenOption.APPEND);
	}

	public void clear(Mechanic mechanic) {
		try {
			if (Files.exists(file)) {
				Files.copy(file, file.resolveSibling("attempts.backup.jsonl"), StandardCopyOption.REPLACE_EXISTING);
			}
		} catch (IOException exception) {
			throw new UncheckedIOException(exception);
		}
		load();
		attempts.removeIf(attempt -> attempt.mechanic() == mechanic);
		StringBuilder lines = new StringBuilder();
		attempts.forEach(attempt -> lines.append(encode(attempt)).append('\n'));
		write(lines.toString(), StandardOpenOption.TRUNCATE_EXISTING);
	}

	public Path exportCsv() {
		StringBuilder csv = new StringBuilder("time,mechanic,value,success\n");
		for (Attempt attempt : attempts) {
			csv.append(Instant.ofEpochMilli(attempt.time()).atZone(ZoneId.systemDefault()).toLocalDateTime())
					.append(',').append(attempt.mechanic().id())
					.append(',').append(attempt.hasValue() ? String.valueOf(attempt.value()) : "")
					.append(',').append(attempt.success())
					.append('\n');
		}
		Path target = file.resolveSibling("statistics.csv");
		try {
			Files.createDirectories(target.getParent());
			Files.writeString(target, csv, StandardCharsets.UTF_8);
		} catch (IOException exception) {
			throw new UncheckedIOException(exception);
		}
		return target;
	}

	private void load() {
		attempts.clear();
		if (!Files.exists(file)) {
			return;
		}
		try {
			for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
				Attempt attempt = decode(line);
				if (attempt != null) {
					attempts.add(attempt);
				}
			}
		} catch (IOException exception) {
			throw new UncheckedIOException(exception);
		}
	}

	private void write(String content, StandardOpenOption mode) {
		try {
			Files.createDirectories(file.getParent());
			Files.writeString(file, content, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.WRITE, mode);
		} catch (IOException exception) {
			throw new UncheckedIOException(exception);
		}
	}

	private static String encode(Attempt attempt) {
		JsonObject json = new JsonObject();
		json.addProperty("m", attempt.mechanic().id());
		json.addProperty("t", attempt.time());
		if (attempt.hasValue()) {
			json.addProperty("v", attempt.value());
		}
		json.addProperty("s", attempt.success());
		return json.toString();
	}

	private static Attempt decode(String line) {
		try {
			JsonObject json = JsonParser.parseString(line).getAsJsonObject();
			Mechanic mechanic = Mechanic.byId(json.get("m").getAsString());
			if (mechanic == null) {
				return null;
			}
			double value = json.has("v") ? json.get("v").getAsDouble() : Double.NaN;
			return new Attempt(mechanic, json.get("t").getAsLong(), value, json.get("s").getAsBoolean());
		} catch (RuntimeException ignored) {
			return null;
		}
	}
}
