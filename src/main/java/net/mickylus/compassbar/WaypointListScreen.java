package net.mickylus.compassbar;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.storage.LevelData;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Lista (tasto B): spawn del mondo e waypoint della dimensione attuale, con modifica, chat, elimina, nuovo. */
public class WaypointListScreen extends Screen {
	static final Identifier PANEL = CompassBar.id("widget/panel");
	private static final Identifier SPAWN_SPRITE = CompassBar.id("hud/spawn");
	private static final Identifier ICON_EDIT = CompassBar.id("widget/icon_edit");
	private static final Identifier ICON_CHAT = CompassBar.id("widget/icon_chat");
	private static final Identifier ICON_DELETE = CompassBar.id("widget/icon_delete");
	private static final Identifier ICON_SHOW = CompassBar.id("widget/icon_show");
	private static final Identifier ICON_ADD = CompassBar.id("widget/icon_add");

	private static final int PANEL_WIDTH = 270;
	private static final int VISIBLE_ROWS = 6;
	private static final int ROW_HEIGHT = 24;
	private static final int SMALL_BUTTON = 16;
	private static final int DANGER_TINT = 0xFFE05050;

	/** Una riga della lista: un waypoint salvato, oppure lo spawn del mondo (waypoint == null). */
	private record Row(String name, int x, int y, int z, Identifier sprite, int argb, Waypoint waypoint) {
		boolean isSpawn() {
			return waypoint == null;
		}

		/** Chiave per riconoscere la riga in attesa di conferma, anche dopo aver ricostruito la lista. */
		Object key() {
			return isSpawn() ? "spawn" : waypoint;
		}
	}

	private List<Row> rows = List.of();
	private int scroll;
	private Object pendingDelete;

	public WaypointListScreen() {
		super(Component.translatable("compassbar.list.title"));
	}

	private int panelHeight() {
		return 26 + VISIBLE_ROWS * ROW_HEIGHT + 30;
	}

	private int panelLeft() {
		return (width - PANEL_WIDTH) / 2;
	}

	private int panelTop() {
		return (height - panelHeight()) / 2;
	}

	private int listTop() {
		return panelTop() + 24;
	}

	private double distanceTo(Row row) {
		return Math.sqrt(minecraft.player.distanceToSqr(row.x() + 0.5, row.y() + 0.5, row.z() + 0.5));
	}

	private List<Row> buildRows() {
		List<Row> result = new ArrayList<>();

		LevelData.RespawnData spawn = minecraft.level.getRespawnData();
		if (spawn.dimension().equals(minecraft.level.dimension())) {
			BlockPos pos = spawn.pos();
			result.add(new Row(Component.translatable("compassbar.spawn").getString(),
					pos.getX(), pos.getY(), pos.getZ(), SPAWN_SPRITE, 0xFFFFFFFF, null));
		}

		List<Row> waypointRows = new ArrayList<>();
		for (Waypoint waypoint : WaypointManager.inDimension(WaypointManager.currentDimension(minecraft))) {
			waypointRows.add(new Row(waypoint.name(), waypoint.x(), waypoint.y(), waypoint.z(),
					waypoint.iconOrDefault().sprite(), waypoint.argb(), waypoint));
		}
		waypointRows.sort(Comparator.comparingDouble(this::distanceTo));
		result.addAll(waypointRows);
		return result;
	}

	@Override
	protected void init() {
		if (minecraft.player == null || minecraft.level == null) {
			onClose();
			return;
		}
		rows = buildRows();
		scroll = Math.clamp(scroll, 0, maxScroll());

		int right = panelLeft() + PANEL_WIDTH - 8;
		for (int i = 0; i < VISIBLE_ROWS && scroll + i < rows.size(); i++) {
			Row row = rows.get(scroll + i);
			int y = listTop() + i * ROW_HEIGHT + (ROW_HEIGHT - SMALL_BUTTON) / 2;
			boolean pending = row.key().equals(pendingDelete);

			if (row.isSpawn() && WaypointManager.isSpawnHidden()) {
				addRenderableWidget(CompassButton.icon(right - SMALL_BUTTON, y, SMALL_BUTTON,
						Component.translatable("compassbar.list.show_spawn"), ICON_SHOW,
						b -> {
							WaypointManager.setSpawnHidden(false);
							rebuildWidgets();
						}));
				continue;
			}

			if (!row.isSpawn()) {
				addRenderableWidget(CompassButton.icon(right - SMALL_BUTTON * 3 - 8, y, SMALL_BUTTON,
						Component.translatable("compassbar.list.edit"), ICON_EDIT,
						b -> minecraft.gui.setScreen(new WaypointEditScreen(row.waypoint()))));
			}
			addRenderableWidget(CompassButton.icon(right - SMALL_BUTTON * 2 - 4, y, SMALL_BUTTON,
					Component.translatable("compassbar.list.share"), ICON_CHAT, b -> share(row)));

			CompassButton delete = CompassButton.icon(right - SMALL_BUTTON, y, SMALL_BUTTON,
					Component.translatable(pending ? "compassbar.list.confirm_delete" : "compassbar.list.delete"),
					ICON_DELETE, b -> onDelete(row));
			if (pending) delete.setTint(DANGER_TINT);
			addRenderableWidget(delete);
		}

		int buttonsY = panelTop() + panelHeight() - 24;
		int center = width / 2;
		addRenderableWidget(CompassButton.text(center - 82, buttonsY, 80, 16,
				Component.translatable("compassbar.list.new"), ICON_ADD,
				b -> minecraft.gui.setScreen(new WaypointEditScreen(null))));
		addRenderableWidget(CompassButton.text(center + 2, buttonsY, 80, 16,
				Component.translatable("compassbar.list.close"), null, b -> onClose()));
	}

