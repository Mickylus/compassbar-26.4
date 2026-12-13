package net.mickylus.compassbar;

import org.junit.jupiter.api.Test;

import java.util.OptionalInt;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WaypointTextTest {
	@Test
	void shareMessageUsesNameAndCoordinates() {
		Waypoint waypoint = new Waypoint("Base", 120, 64, -340, "minecraft:overworld", 0xFFFFFF, "bed");
		assertEquals("Base: 120 | 64 | -340", WaypointText.shareMessage(waypoint));
	}

	@Test
	void shareMessageForSpawnUsesSameFormat() {
		assertEquals("Spawn: 0 | 70 | -16", WaypointText.shareMessage("Spawn", 0, 70, -16));
	}

	@Test
	void parsesValidCoordinates() {
		assertEquals(OptionalInt.of(-340), WaypointText.parseCoordinate("-340"));
		assertEquals(OptionalInt.of(12), WaypointText.parseCoordinate(" 12 "));
		assertEquals(OptionalInt.of(0), WaypointText.parseCoordinate("0"));
		assertEquals(OptionalInt.of(30_000_000), WaypointText.parseCoordinate("30000000"));
	}

	@Test
	void rejectsInvalidCoordinates() {
		for (String input : new String[]{"", " ", "-", "+5", "1e3", "12a", "30000001", "-30000001", "99999999999"}) {
			assertEquals(OptionalInt.empty(), WaypointText.parseCoordinate(input), "input: '" + input + "'");
		}
	}
}
