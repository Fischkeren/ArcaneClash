package com.arcaneclash.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/**
 * Shared visual language of the E-key game menu: dark teal backdrop, gold
 * accents, translucent cards and animated buttons. Used by every custom
 * Arcane Clash screen; the vanilla ESC screen is untouched.
 */
public final class MenuTheme {
    public static final int GOLD = 0xFFD8B45A;
    public static final int TEXT = 0xFFF1F1F1;
    public static final int MUTED = 0xFF8FA3A5;
    public static final int DIM = 0xFF718284;
    public static final int PANEL = 0xCC121D1F;
    public static final int PANEL_HOVER = 0xE62B3B3D;
    public static final int PANEL_DISABLED = 0x99101819;
    public static final int BORDER = 0xFF243638;
    public static final int BORDER_SOFT = 0x663D5558;

    private MenuTheme() {
    }

    public static void drawBackdrop(GuiGraphics graphics, int width, int height, float appear) {
        int alpha = (int) (0xE6 * appear);
        graphics.fill(0, 0, width, height, (alpha << 24) | 0x0B1415);
        graphics.fill(0, 0, width, 2, withAlpha(GOLD, appear));
        graphics.fill(0, height - 1, width, height, withAlpha(0x44D8B45A, appear));
    }

    public static void drawTitle(GuiGraphics graphics, Font font, Component title,
                                 Component subtitle, int centerX, int y, float appear) {
        graphics.drawCenteredString(font, title, centerX, y, withAlpha(GOLD, appear));
        if (subtitle != null) {
            graphics.drawCenteredString(font, subtitle, centerX, y + 11,
                    withAlpha(MUTED, appear));
        }
    }