	private int maxScroll() {
		return Math.max(0, rows.size() - VISIBLE_ROWS);
	}

	private void onDelete(Row row) {
		if (row.key().equals(pendingDelete)) {
			if (row.isSpawn()) {
				WaypointManager.setSpawnHidden(true);
			} else {
				WaypointManager.remove(row.waypoint());
			}
			pendingDelete = null;
		} else {
			pendingDelete = row.key();
		}
		rebuildWidgets();
	}

	private void share(Row row) {
		minecraft.player.connection.sendChat(WaypointText.shareMessage(row.name(), row.x(), row.y(), row.z()));
		onClose();
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		int newScroll = Math.clamp(scroll - (int) Math.signum(scrollY), 0, maxScroll());
		if (newScroll != scroll) {
			scroll = newScroll;
			pendingDelete = null;
			rebuildWidgets();
		}
		return true;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		int left = panelLeft();
		int top = panelTop();
		graphics.blitSprite(GuiPipeline.TEXTURED, PANEL, left, top, PANEL_WIDTH, panelHeight());

		Component title = Component.translatable("compassbar.list.title_dimension",
				dimensionName(WaypointManager.currentDimension(minecraft)));
		graphics.centeredText(font, title, width / 2, top + 9, 0xFFFFFFFF);

		if (rows.isEmpty()) {
			graphics.centeredText(font, Component.translatable("compassbar.list.empty"), width / 2,
					listTop() + VISIBLE_ROWS * ROW_HEIGHT / 2 - 4, 0xFFC6C6C6);
		}

		int mouseX = graphics.mouseX();
		int mouseY = graphics.mouseY();
		for (int i = 0; i < VISIBLE_ROWS && scroll + i < rows.size(); i++) {
			Row row = rows.get(scroll + i);
			int rowY = listTop() + i * ROW_HEIGHT;
			boolean hidden = row.isSpawn() && WaypointManager.isSpawnHidden();
			boolean hovered = mouseX >= left + 6 && mouseX < left + PANEL_WIDTH - 6
					&& mouseY >= rowY && mouseY < rowY + ROW_HEIGHT;
			if (hovered) graphics.fill(left + 6, rowY, left + PANEL_WIDTH - 6, rowY + ROW_HEIGHT, 0x24FFFFFF);

			graphics.blitSprite(GuiPipeline.TEXTURED, row.sprite(), left + 10, rowY + 3, 18, 18,
					hidden ? 0x66FFFFFF : row.argb());

			String name = font.plainSubstrByWidth(row.name(), PANEL_WIDTH - 110);
			graphics.text(font, name, left + 34, rowY + 3, hidden ? 0xFF8E8E8E : 0xFFFFFFFF);

			if (row.key().equals(pendingDelete)) {
				graphics.text(font, Component.translatable("compassbar.list.click_again"), left + 34, rowY + 13, 0xFFFF5555);
			} else if (hidden) {
				graphics.text(font, Component.translatable("compassbar.list.spawn_hidden"), left + 34, rowY + 13, 0xFF8E8E8E);
			} else {
				String details = row.x() + " / " + row.y() + " / " + row.z() + " · " + Math.round(distanceTo(row)) + " m";
				graphics.text(font, details, left + 34, rowY + 13, 0xFFC6C6C6);
			}
		}

		if (maxScroll() > 0) {
			int trackTop = listTop();
			int trackHeight = VISIBLE_ROWS * ROW_HEIGHT;
			int thumbHeight = Math.max(8, trackHeight * VISIBLE_ROWS / rows.size());
			int thumbY = trackTop + (trackHeight - thumbHeight) * scroll / maxScroll();
			int x = left + PANEL_WIDTH - 5;
			graphics.fill(x, trackTop, x + 2, trackTop + trackHeight, 0xFF262626);
			graphics.fill(x, thumbY, x + 2, thumbY + thumbHeight, 0xFFC6C6C6);
		}
	}

	/** "minecraft:the_nether" diventa "The Nether". */
	static String dimensionName(String dimensionId) {
		String path = dimensionId.substring(dimensionId.indexOf(':') + 1);
		StringBuilder result = new StringBuilder();
		for (String word : path.split("_")) {
			if (word.isEmpty()) continue;
			if (!result.isEmpty()) result.append(' ');
			result.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
		}
		return result.toString();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
