package net.mickylus.compassbar;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WaypointIconTest {
	@Test
	void unknownOrMissingIdFallsBackToDiamond() {
		assertEquals(WaypointIcon.DIAMOND, WaypointIcon.byId(null));
		assertEquals(WaypointIcon.DIAMOND, WaypointIcon.byId("nope"));
	}

	@Test
	void knownIdIsFound() {
		assertEquals(WaypointIcon.SKULL, WaypointIcon.byId("skull"));
		assertEquals("skull", WaypointIcon.SKULL.id());
	}

	@Test
	void oldWaypointWithoutIconUsesDiamond() {
		Waypoint old = new Waypoint("Old", 0, 64, 0, "minecraft:overworld", 0xFFFFFF, null);
		assertEquals(WaypointIcon.DIAMOND, old.iconOrDefault());
	}

	@Test
	void thereAreTwelveIcons() {
		assertEquals(12, WaypointIcon.values().length);
	}
}
