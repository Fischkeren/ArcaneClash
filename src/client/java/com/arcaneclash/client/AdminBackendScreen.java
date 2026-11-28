package com.arcaneclash.client;

import com.arcaneclash.config.MatchRules;
import com.arcaneclash.game.GamePhase;
import com.arcaneclash.game.MatchMode;
import com.arcaneclash.net.AdminSettingsPayload;
import com.arcaneclash.net.CombatSyncPayload;
import com.arcaneclash.net.RequestAdminSettingsPayload;
import com.arcaneclash.net.UpdateAdminSettingsPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

/**
 * Admin backend opened from the E menu. Three pages:
 * <ul>
 *     <li>match format: team size, regulation round count, overtime, start</li>
 *     <li>spell unlocks: black / ancient unlock round, mode and interval</li>
 *     <li>lobby switches: class menu, auto GUI and combat HUD</li>
 * </ul>
 * Changes are sent to the server immediately and persisted.
 */
public final class AdminBackendScreen extends ArcaneMenuScreen {
    private static final int PAGE_MATCH = 0;
    private static final int PAGE_UNLOCK = 1;
    private static final int PAGE_OTHER = 2;

    private final Screen parent;
    private final List<RowView> rows = new ArrayList<>();

    private boolean allowClassMenu;
    private boolean autoOpenGui;
    private boolean showCombatUiBeforeStart;
    private int teamSize;
    private int totalRounds;
    private boolean overtime;
    private int blackUnlockRound;
    private boolean blackRandom;
    private int blackUnlockInterval;
    private int ancientUnlockRound;
    private boolean ancientRandom;
    private int ancientUnlockInterval;
    private boolean allowSkillsBeforeStart;
    private int matchModeOrdinal;
    private int captureScore;
    private int page;
    private boolean requested;
    private GamePhase lastPhase;
    /** Row pitch; compressed on short GUI heights so buttons stay reachable. */
    private int rowGap = 28;

    public AdminBackendScreen(Screen parent) {
        super(Component.translatable("menu.arcane_clash.admin.title"));
        this.parent = parent;
        loadFromState();
    }

    private void loadFromState() {
        allowClassMenu = AdminSettingsState.allowClassMenuBeforeStart();
        autoOpenGui = AdminSettingsState.autoOpenClassMenuBeforeStart();
        showCombatUiBeforeStart = AdminSettingsState.showCombatHudBeforeStart();
        teamSize = AdminSettingsState.teamSize();
        totalRounds = AdminSettingsState.totalRounds();
        overtime = AdminSettingsState.overtime();
        blackUnlockRound = AdminSettingsState.blackUnlockRound();
        blackRandom = AdminSettingsState.blackRandom();
        blackUnlockInterval = AdminSettingsState.blackUnlockInterval();
        ancientUnlockRound = AdminSettingsState.ancientUnlockRound();
        ancientRandom = AdminSettingsState.ancientRandom();
        ancientUnlockInterval = AdminSettingsState.ancientUnlockInterval();
        allowSkillsBeforeStart = AdminSettingsState.allowSkillsBeforeStart();
        matchModeOrdinal = AdminSettingsState.matchModeOrdinal();
        captureScore = AdminSettingsState.captureScore();
    }

