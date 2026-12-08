package ppl.noboatcollisions;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.*;
import java.util.logging.Level;
import java.util.logging.Logger;

import lombok.Getter;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;
import org.yaml.snakeyaml.representer.Representer;

final class ZoneSettings {

	private final Path file;
	private final Logger logger;
	private boolean loaded;
	@Getter
	private boolean enabled;
	@Getter
	private Map<String, Zone> zones = new HashMap<>();

	ZoneSettings(Path file, Logger logger) {
		this.file = file;
		this.logger = logger;
	}

	void load() {
		try {
			if (Files.notExists(file)) write(true, new HashMap<>());
			YamlConfiguration config = parseYaml(Files.readString(file, StandardCharsets.UTF_8));
			if (!(config.get("enabled") instanceof Boolean active) || !(config.get("zones") instanceof List<?> entries)) {
				throw new InvalidConfigurationException("Expected a boolean enabled and a list of zones.");
			}
			Map<String, Zone> loadedZones = new HashMap<>();
			for (Object entry : entries) {
				Zone zone = readZone(entry);
				if (loadedZones.putIfAbsent(zone.name(), zone) != null) throw new InvalidConfigurationException("Duplicate zone: " + zone.name());
			}
			zones = Collections.unmodifiableMap(loadedZones);
			enabled = active;
			loaded = true;
		} catch (IOException | InvalidConfigurationException e) {
			loaded = false;
			enabled = false;
			zones = Map.of();
			logger.log(Level.SEVERE, "Could not load " + file + ". Plugin is disabled.", e);
		}
	}

	private static YamlConfiguration parseYaml(String contents) throws InvalidConfigurationException {
		YamlConfiguration config = new YamlConfiguration();
		LoaderOptions options = new LoaderOptions();
		options.setAllowDuplicateKeys(false);
		options.setMaxAliasesForCollections(Integer.MAX_VALUE);
		options.setNestingDepthLimit(100);
		options.setCodePointLimit(config.options().codePointLimit());
		DumperOptions dumperOptions = new DumperOptions();
		Yaml yaml = new Yaml(new SafeConstructor(options), new Representer(dumperOptions), dumperOptions, options);
		try {
			yaml.load(contents);
			config.loadFromString(contents);
		} catch (RuntimeException e) {
			throw new InvalidConfigurationException("Invalid YAML", e);
		}
		return config;
	}

	boolean isActive(int x, int z) {
		if (!enabled) return false;
		for (Zone zone : zones.values()) {
			if (x >= zone.minX() && x <= zone.maxX() && z >= zone.minZ() && z <= zone.maxZ()) return true;
		}
		return false;
	}

	UpdateResult create(String name, int x1, int z1, int x2, int z2) {
		if (isInvalidName(name)) return UpdateResult.INVALID_NAME;
		if (!loaded) return UpdateResult.FAILED;
		String key = key(name);
		if (zones.containsKey(key)) return UpdateResult.EXISTS;
		Map<String, Zone> updated = new HashMap<>(zones);
		updated.put(key, Zone.fromCorners(key, x1, z1, x2, z2));
		return save(enabled, Collections.unmodifiableMap(updated)) ? UpdateResult.SAVED : UpdateResult.FAILED;
	}

	UpdateResult remove(String name) {
		if (isInvalidName(name)) return UpdateResult.INVALID_NAME;
		if (!loaded) return UpdateResult.FAILED;
		String key = key(name);
		if (!zones.containsKey(key)) return UpdateResult.NOT_FOUND;
		Map<String, Zone> updated = new HashMap<>(zones);
		updated.remove(key);
		return save(enabled, Collections.unmodifiableMap(updated)) ? UpdateResult.SAVED : UpdateResult.FAILED;
	}

	boolean toggle() {
		return save(!enabled, zones);
	}

	private boolean save(boolean enabled, Map<String, Zone> zones) {
		if (!loaded) return false;
		try {
			write(enabled, zones);
		} catch (IOException e) {
			logger.log(Level.SEVERE, "Could not save " + file, e);
			return false;
		}
		this.enabled = enabled;
		this.zones = zones;
		return true;
	}

	private void write(boolean enabled, Map<String, Zone> zones) throws IOException {
		YamlConfiguration config = new YamlConfiguration();
		config.set("enabled", enabled);
		config.set("zones", zones.values().stream().map(zone -> Map.of("name", zone.name(), "minX", zone.minX(), "minZ", zone.minZ(), "maxX", zone.maxX(), "maxZ", zone.maxZ())).toList());
		Path directory = Files.createDirectories(file.getParent());
		Path temp = Files.createTempFile(directory, "zones-", ".tmp");
		try {
			config.save(temp.toFile());
			Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
		} catch (IOException failure) {
			try {
				Files.deleteIfExists(temp);
			} catch (IOException cleanup) {
				failure.addSuppressed(cleanup);
			}
			throw failure;
		}
	}

	private static Zone readZone(Object entry) throws InvalidConfigurationException {
		if (!(entry instanceof Map<?, ?> map) || !(map.get("name") instanceof String name) || isInvalidName(name)
			|| !(map.get("minX") instanceof Integer minX) || !(map.get("minZ") instanceof Integer minZ)
			|| !(map.get("maxX") instanceof Integer maxX) || !(map.get("maxZ") instanceof Integer maxZ)
			|| minX > maxX || minZ > maxZ) throw new InvalidConfigurationException("Invalid zone: " + entry);
		return new Zone(key(name), minX, minZ, maxX, maxZ);
	}

	private static boolean isInvalidName(String name) {
		return name == null || name.isBlank() || "\"\"".equals(name);
	}

	private static String key(String name) {
		return name.toLowerCase(Locale.ROOT).replace(' ', '_');
	}

	enum UpdateResult {
		SAVED, EXISTS, NOT_FOUND, INVALID_NAME, FAILED
	}

	record Zone(String name, int minX, int minZ, int maxX, int maxZ) {
		static Zone fromCorners(String name, int x1, int z1, int x2, int z2) {
			return new Zone(name, Math.min(x1, x2), Math.min(z1, z2), Math.max(x1, x2), Math.max(z1, z2));
		}
	}
}
