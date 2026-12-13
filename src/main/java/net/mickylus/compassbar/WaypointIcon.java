package net.mickylus.compassbar;

import net.minecraft.resources.Identifier;

import java.util.Locale;

/** Le icone che si possono scegliere per un waypoint (texture in textures/gui/sprites/hud/icons/). */
public enum WaypointIcon {
	DIAMOND, STAR, SKULL, FLAG, BED, PICKAXE, TREE, PORTAL, CHEST, SWORD, MOUNTAIN, HEART;

	private final String id = name().toLowerCase(Locale.ROOT);

	public String id() {
		return id;
	}

	public Identifier sprite() {
		return CompassBar.id("hud/icons/" + id);
	}

	public String translationKey() {
		return "compassbar.icon." + id;
	}

	public static WaypointIcon byId(String id) {
		if (id != null) {
			for (WaypointIcon icon : values()) {
				if (icon.id.equals(id)) return icon;
			}
		}
		return DIAMOND;
	}
}
