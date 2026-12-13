package net.mickylus.compassbar;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.OptionalInt;

/** Crea un waypoint nuovo (existing == null) o modifica uno esistente. */
public class WaypointEditScreen extends Screen {
	private static final Identifier ICON_POSITION = CompassBar.id("widget/icon_position");

	private static final int PANEL_WIDTH = 260;
	private static final int PANEL_HEIGHT = 214;
	private static final int ICON_CELL = 18;
	private static final int ICON_GAP = 2;
	private static final int SWATCH = 13;
	private static final int SWATCH_GAP = 2;
	private static final int COLOR_COLUMNS = 16;
	private static final int TEXT_OK = 0xFFE0E0E0;
	private static final int TEXT_ERROR = 0xFFFF5555;

	private final Waypoint existing;

	private EditBox nameBox;
	private EditBox xBox;
	private EditBox yBox;
	private EditBox zBox;
	private CompassButton saveButton;

	// Valori tenuti fuori dai widget, così sopravvivono a un ridimensionamento della finestra
	private String name;
	private String xText;
	private String yText;
	private String zText;
	private WaypointIcon icon;
	private int color;

	public WaypointEditScreen(Waypoint existing) {
		super(Component.translatable(existing == null ? "compassbar.edit.title_new" : "compassbar.edit.title"));
		this.existing = existing;
	}

	private int left() {
		return (width - PANEL_WIDTH) / 2;
	}

	private int top() {
		return (height - PANEL_HEIGHT) / 2;
	}

	private int iconsTop() {
		return top() + 112;
	}

	private int colorsTop() {
		return top() + 146;
	}

	private int iconsLeft() {
		return left() + (PANEL_WIDTH - (WaypointIcon.values().length * (ICON_CELL + ICON_GAP) - ICON_GAP)) / 2;
	}

	private int colorsLeft() {
		return left() + (PANEL_WIDTH - (COLOR_COLUMNS * (SWATCH + SWATCH_GAP) - SWATCH_GAP)) / 2;
	}

	@Override
	protected void init() {
		if (minecraft.player == null || minecraft.level == null) {
			minecraft.gui.setScreen(null);
			return;
		}
		if (name == null) {
			BlockPos pos = minecraft.player.blockPosition();
			name = existing != null ? existing.name() : WaypointManager.nextName();
			xText = String.valueOf(existing != null ? existing.x() : pos.getX());
			yText = String.valueOf(existing != null ? existing.y() : pos.getY());
			zText = String.valueOf(existing != null ? existing.z() : pos.getZ());
			icon = existing != null ? existing.iconOrDefault() : WaypointIcon.DIAMOND;
			color = existing != null ? existing.color() : Waypoint.BASE_COLOR;
		}

		int left = left();
		int top = top();

		nameBox = new EditBox(font, left + 10, top + 36, PANEL_WIDTH - 20, 16, Component.translatable("compassbar.edit.name"));
		nameBox.setMaxLength(WaypointText.MAX_NAME_LENGTH);
		nameBox.setValue(name);
		nameBox.setResponder(value -> name = value);
		addRenderableWidget(nameBox);

		xBox = coordinateBox(left + 22, top + 62, xText, "X");
		yBox = coordinateBox(left + 98, top + 62, yText, "Y");
		zBox = coordinateBox(left + 174, top + 62, zText, "Z");
		xBox.setResponder(value -> { xText = value; refreshValidity(); });
		yBox.setResponder(value -> { yText = value; refreshValidity(); });
		zBox.setResponder(value -> { zText = value; refreshValidity(); });

		addRenderableWidget(CompassButton.text(left + 10, top + 84, 140, 16,
				Component.translatable("compassbar.edit.current_position"), ICON_POSITION, b -> useCurrentPosition()));

		int buttonsY = top + PANEL_HEIGHT - 24;
		saveButton = CompassButton.text(width / 2 - 82, buttonsY, 80, 16,
				Component.translatable("compassbar.edit.save"), null, b -> save());
		addRenderableWidget(saveButton);
		addRenderableWidget(CompassButton.text(width / 2 + 2, buttonsY, 80, 16,
				Component.translatable("compassbar.edit.cancel"), null, b -> onClose()));

		setInitialFocus(nameBox);
		refreshValidity();
	}

	private EditBox coordinateBox(int x, int y, String value, String label) {
		EditBox box = new EditBox(font, x, y, 64, 16, Component.literal(label));
		box.setMaxLength(10);
		box.setValue(value);
		addRenderableWidget(box);
		return box;
	}

	private void useCurrentPosition() {
		BlockPos pos = minecraft.player.blockPosition();
		xBox.setValue(String.valueOf(pos.getX()));
		yBox.setValue(String.valueOf(pos.getY()));
		zBox.setValue(String.valueOf(pos.getZ()));
	}

	private void refreshValidity() {
		if (saveButton == null) return;
		boolean xOk = markValidity(xBox);
		boolean yOk = markValidity(yBox);
		boolean zOk = markValidity(zBox);
		saveButton.active = xOk && yOk && zOk;
	}

