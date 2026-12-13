package net.mickylus.compassbar;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class CompassBarClient implements ClientModInitializer {
	private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(CompassBar.id("waypoints"));

	private static KeyMapping openKey;

	@Override
	public void onInitializeClient() {
		HudElementRegistry.addLast(CompassBar.id("compass_bar"), new CompassBarHud());
		HudElementRegistry.replaceElement(VanillaHudElements.BOSS_BAR, CompassBarClient::shiftedBossBar);

		openKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.compassbar.open_waypoints",
				InputConstants.Type.KEYBOARD, InputConstants.KEY_B, CATEGORY));

		ClientTickEvents.END_CLIENT_TICK.register(CompassBarClient::onEndTick);
		ClientPlayConnectionEvents.JOIN.register((listener, sender, client) -> WaypointManager.load(client));
		ClientPlayConnectionEvents.DISCONNECT.register((listener, client) -> WaypointManager.unload());
	}

	private static void onEndTick(Minecraft mc) {
		while (openKey.consumeClick()) {
			if (mc.player != null && mc.level != null && mc.gui.screen() == null) {
				mc.gui.setScreen(new WaypointListScreen());
			}
		}
	}

	/** Disegna la barra dei boss vanilla più in basso, sotto la bussola. */
	private static HudElement shiftedBossBar(HudElement original) {
		return new HudElement() {
			@Override
			public void update(DeltaTracker deltaTracker) {
				original.update(deltaTracker);
			}

			@Override
			public void extractRenderState(GuiGraphicsExtractor graphics) {
				graphics.pose().pushMatrix();
				graphics.pose().translate(0, CompassBarHud.BOSS_BAR_OFFSET);
				original.extractRenderState(graphics);
				graphics.pose().popMatrix();
			}
		};
	}
}