    @Override
    protected void init() {
        rows.clear();
        lastPhase = currentPhase();

        if (!requested && ClientPlayNetworking.canSend(RequestAdminSettingsPayload.TYPE)) {
            requested = true;
            ClientPlayNetworking.send(new RequestAdminSettingsPayload());
        }

        if (!isOperator()) {
            addRenderableWidget(new MenuTheme.MenuThemeButton(width / 2 - 60, height - 24,
                    120, 18, Component.translatable("gui.back"), null, button -> onClose()));
            return;
        }

        int centerX = width / 2;
        addTabs(centerX);

        rowGap = height < 300 ? 22 : 28;
        int y = height < 300 ? 58 : 68;
        switch (page) {
            case PAGE_MATCH -> {
                y = addNumberRow(centerX, y, "menu.arcane_clash.admin.team_size",
                        teamSize, 1, 50, value -> {
                            teamSize = value;
                            apply();
                        });
                y = addOptionsRow(centerX, y, "menu.arcane_clash.admin.total_rounds",
                        totalRounds, MatchRules.TOTAL_ROUND_OPTIONS, this::changeTotalRounds);
                y = addBooleanRow(centerX, y, "menu.arcane_clash.admin.overtime",
                        overtime, value -> {
                            overtime = value;
                            apply();
                        });
                y = addMatchModeRow(centerX, y);
                y = addNumberRow(centerX, y, "menu.arcane_clash.admin.capture_score",
                        captureScore, 20, 1000, 10, value -> {
                            captureScore = value;
                            apply();
                        });
                addStartButton(centerX, y);
            }
            case PAGE_UNLOCK -> {
                y = addNumberRow(centerX, y, "menu.arcane_clash.admin.black_round",
                        blackUnlockRound, 0, totalRounds, value -> {
                            blackUnlockRound = value;
                            apply();
                        });
                y = addModeRow(centerX, y, "menu.arcane_clash.admin.black_mode",
                        blackRandom, value -> {
                            blackRandom = value;
                            apply();
                        });
                y = addNumberRow(centerX, y, "menu.arcane_clash.admin.black_interval",
                        blackUnlockInterval, 1, Math.max(1, totalRounds), value -> {
                            blackUnlockInterval = value;
                            apply();
                        });
                y += 6;
                y = addNumberRow(centerX, y, "menu.arcane_clash.admin.ancient_round",
                        ancientUnlockRound, 0, totalRounds, value -> {
                            ancientUnlockRound = value;
                            apply();
                        });
                y = addModeRow(centerX, y, "menu.arcane_clash.admin.ancient_mode",
                        ancientRandom, value -> {
                            ancientRandom = value;
                            apply();
                        });
                addNumberRow(centerX, y, "menu.arcane_clash.admin.ancient_interval",
                        ancientUnlockInterval, 1, Math.max(1, totalRounds), value -> {
                            ancientUnlockInterval = value;
                            apply();
                        });
            }
            case PAGE_OTHER -> {
                addBooleanRow(centerX, y, "menu.arcane_clash.admin.allow_class",
                        allowClassMenu, value -> {
                            allowClassMenu = value;
                            apply();
                        });
                y += 28;
                addBooleanRow(centerX, y, "menu.arcane_clash.admin.auto_gui",
                        autoOpenGui, value -> {
                            autoOpenGui = value;
                            apply();
                        });
                y += 28;
                addBooleanRow(centerX, y, "menu.arcane_clash.admin.combat_hud",
                        showCombatUiBeforeStart, value -> {
                            showCombatUiBeforeStart = value;
                            apply();
                        });
                y += 28;
                addBooleanRow(centerX, y, "menu.arcane_clash.admin.skills_before_start",
                        allowSkillsBeforeStart, value -> {
                            allowSkillsBeforeStart = value;
                            apply();
                        });
            }
            default -> {
            }
        }

        addRenderableWidget(new MenuTheme.MenuThemeButton(centerX - 60, height - 24,
                120, 18, Component.translatable("gui.back"), null, button -> onClose()));
    }

    @Override
    public void tick() {
        super.tick();
        GamePhase phase = currentPhase();
        if (phase != lastPhase) {
            lastPhase = phase;
            rebuild();
        }
    }

    private static GamePhase currentPhase() {
        CombatSyncPayload state = CombatHud.current();
        return state == null ? null : state.phase();
    }

    private void addTabs(int centerX) {
        addRenderableWidget(new MenuTheme.MenuThemeButton(centerX - 159, 38, 102, 18,
                Component.translatable("menu.arcane_clash.admin.page.match"), null,
                button -> switchPage(PAGE_MATCH)).selected(page == PAGE_MATCH));
        addRenderableWidget(new MenuTheme.MenuThemeButton(centerX - 53, 38, 106, 18,
                Component.translatable("menu.arcane_clash.admin.page.unlock"), null,
                button -> switchPage(PAGE_UNLOCK)).selected(page == PAGE_UNLOCK));
        addRenderableWidget(new MenuTheme.MenuThemeButton(centerX + 57, 38, 102, 18,
                Component.translatable("menu.arcane_clash.admin.page.other"), null,
                button -> switchPage(PAGE_OTHER)).selected(page == PAGE_OTHER));
    }

