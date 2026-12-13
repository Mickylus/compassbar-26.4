package net.mickylus.compassbar;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.function.Consumer;

/** Pulsante disegnato con le texture della mod (pannello scuro, palette dell'icona spawn). */
public class CompassButton extends AbstractButton {
	private static final Identifier SPRITE = CompassBar.id("widget/button");
	private static final Identifier SPRITE_HIGHLIGHTED = CompassBar.id("widget/button_highlighted");
	private static final Identifier SPRITE_DISABLED = CompassBar.id("widget/button_disabled");
	private static final int ICON_SIZE = 7;

	private final Identifier icon;
	private final boolean showLabel;
	private final Consumer<CompassButton> onPress;
	private int tint = 0xFFFFFFFF;

	private CompassButton(int x, int y, int width, int height, Component label, Identifier icon,
						  boolean showLabel, Consumer<CompassButton> onPress) {
		super(x, y, width, height, label);
		this.icon = icon;
		this.showLabel = showLabel;
		this.onPress = onPress;
	}

	/** Pulsante con testo, e facoltativamente un'icona 7×7 a sinistra. */
	public static CompassButton text(int x, int y, int width, int height, Component label, Identifier iconOrNull,
									 Consumer<CompassButton> onPress) {
		return new CompassButton(x, y, width, height, label, iconOrNull, true, onPress);
	}

	/** Pulsante con sola icona; il testo diventa il suggerimento al passaggio del mouse. */
	public static CompassButton icon(int x, int y, int size, Component label, Identifier icon,
									 Consumer<CompassButton> onPress) {
		CompassButton button = new CompassButton(x, y, size, size, label, icon, false, onPress);
		button.setTooltip(Tooltip.create(label));
		return button;
	}

	/** Colore che moltiplica lo sfondo del pulsante (per esempio rosso per "Sicuro?"). */
	public void setTint(int argb) {
		this.tint = argb;
	}

	@Override
	public void onPress(InputWithModifiers input) {
		onPress.accept(this);
	}

	@Override
	protected void extractContents(GuiGraphicsExtractor graphics) {
		Identifier sprite = !isActive() ? SPRITE_DISABLED
				: (isHovered() || isFocused()) ? SPRITE_HIGHLIGHTED : SPRITE;
		graphics.blitSprite(GuiPipeline.TEXTURED, sprite, getX(), getY(), getWidth(), getHeight(), tint);

		Font font = Minecraft.getInstance().font;
		int color = isActive() ? 0xFFFFFFFF : 0xFF8E8E8E;
		boolean hasText = showLabel && !getMessage().getString().isEmpty();

		int contentWidth = 0;
		if (icon != null) contentWidth += ICON_SIZE;
		if (icon != null && hasText) contentWidth += 4;
		if (hasText) contentWidth += font.width(getMessage());

		int x = getX() + (getWidth() - contentWidth) / 2;
		if (icon != null) {
			graphics.blitSprite(GuiPipeline.TEXTURED, icon, x, getY() + (getHeight() - ICON_SIZE) / 2,
					ICON_SIZE, ICON_SIZE, color);
			x += ICON_SIZE + 4;
		}
		if (hasText) {
			graphics.text(font, getMessage(), x, getY() + (getHeight() - 8) / 2 + 1, color);
		}
	}

	@Override
	protected void updateWidgetNarration(NarrationElementOutput output) {
		defaultButtonNarrationText(output);
	}
}
