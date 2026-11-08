package com.arcaneclash.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.lwjgl.glfw.GLFW;

import java.util.List;

/**
 * Simple rules page opened from the game menu. The back button (and E/Esc)
 * returns to the menu instead of the world.
 */
public final class RulesScreen extends ArcaneMenuScreen {
    private static final String[] LINE_KEYS = {
            "menu.arcane_clash.rules.line1",
            "menu.arcane_clash.rules.line2",
            "menu.arcane_clash.rules.line3",
            "menu.arcane_clash.rules.line4",
            "menu.arcane_clash.rules.line5",
            "menu.arcane_clash.rules.line6"
    };

    private final Screen parent;

    public RulesScreen(Screen parent) {
        super(Component.translatable("menu.arcane_clash.rules.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        addRenderableWidget(new MenuTheme.MenuThemeButton(width / 2 - 60, height - 38,
                120, 20, Component.translatable("gui.back"), null, button -> onClose()));
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        int panelX = Math.max(24, width / 2 - 260);
        int panelW = Math.min(520, width - 48);
        MenuTheme.drawPanel(graphics, panelX, 47, panelW, height - 100, true);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);

        MenuTheme.drawTitle(graphics, font, title, null, width / 2, 22, appear());
        MenuTheme.drawCompactProfile(graphics, font, 8, 6, null, appear());

        int y = 62;
        for (String key : LINE_KEYS) {
            List<FormattedCharSequence> lines = font.split(Component.translatable(key), width - 96);
            for (FormattedCharSequence line : lines) {
                graphics.drawCenteredString(font, line, width / 2, y, MenuTheme.TEXT);
                y += 11;
            }
            y += 7;
        }

        graphics.drawCenteredString(font,
                Component.translatable("menu.arcane_clash.rules.footer"),
                width / 2, height - 52, MenuTheme.DIM);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_E || keyCode == GLFW.GLFW_KEY_ESCAPE) {
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void onClose() {
        if (minecraft != null) {
            minecraft.setScreen(parent);
        }
    }
}
