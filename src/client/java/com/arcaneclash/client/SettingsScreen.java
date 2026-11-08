package com.arcaneclash.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.AccessibilityOptionsScreen;
import net.minecraft.client.gui.screens.options.ChatOptionsScreen;
import net.minecraft.client.gui.screens.options.LanguageSelectScreen;
import net.minecraft.client.gui.screens.options.MouseSettingsScreen;
import net.minecraft.client.gui.screens.options.SkinCustomizationScreen;
import net.minecraft.client.gui.screens.options.SoundOptionsScreen;
import net.minecraft.client.gui.screens.options.VideoSettingsScreen;
import net.minecraft.client.gui.screens.options.controls.ControlsScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * Settings hub in the same card style as the E-key game menu. The category
 * screens themselves are vanilla screens; {@code ScreenThemeMixin} gives them
 * the Arcane Clash backdrop.
 */
public final class SettingsScreen extends ArcaneMenuScreen {
    private final Screen parent;
    private final List<MenuTheme.MenuThemeButton> buttons = new ArrayList<>();

    private int panelX;
    private int panelY;
    private int panelW;
    private int panelH;
    private int focusIndex;

    public SettingsScreen(Screen parent) {
        super(Component.translatable("menu.arcane_clash.settings.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        buttons.clear();

        List<Entry> entries = List.of(
                new Entry(Component.translatable("options.video"), this::openVideo),
                new Entry(Component.translatable("options.sounds"), this::openSound),
                new Entry(Component.translatable("options.controls"), this::openControls),
                new Entry(Component.translatable("options.mouse_settings"), this::openMouse),
                new Entry(Component.translatable("options.language"), this::openLanguage),
                new Entry(Component.translatable("options.chat.title"), this::openChat),
                new Entry(Component.translatable("options.accessibility.title"), this::openAccessibility),
                new Entry(Component.translatable("options.skinCustomisation.title"), this::openSkin)
        );

        int entryH = 20;
        int gap = 4;
        int columns = 2;
        int rows = (entries.size() + columns - 1) / columns;
        panelW = Mth.clamp((int) (width * 0.72), 280, 420);
        panelX = (width - panelW) / 2;
        int entryW = (panelW - 32 - 8) / columns;
        panelH = rows * entryH + (rows - 1) * gap + 28;
        panelY = Mth.clamp((height - panelH) / 2, 40, Math.max(40, height - panelH - 36));
        int listY = panelY + 22;

        for (int index = 0; index < entries.size(); index++) {
            Entry entry = entries.get(index);
            int column = index % columns;
            int row = index / columns;
            MenuTheme.MenuThemeButton button = new MenuTheme.MenuThemeButton(
                    panelX + 16 + column * (entryW + 8),
                    listY + row * (entryH + gap),
                    entryW, entryH, entry.label(), null, pressed -> entry.action().run());
            addRenderableWidget(button);
            buttons.add(button);
        }

        MenuTheme.MenuThemeButton back = new MenuTheme.MenuThemeButton(
                width / 2 - 60, height - 24, 120, 18,
                Component.translatable("gui.back"), null, button -> onClose());
        addRenderableWidget(back);

        focusIndex = 0;
        updateFocus();
    }

    private void openVideo() {
        Minecraft client = Minecraft.getInstance();
        client.setScreen(new VideoSettingsScreen(this, client, client.options));
    }

    private void openSound() {
        Minecraft client = Minecraft.getInstance();
        client.setScreen(new SoundOptionsScreen(this, client.options));
    }

    private void openControls() {
        Minecraft client = Minecraft.getInstance();
        client.setScreen(new ControlsScreen(this, client.options));
    }

    private void openMouse() {
        Minecraft client = Minecraft.getInstance();
        client.setScreen(new MouseSettingsScreen(this, client.options));
    }

    private void openLanguage() {
        Minecraft client = Minecraft.getInstance();
        client.setScreen(new LanguageSelectScreen(this, client.options, client.getLanguageManager()));
    }

    private void openChat() {
        Minecraft client = Minecraft.getInstance();
        client.setScreen(new ChatOptionsScreen(this, client.options));
    }

    private void openAccessibility() {
        Minecraft client = Minecraft.getInstance();
        client.setScreen(new AccessibilityOptionsScreen(this, client.options));
    }

    private void openSkin() {
        Minecraft client = Minecraft.getInstance();
        client.setScreen(new SkinCustomizationScreen(this, client.options));
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY,
                                 float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        MenuTheme.drawPanel(graphics, panelX, panelY, panelW, panelH, true);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);

        MenuTheme.drawTitle(graphics, font, title,
                Component.translatable("menu.arcane_clash.settings.subtitle"),
                width / 2, 14, appear());
        MenuTheme.drawCompactProfile(graphics, font, 8, 6, null, appear());

        Component hint = Component.translatable("menu.arcane_clash.settings.hint");
        graphics.drawCenteredString(font, hint, width / 2, height - 38, MenuTheme.DIM);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_E || keyCode == GLFW.GLFW_KEY_ESCAPE) {
            onClose();
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_DOWN || keyCode == GLFW.GLFW_KEY_TAB) {
            moveFocus(1);
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_UP) {
            moveFocus(-1);
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER
                || keyCode == GLFW.GLFW_KEY_SPACE) {
            if (!buttons.isEmpty()) {
                buttons.get(focusIndex).onPress();
            }
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void moveFocus(int delta) {
        if (buttons.isEmpty()) {
            return;
        }
        focusIndex = (focusIndex + delta + buttons.size()) % buttons.size();
        updateFocus();
    }

    private void updateFocus() {
        for (int index = 0; index < buttons.size(); index++) {
            buttons.get(index).setFocused(index == focusIndex);
        }
    }

    @Override
    public void onClose() {
        if (minecraft != null) {
            minecraft.setScreen(parent);
        }
    }

    private record Entry(Component label, Runnable action) {
    }
}