    public static void drawCompactProfile(GuiGraphics graphics, Font font,
                                          int x, int y, Component extra, float appear) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null) {
            return;
        }
        PlayerFaceRenderer.draw(graphics, client.player.getSkin(), x, y, 18);
        graphics.drawString(font, client.player.getName(), x + 24, y + 1,
                withAlpha(TEXT, appear), true);
        if (extra != null) {
            graphics.drawString(font, extra, x + 24, y + 10,
                    withAlpha(MUTED, appear), false);
        }
    }

    public static void drawPanel(GuiGraphics graphics, int x, int y, int width, int height,
                                 boolean accent) {
        graphics.fill(x - 1, y - 1, x + width + 1, y + height + 1, BORDER);
        graphics.fill(x, y, x + width, y + height, PANEL);
        if (accent) {
            graphics.fill(x, y, x + width, y + 2, GOLD);
        }
    }

    public static int withAlpha(int color, float factor) {
        int alpha = Mth.clamp((int) (((color >> 24) & 0xFF) * factor), 0, 255);
        return (alpha << 24) | (color & 0xFFFFFF);
    }

    /** Themed replacement for vanilla option-screen buttons / cycle buttons. */
    public static void drawOptionButton(GuiGraphics graphics, Font font, Component label,
                                        int x, int y, int width, int height,
                                        boolean active, boolean hovered) {
        graphics.fill(x, y, x + width, y + height,
                active ? (hovered ? PANEL_HOVER : PANEL) : PANEL_DISABLED);
        graphics.fill(x, y, x + (active && hovered ? 3 : 1), y + height,
                active && hovered ? GOLD : BORDER_SOFT);
        if (active && hovered) {
            graphics.fill(x, y, x + width, y + 1, GOLD);
            graphics.fill(x, y + height - 1, x + width, y + height, GOLD);
        }
        int color = !active ? 0xFF5E6C6E : (hovered ? 0xFFFFFFFF : 0xFFDCE6E7);
        graphics.drawCenteredString(font, label, x + width / 2,
                y + (height - 8) / 2, color);
    }

    /** Themed replacement for vanilla option-screen sliders. */
    public static void drawOptionSlider(GuiGraphics graphics, Font font, Component label,
                                        int x, int y, int width, int height,
                                        double value, boolean active, boolean hovered) {
        graphics.fill(x, y, x + width, y + height,
                active ? PANEL : PANEL_DISABLED);
        graphics.fill(x, y, x + (active && hovered ? 3 : 1), y + height,
                active && hovered ? GOLD : BORDER_SOFT);

        int trackX = x + 4;
        int trackW = width - 8;
        int trackY = y + height - 5;
        double clamped = Mth.clamp(value, 0.0, 1.0);
        int filled = (int) (trackW * clamped);
        graphics.fill(trackX, trackY, trackX + trackW, trackY + 3, 0x99101819);
        graphics.fill(trackX, trackY, trackX + filled, trackY + 3, GOLD);
        int handleX = trackX + filled - 2;
        graphics.fill(handleX, trackY - 2, handleX + 4, trackY + 5, 0xFFF1E6C8);

        int color = !active ? 0xFF5E6C6E : 0xFFFFFFFF;
        graphics.drawCenteredString(font, label, x + width / 2,
                y + (height - 8) / 2 - 3, color);
    }

    public static int blend(int from, int to, float delta) {
        int a = lerpChannel((from >> 24) & 0xFF, (to >> 24) & 0xFF, delta);
        int r = lerpChannel((from >> 16) & 0xFF, (to >> 16) & 0xFF, delta);
        int g = lerpChannel((from >> 8) & 0xFF, (to >> 8) & 0xFF, delta);
        int b = lerpChannel(from & 0xFF, to & 0xFF, delta);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private static int lerpChannel(int from, int to, float delta) {
        return Mth.clamp((int) (from + (to - from) * delta), 0, 255);
    }

    /**
     * Card button in the exact style of the E-key game menu entries.
     */
    public static final class MenuThemeButton extends Button {
        private final Component subtitle;
        private float hoverAmount;
        private boolean selected;

        public MenuThemeButton(int x, int y, int width, int height, Component message,
                               Component subtitle, OnPress onPress) {
            super(x, y, width, height, message, onPress, DEFAULT_NARRATION);
            this.subtitle = subtitle;
        }

        public MenuThemeButton selected(boolean selected) {
            this.selected = selected;
            return this;
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY,
                                    float partialTick) {
            float target = active && (isHoveredOrFocused() || selected) ? 1.0F : 0.0F;
            hoverAmount = Mth.lerp(0.25F, hoverAmount, target);

            int x = getX();
            int y = getY();
            int width = getWidth();
            int height = getHeight();

            int background = active
                    ? blend(PANEL, PANEL_HOVER, hoverAmount)
                    : PANEL_DISABLED;
            graphics.fill(x, y, x + width, y + height, background);

            int accentWidth = active && (isHoveredOrFocused() || selected) ? 3 : 1;
            int accent = active && (isHoveredOrFocused() || selected) ? GOLD : BORDER_SOFT;
            graphics.fill(x, y, x + accentWidth, y + height, accent);

            if (selected || isFocused()) {
                graphics.fill(x, y, x + width, y + 1, GOLD);
                graphics.fill(x, y + height - 1, x + width, y + height, GOLD);
            }

            int textColor = !active
                    ? 0xFF5E6C6E
                    : (hoverAmount > 0.3F ? 0xFFFFFFFF : 0xFFDCE6E7);
            Minecraft client = Minecraft.getInstance();
            graphics.drawString(client.font, getMessage(),
                    x + 14, y + (height - 8) / 2, textColor, true);

            if (subtitle != null) {
                int subtitleWidth = client.font.width(subtitle);
                int labelWidth = client.font.width(getMessage());
                if (width > subtitleWidth + labelWidth + 34) {
                    graphics.drawString(client.font, subtitle,
                            x + width - subtitleWidth - 12,
                            y + (height - 8) / 2, DIM, false);
                }
            }
        }
    }
}
