package net.mickylus.compassbar;

import java.util.OptionalInt;
import java.util.regex.Pattern;

/** Testi e controlli sui waypoint che non dipendono dal gioco (per questo sono testati con JUnit). */
public final class WaypointText {
	/** Il mondo di Minecraft finisce a ±30 000 000 blocchi. */
	public static final int MAX_COORDINATE = 30_000_000;
	public static final int MAX_NAME_LENGTH = 32;

	private static final Pattern INTEGER = Pattern.compile("-?\\d{1,9}");

	private WaypointText() {
	}

	/** Messaggio da mandare in chat: "Nome: x | y | z". */
	public static String shareMessage(Waypoint waypoint) {
		return shareMessage(waypoint.name(), waypoint.x(), waypoint.y(), waypoint.z());
	}

	public static String shareMessage(String name, int x, int y, int z) {
		return name + ": " + x + " | " + y + " | " + z;
	}

	/** Legge una coordinata scritta dal giocatore; vuoto se non è un intero valido nel mondo. */
	public static OptionalInt parseCoordinate(String text) {
		String trimmed = text.trim();
		if (!INTEGER.matcher(trimmed).matches()) return OptionalInt.empty();
		int value = Integer.parseInt(trimmed);
		if (Math.abs(value) > MAX_COORDINATE) return OptionalInt.empty();
		return OptionalInt.of(value);
	}
}