    private void switchPage(int newPage) {
        page = newPage;
        rebuild();
    }

    /** Adds a numeric row and returns the next y position. */
    private int addNumberRow(int centerX, int y, String labelKey, int value,
                             int min, int max, IntConsumer setter) {
        return addNumberRow(centerX, y, labelKey, value, min, max, 1, setter);
    }

    private int addNumberRow(int centerX, int y, String labelKey, int value,
                             int min, int max, int step, IntConsumer setter) {
        rows.add(new RowView(y,
                Component.translatable(labelKey),
                Component.literal(Integer.toString(value))));
        addArrow(centerX + 96, y, "<",
                () -> setter.accept(Math.max(min, value - step)));
        addArrow(centerX + 124, y, ">",
                () -> setter.accept(Math.min(max, value + step)));
        return y + rowGap;
    }

    /** Adds the match mode selector row. */
    private int addMatchModeRow(int centerX, int y) {
        MatchMode mode = MatchMode.byOrdinal(matchModeOrdinal);
        rows.add(new RowView(y,
                Component.translatable("menu.arcane_clash.admin.match_mode"),
                mode.displayName()));
        addArrow(centerX + 96, y, "<", () -> {
            matchModeOrdinal = cycleMode(-1);
            apply();
        });
        addArrow(centerX + 124, y, ">", () -> {
            matchModeOrdinal = cycleMode(1);
            apply();
        });
        return y + rowGap;
    }

    private int cycleMode(int delta) {
        int count = MatchMode.values().length;
        return (matchModeOrdinal + delta + count) % count;
    }

    /** Adds a row that steps through an explicit list of options. */
    private int addOptionsRow(int centerX, int y, String labelKey, int value,
                              int[] options, IntConsumer setter) {
        rows.add(new RowView(y,
                Component.translatable(labelKey),
                Component.literal(Integer.toString(value))));
        addArrow(centerX + 96, y, "<", () -> setter.accept(stepOption(value, options, -1)));
        addArrow(centerX + 124, y, ">", () -> setter.accept(stepOption(value, options, 1)));
        return y + rowGap;
    }

    private static int stepOption(int value, int[] options, int delta) {
        int index = 0;
        for (int i = 0; i < options.length; i++) {
            if (options[i] == value) {
                index = i;
                break;
            }
        }
        int next = (index + delta + options.length) % options.length;
        return options[next];
    }

    /** Adds an on/off row and returns the next y position. */
    private int addBooleanRow(int centerX, int y, String labelKey, boolean value,
                              java.util.function.Consumer<Boolean> setter) {
        rows.add(new RowView(y,
                Component.translatable(labelKey),
                Component.translatable("menu.arcane_clash.admin.value."
                        + (value ? "on" : "off"))));
        addArrow(centerX + 96, y, "<", () -> setter.accept(!value));
        addArrow(centerX + 124, y, ">", () -> setter.accept(!value));
        return y + rowGap;
    }

    /** Adds an unlock-mode row (all at once / one random spell per interval). */
    private int addModeRow(int centerX, int y, String labelKey, boolean random,
                           java.util.function.Consumer<Boolean> setter) {
        rows.add(new RowView(y,
                Component.translatable(labelKey),
                Component.translatable("menu.arcane_clash.admin.value."
                        + (random ? "random" : "all"))));
        addArrow(centerX + 96, y, "<", () -> setter.accept(!random));
        addArrow(centerX + 124, y, ">", () -> setter.accept(!random));
        return y + rowGap;
    }

    private void addStartButton(int centerX, int y) {
        CombatSyncPayload state = CombatHud.current();
        GamePhase phase = state == null ? null : state.phase();
        // If the admin has no combat snapshot yet (for example they have not
        // joined), still allow the click and let the server decide.
        boolean canOpen = state == null || phase == GamePhase.CLOSED;
        boolean canStart = state == null || phase == GamePhase.WAITING;

        MenuTheme.MenuThemeButton open = new MenuTheme.MenuThemeButton(centerX - 140, y,
                136, 20, Component.translatable("menu.arcane_clash.admin.open_game"), null,
                button -> sendGameCommand("ac game open", false));
        open.active = canOpen;
        addRenderableWidget(open);

        MenuTheme.MenuThemeButton start = new MenuTheme.MenuThemeButton(centerX + 4, y,
                136, 20, Component.translatable("menu.arcane_clash.admin.start"), null,
                button -> sendGameCommand("ac game start", true));
        start.active = canStart;
        addRenderableWidget(start);

        if (!canOpen && !canStart && height >= 300) {
            rows.add(new RowView(y + 24,
                    Component.translatable("menu.arcane_clash.admin.start_hint"),
                    Component.empty()));
        }
    }

