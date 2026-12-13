package net.mickylus.compassbar;

/**
 * Un punto salvato dal giocatore.
 *
 * @param dimension id della dimensione, per esempio "minecraft:overworld"
 * @param color     colore in formato 0xRRGGBB; bianco (0xFFFFFF) lascia la texture con i suoi colori base
 * @param icon      id di {@link WaypointIcon}; può essere null nei file salvati da versioni vecchie
 */
public record Waypoint(String name, int x, int y, int z, String dimension, int color, String icon) {
	public static final int BASE_COLOR = 0xFFFFFF;

	public WaypointIcon iconOrDefault() {
		return WaypointIcon.byId(icon);
	}

	/** Colore pronto per il disegno, con opacità piena. */
	public int argb() {
		return 0xFF000000 | color;
	}
}
