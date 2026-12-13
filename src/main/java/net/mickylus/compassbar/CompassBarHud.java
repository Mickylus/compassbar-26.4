package net.mickylus.compassbar;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.LevelData;


public class CompassBarHud implements HudElement {
	public static final int BAR_WIDTH = 182;
	/** Altezza della riga di lettere e icone; lo sfondo è una fascia più sottile al centro. */
	public static final int BAR_HEIGHT = 9;
	public static final int BAR_Y = 2;
	private static final int BAND_HEIGHT = 5;
	private static final int BAND_Y = BAR_Y + (BAR_HEIGHT - BAND_HEIGHT) / 2;
	/** Di quanto spostiamo in basso la barra dei boss, per non sovrapporla alla bussola. */
	public static final int BOSS_BAR_OFFSET = 20;

	private static final float FOV = 180f;
	private static final float HALF_FOV = FOV / 2;
	private static final float HALF_USABLE = BAR_WIDTH / 2f - 7;
	private static final float FADE_DEGREES = 20f;
	/** Entro quanti gradi dal centro un punto mostra nome e distanza. */
	private static final float FOCUS_DEGREES = 6f;
	private static final int ICON_SIZE = 9;

	private static final Identifier BAR_BACKGROUND = CompassBar.id("hud/bar_background");
	private static final Identifier CENTER_MARKER = CompassBar.id("hud/center_marker");
	private static final Identifier SPAWN_SPRITE = CompassBar.id("hud/spawn");
	private static final Identifier ARROW_LEFT = CompassBar.id("hud/arrow_left");
	private static final Identifier ARROW_RIGHT = CompassBar.id("hud/arrow_right");

	private static final String[] LETTERS = {"N", "E", "S", "O"};

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.level == null) return;

		int left = (graphics.guiWidth() - BAR_WIDTH) / 2;
		int center = left + BAR_WIDTH / 2;
		float heading = heading(mc.player);

		graphics.blitSprite(GuiPipeline.TEXTURED, BAR_BACKGROUND, left, BAND_Y, BAR_WIDTH, BAND_HEIGHT);
		drawTicks(graphics, mc, heading, center);

		Focus focus = new Focus();

		LevelData.RespawnData spawn = mc.level.getRespawnData();
		if (!WaypointManager.isSpawnHidden() && spawn.dimension().equals(mc.level.dimension())) {
			BlockPos pos = spawn.pos();
			drawMarker(graphics, mc.player, SPAWN_SPRITE, 0xFFFFFFFF, pos.getX(), pos.getY(), pos.getZ(),
					heading, left, center, focus, Component.translatable("compassbar.spawn").getString());
		}

		for (Waypoint waypoint : WaypointManager.inDimension(WaypointManager.currentDimension(mc))) {
			drawMarker(graphics, mc.player, waypoint.iconOrDefault().sprite(), waypoint.argb(), waypoint.x(), waypoint.y(), waypoint.z(),
					heading, left, center, focus, waypoint.name());
		}

		graphics.blitSprite(GuiPipeline.TEXTURED, CENTER_MARKER, center - 2, BAR_Y + BAR_HEIGHT, 5, 3);

		if (focus.label != null) {
			graphics.centeredText(mc.font, focus.label, center, BAR_Y + BAR_HEIGHT + 5, 0xFFFFFFFF);
		}
	}

	private void drawTicks(GuiGraphicsExtractor graphics, Minecraft mc, float heading, int center) {
		for (int angle = 0; angle < 360; angle += 15) {
			float diff = Mth.wrapDegrees(angle - heading);
			if (Math.abs(diff) > HALF_FOV) continue;

			int x = toX(diff, center);
			float alpha = Math.clamp((HALF_FOV - Math.abs(diff)) / FADE_DEGREES, 0f, 1f);
			if (alpha <= 0.05f) continue;

			if (angle % 90 == 0) {
				String text = LETTERS[angle / 90];
				int color = text.equals("N") ? 0xFFFF5555 : 0xFFFFFFFF;
				int textX = x - mc.font.width(text) / 2 + 1;
				graphics.text(mc.font, text, textX, BAR_Y + 1, ARGB.multiplyAlpha(color, alpha));
			} else if (angle % 45 == 0) {
				graphics.fill(x, BAND_Y + 1, x + 1, BAND_Y + 4, ARGB.multiplyAlpha(0xFFC6C6C6, alpha));
			} else {
				graphics.fill(x, BAND_Y + 2, x + 1, BAND_Y + 3, ARGB.multiplyAlpha(0xFF8E8E8E, alpha));
			}
		}
	}

	private void drawMarker(GuiGraphicsExtractor graphics, Player player, Identifier sprite, int color,
							int bx, int by, int bz, float heading, int left, int center, Focus focus, String name) {
		double tx = bx + 0.5;
		double tz = bz + 0.5;
		float diff = Mth.wrapDegrees(angleTo(player, tx, tz) - heading);

		if (Math.abs(diff) <= HALF_FOV) {
			int x = toX(diff, center);
			graphics.blitSprite(GuiPipeline.TEXTURED, sprite, x - ICON_SIZE / 2, BAR_Y, ICON_SIZE, ICON_SIZE, color);

			float absDiff = Math.abs(diff);
			if (absDiff < focus.bestDiff) {
				focus.bestDiff = absDiff;
				int distance = (int) Math.round(Math.sqrt(player.distanceToSqr(tx, by + 0.5, tz)));
				focus.label = name + " · " + distance + " m";
			}
		} else if (diff < 0) {
			graphics.blitSprite(GuiPipeline.TEXTURED, ARROW_LEFT, left - 5, BAR_Y + 1, 4, 7, color);
		} else {
			graphics.blitSprite(GuiPipeline.TEXTURED, ARROW_RIGHT, left + BAR_WIDTH + 1, BAR_Y + 1, 4, 7, color);
		}
	}

	private static int toX(float diff, int center) {
		return center + Math.round(diff / HALF_FOV * HALF_USABLE);
	}

	/** Direzione in cui guarda il giocatore: 0 = Nord, 90 = Est, 180 = Sud, 270 = Ovest. */
	public static float heading(Player player) {
		return Mth.positiveModulo(player.getYRot() + 180f, 360f);
	}

	/** Direzione dal giocatore verso un punto, sulla stessa scala di {@link #heading}. */
	public static float angleTo(Player player, double x, double z) {
		double dx = x - player.getX();
		double dz = z - player.getZ();
		return (float) Math.toDegrees(Math.atan2(dx, -dz));
	}

	/** Il punto più vicino al centro della barra, di cui mostriamo nome e distanza. */
	private static final class Focus {
		float bestDiff = FOCUS_DEGREES;
		String label;
	}
}
