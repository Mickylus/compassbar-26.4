package net.mickylus.compassbar;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Tiene la lista dei waypoint del mondo/server attuale e la salva in
 * config/compassbar/waypoints/&lt;mondo&gt;.json, solo sul client.
 */
public final class WaypointManager {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Type LIST_TYPE = new TypeToken<List<Waypoint>>() {}.getType();

	private static final List<Waypoint> WAYPOINTS = new ArrayList<>();
	private static boolean spawnHidden;
	private static Path file;

	/** Contenuto del file: i waypoint e se lo spawn è stato tolto dalla bussola. */
	private record SaveData(List<Waypoint> waypoints, boolean spawnHidden) {
	}

	private WaypointManager() {
	}

	public static boolean isSpawnHidden() {
		return spawnHidden;
	}

	public static void setSpawnHidden(boolean hidden) {
		spawnHidden = hidden;
		save();
	}

	public static List<Waypoint> inDimension(String dimension) {
		List<Waypoint> result = new ArrayList<>();
		for (Waypoint waypoint : WAYPOINTS) {
			if (waypoint.dimension().equals(dimension)) result.add(waypoint);
		}
		return result;
	}

	public static String currentDimension(Minecraft mc) {
		return mc.level.dimension().identifier().toString();
	}

	/** Chiamato quando entri in un mondo o in un server. */
	public static void load(Minecraft mc) {
		WAYPOINTS.clear();
		spawnHidden = false;
		file = FabricLoader.getInstance().getConfigDir()
				.resolve(CompassBar.MOD_ID)
				.resolve("waypoints")
				.resolve(worldKey(mc) + ".json");

		if (!Files.exists(file)) return;
		try {
			JsonElement json = JsonParser.parseString(Files.readString(file));
			if (json.isJsonArray()) {
				// Formato delle prime versioni: solo la lista dei waypoint
				List<Waypoint> loaded = GSON.fromJson(json, LIST_TYPE);
				if (loaded != null) WAYPOINTS.addAll(loaded);
			} else if (json.isJsonObject()) {
				SaveData data = GSON.fromJson(json, SaveData.class);
				if (data.waypoints() != null) WAYPOINTS.addAll(data.waypoints());
				spawnHidden = data.spawnHidden();
			}
		} catch (Exception e) {
			CompassBar.LOGGER.error("Impossibile leggere i waypoint da {}", file, e);
		}
	}

	/** Chiamato quando esci dal mondo o dal server. */
	public static void unload() {
		save();
		WAYPOINTS.clear();
		spawnHidden = false;
		file = null;
	}

	public static void add(Waypoint waypoint) {
		WAYPOINTS.add(waypoint);
		save();
	}

	public static void update(Waypoint old, Waypoint updated) {
		int index = WAYPOINTS.indexOf(old);
		if (index < 0) {
			WAYPOINTS.add(updated);
		} else {
			WAYPOINTS.set(index, updated);
		}
		save();
	}

	public static void remove(Waypoint waypoint) {
		if (WAYPOINTS.remove(waypoint)) save();
	}

	/** Primo nome libero fra "Waypoint 1", "Waypoint 2", … */
	public static String nextName() {
		int n = 1;
		while (true) {
			String name = "Waypoint " + n;
			boolean used = false;
			for (Waypoint waypoint : WAYPOINTS) {
				if (waypoint.name().equals(name)) {
					used = true;
					break;
				}
			}
			if (!used) return name;
			n++;
		}
	}

	private static void save() {
		if (file == null) return;
		try {
			Files.createDirectories(file.getParent());
			Files.writeString(file, GSON.toJson(new SaveData(WAYPOINTS, spawnHidden)));
		} catch (IOException e) {
			CompassBar.LOGGER.error("Impossibile salvare i waypoint in {}", file, e);
		}
	}

	/** Un nome di file diverso per ogni mondo in singleplayer e per ogni server. */
	private static String worldKey(Minecraft mc) {
		String key;
		if (mc.hasSingleplayerServer() && mc.getSingleplayerServer() != null) {
			Path worldFolder = mc.getSingleplayerServer().getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize();
			key = "sp_" + worldFolder.getFileName();
		} else {
			ServerData server = mc.getCurrentServer();
			key = server != null ? "mp_" + server.ip : "unknown";
		}
		return key.replaceAll("[^a-zA-Z0-9._-]", "_");
	}
}