	private static boolean markValidity(EditBox box) {
		boolean ok = WaypointText.parseCoordinate(box.getValue()).isPresent();
		box.setTextColor(ok ? TEXT_OK : TEXT_ERROR);
		return ok;
	}

	private void save() {
		OptionalInt x = WaypointText.parseCoordinate(xText);
		OptionalInt y = WaypointText.parseCoordinate(yText);
		OptionalInt z = WaypointText.parseCoordinate(zText);
		if (x.isEmpty() || y.isEmpty() || z.isEmpty()) return;

		String finalName = name.trim().isEmpty()
				? (existing != null ? existing.name() : WaypointManager.nextName())
				: name.trim();
		String dimension = existing != null ? existing.dimension() : WaypointManager.currentDimension(minecraft);
		Waypoint waypoint = new Waypoint(finalName, x.getAsInt(), y.getAsInt(), z.getAsInt(), dimension, color, icon.id());

		if (existing == null) {
			WaypointManager.add(waypoint);
		} else {
			WaypointManager.update(existing, waypoint);
		}
		onClose();
	}

	@Override
	public void onClose() {
		minecraft.gui.setScreen(new WaypointListScreen());
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (event.isLeftMouse()) {
			int iconIndex = cellAt(event.x(), event.y(), iconsLeft(), iconsTop(), ICON_CELL, ICON_GAP,
					WaypointIcon.values().length, 1);
			if (iconIndex >= 0) {
				icon = WaypointIcon.values()[iconIndex];
				return true;
			}
			int colorIndex = cellAt(event.x(), event.y(), colorsLeft(), colorsTop(), SWATCH, SWATCH_GAP,
					COLOR_COLUMNS, WaypointColors.PALETTE.length / COLOR_COLUMNS);
			if (colorIndex >= 0) {
				color = WaypointColors.PALETTE[colorIndex];
				return true;
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	/** Indice della cella di una griglia sotto il mouse, oppure -1. */
	private static int cellAt(double mouseX, double mouseY, int gridLeft, int gridTop, int cell, int gap,
							  int columns, int rows) {
		int relX = (int) Math.floor(mouseX) - gridLeft;
		int relY = (int) Math.floor(mouseY) - gridTop;
		if (relX < 0 || relY < 0) return -1;
		int column = relX / (cell + gap);
		int row = relY / (cell + gap);
		if (column >= columns || row >= rows) return -1;
		if (relX % (cell + gap) >= cell || relY % (cell + gap) >= cell) return -1;
		return row * columns + column;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		int left = left();
		int top = top();
		graphics.blitSprite(GuiPipeline.TEXTURED, WaypointListScreen.PANEL, left, top, PANEL_WIDTH, PANEL_HEIGHT);
		graphics.centeredText(font, title, width / 2, top + 9, 0xFFFFFFFF);

		graphics.text(font, Component.translatable("compassbar.edit.name"), left + 10, top + 25, 0xFFC6C6C6);
		graphics.text(font, "X", left + 12, top + 66, 0xFFFFFFFF);
		graphics.text(font, "Y", left + 88, top + 66, 0xFFFFFFFF);
		graphics.text(font, "Z", left + 164, top + 66, 0xFFFFFFFF);

		graphics.text(font, Component.translatable("compassbar.edit.icon"), left + 10, iconsTop() - 11, 0xFFC6C6C6);
		WaypointIcon[] icons = WaypointIcon.values();
		for (int i = 0; i < icons.length; i++) {
			int x = iconsLeft() + i * (ICON_CELL + ICON_GAP);
			int y = iconsTop();
			int border = icons[i] == icon ? 0xFFFFFFFF : 0xFF1B1B1B;
			graphics.fill(x - 1, y - 1, x + ICON_CELL + 1, y + ICON_CELL + 1, border);
			graphics.fill(x, y, x + ICON_CELL, y + ICON_CELL, 0xFF262626);
			int tint = icons[i] == icon ? 0xFF000000 | color : 0xFFFFFFFF;
			graphics.blitSprite(GuiPipeline.TEXTURED, icons[i].sprite(), x, y, ICON_CELL, ICON_CELL, tint);
		}

		graphics.text(font, Component.translatable("compassbar.edit.color"), left + 10, colorsTop() - 11, 0xFFC6C6C6);
		for (int i = 0; i < WaypointColors.PALETTE.length; i++) {
			int x = colorsLeft() + (i % COLOR_COLUMNS) * (SWATCH + SWATCH_GAP);
			int y = colorsTop() + (i / COLOR_COLUMNS) * (SWATCH + SWATCH_GAP);
			int border = WaypointColors.PALETTE[i] == color ? 0xFFFFFFFF : 0xFF1B1B1B;
			graphics.fill(x - 1, y - 1, x + SWATCH + 1, y + SWATCH + 1, border);
			graphics.fill(x, y, x + SWATCH, y + SWATCH, 0xFF000000 | WaypointColors.PALETTE[i]);
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