    private void addArrow(int x, int y, String glyph, Runnable action) {
        addRenderableWidget(new MenuTheme.MenuThemeButton(x, y, 22, 20,
                Component.literal(glyph), null, button -> action.run()));
    }

    private void changeTotalRounds(int value) {
        if (!MatchRules.isValidTotalRounds(value)) {
            return;
        }
        totalRounds = value;
        MatchRules.UnlockDefault defaults = MatchRules.defaultUnlock(value);
        blackUnlockRound = defaults.unlockRound();
        blackRandom = defaults.random();
        blackUnlockInterval = defaults.interval();
        ancientUnlockRound = defaults.unlockRound();
        ancientRandom = defaults.random();
        ancientUnlockInterval = defaults.interval();
        apply();
    }

    private void sendGameCommand(String command, boolean closeScreen) {
        if (minecraft != null && minecraft.player != null) {
            minecraft.player.connection.sendCommand(command);
            if (closeScreen) {
                minecraft.setScreen(null);
            }
        }
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        int centerX = width / 2;
        MenuTheme.drawPanel(graphics, centerX - 170, 44, 340,
                Math.min(220, height - 78), true);
    }

    private boolean isOperator() {
        return minecraft != null && minecraft.player != null && minecraft.player.hasPermissions(2);
    }

    private void apply() {
        if (ClientPlayNetworking.canSend(UpdateAdminSettingsPayload.TYPE)) {
            ClientPlayNetworking.send(new UpdateAdminSettingsPayload(
                    allowClassMenu, autoOpenGui, showCombatUiBeforeStart,
                    teamSize, totalRounds, overtime,
                    blackUnlockRound, blackRandom, blackUnlockInterval,
                    ancientUnlockRound, ancientRandom, ancientUnlockInterval,
                    allowSkillsBeforeStart, matchModeOrdinal, captureScore));
        }
        rebuild();
    }

    public void refresh(AdminSettingsPayload payload) {
        AdminSettingsState.set(payload);
        loadFromState();
        rebuild();
    }

    private void rebuild() {
        clearWidgets();
        init();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);

        int centerX = width / 2;
        MenuTheme.drawTitle(graphics, font, title, null, centerX, 14, appear());
        MenuTheme.drawCompactProfile(graphics, font, 8, 6,
                Component.translatable("menu.arcane_clash.game.admin"), appear());

        if (!isOperator()) {
            graphics.drawCenteredString(font,
                    Component.translatable("menu.arcane_clash.admin.op_only"),
                    centerX, 74, MenuTheme.TEXT);
            return;
        }

        for (RowView row : rows) {
            int color = row.value().getString().isEmpty() ? MenuTheme.MUTED : MenuTheme.TEXT;
            graphics.drawString(font, row.label(), centerX - 150, row.y() + 6,
                    color, false);
            int width = font.width(row.value());
            graphics.drawString(font, row.value(), centerX + 88 - width,
                    row.y() + 6, MenuTheme.GOLD, false);
        }

        String hintKey = switch (page) {
            case PAGE_MATCH -> "menu.arcane_clash.admin.hint.match";
            case PAGE_UNLOCK -> "menu.arcane_clash.admin.hint.unlock";
            default -> "menu.arcane_clash.admin.hint.other";
        };
        graphics.drawCenteredString(font, Component.translatable(hintKey),
                centerX, height - 46, MenuTheme.MUTED);
        graphics.drawCenteredString(font,
                Component.translatable("menu.arcane_clash.admin.footer"),
                centerX, height - 34, MenuTheme.DIM);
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

    private record RowView(int y, Component label, Component value) {
    }
}
