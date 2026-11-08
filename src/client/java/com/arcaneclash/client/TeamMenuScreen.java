package com.arcaneclash.client;

import com.arcaneclash.classsystem.ClassRegistry;
import com.arcaneclash.classsystem.PlayerClass;
import com.arcaneclash.game.GamePhase;
import com.arcaneclash.game.Team;
import com.arcaneclash.net.MenuStatePayload;
import com.arcaneclash.net.RequestMenuPayload;
import com.arcaneclash.net.SelectTeamPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * Team selection page opened with P. Class and spell configuration stays on
 * the K menu.
 */
public final class TeamMenuScreen extends ArcaneMenuScreen {
    private final List<MenuTheme.MenuThemeButton> buttons = new ArrayList<>();

    private MenuStatePayload state;
    private int refreshTicks;
    private int focusIndex;

    private int panelX;
    private int panelY;
    private int panelW;
    private int panelH;

    public TeamMenuScreen(MenuStatePayload state) {
        super(Component.translatable("menu.arcane_clash.team.title"));
        this.state = state;
    }

    public void update(MenuStatePayload state) {
        this.state = state;
        if (!state.allowed()
                || state.phase() == GamePhase.RUNNING
                || state.phase() == GamePhase.ROUND_END
                || state.phase() == GamePhase.ENDING) {
            onClose();
            return;
        }
        rebuild();
    }

    @Override
    protected void init() {
        rebuild();
    }

    private void rebuild() {
        clearWidgets();
        buttons.clear();

        int buttonH = 22;
        int gap = 6;
        panelW = Math.min(320, width - 60);
        panelH = 28 + buttonH * 2 + gap + 12 + 22 + 10;
        panelX = (width - panelW) / 2;
        panelY = Math.max(40, (height - panelH) / 2);

        int listY = panelY + 28;
        addTeamButton(Team.RED, panelX + 16, listY, panelW - 32, buttonH);
        addTeamButton(Team.BLUE, panelX + 16, listY + buttonH + gap,
                panelW - 32, buttonH);

        MenuTheme.MenuThemeButton done = new MenuTheme.MenuThemeButton(
                panelX + 16, listY + (buttonH + gap) * 2 + 4,
                panelW - 32, 20, Component.translatable("gui.done"), null,
                button -> onClose());
        addRenderableWidget(done);
        buttons.add(done);

        focusIndex = Math.min(focusIndex, buttons.size() - 1);
        updateFocus();
    }

    private void addTeamButton(Team team, int x, int y, int width, int height) {
        int count = team == Team.RED ? state.redCount() : state.blueCount();
        Component label = Component.translatable("menu.arcane_clash.team_entry",
                team.displayName(), Integer.toString(count),
                Integer.toString(state.teamSize()));
        MenuTheme.MenuThemeButton button = new MenuTheme.MenuThemeButton(
                x, y, width, height, label, null, pressed -> selectTeam(team));
        button.selected(team.id().equals(state.teamId()));
        addRenderableWidget(button);
        buttons.add(button);
    }

    private void selectTeam(Team team) {
        if (ClientPlayNetworking.canSend(SelectTeamPayload.TYPE)) {
            ClientPlayNetworking.send(new SelectTeamPayload(team.id()));
        }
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
                Component.translatable("menu.arcane_clash.team.subtitle"),
                width / 2, 12, appear());
        MenuTheme.drawCompactProfile(graphics, font, 8, 6, classLabel(), appear());

        Component current = state.teamId().isEmpty()
                ? Component.translatable("menu.arcane_clash.none")
                : teamLabel(state.teamId());
        graphics.drawCenteredString(font,
                Component.translatable("menu.arcane_clash.team.current", current),
                width / 2, panelY + panelH - 10, MenuTheme.MUTED);

        graphics.drawCenteredString(font,
                Component.translatable("menu.arcane_clash.team.hint"),
                width / 2, height - 34, MenuTheme.DIM);
    }

    private Component classLabel() {
        if (state.classId().isEmpty()) {
            return Component.translatable("menu.arcane_clash.none");
        }
        ResourceLocation id = ResourceLocation.tryParse(state.classId());
        PlayerClass playerClass = id == null ? null : ClassRegistry.get(id);
        return playerClass == null
                ? Component.translatable("menu.arcane_clash.none")
                : playerClass.displayName();
    }

    private Component teamLabel(String teamId) {
        Team team = Team.byId(teamId);
        return team == null
                ? Component.translatable("menu.arcane_clash.none")
                : team.displayName();
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_P || keyCode == GLFW.GLFW_KEY_ESCAPE) {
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
    public void tick() {
        super.tick();
        if (++refreshTicks >= 20) {
            refreshTicks = 0;
            if (ClientPlayNetworking.canSend(RequestMenuPayload.TYPE)) {
                ClientPlayNetworking.send(new RequestMenuPayload(false));
            }
        }
    }

    @Override
    public void onClose() {
        if (minecraft != null) {
            minecraft.setScreen(null);
        }
    }
}
