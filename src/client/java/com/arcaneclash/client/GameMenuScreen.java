package com.arcaneclash.client;

import com.arcaneclash.classsystem.ClassRegistry;
import com.arcaneclash.classsystem.PlayerClass;
import com.arcaneclash.game.GamePhase;
import com.arcaneclash.game.ResourceKind;
import com.arcaneclash.game.Team;
import com.arcaneclash.net.CombatSyncPayload;
import com.arcaneclash.net.RequestMenuPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * In-world game menu opened with E in survival and adventure mode.
 * Inspired by the MenuHubScreen layout from the "new" project: a player card
 * on the left and a keyboard/mouse navigable entry list on the right.
 */
public final class GameMenuScreen extends ArcaneMenuScreen {
    private static final int GOLD = 0xFFD8B45A;
    private static final int TEXT = 0xFFF1F1F1;
    private static final int MUTED = 0xFF8FA3A5;
    private static final int PANEL = 0xCC121D1F;
    private static final int PANEL_BORDER = 0xFF243638;

    private final List<MenuButton> buttons = new ArrayList<>();

    private int focusIndex;
    private int cardX;
    private int cardY;
    private int cardW;
    private int cardH;
    private int listX;
    private int listY;
    private int listW;
    private int entryH;
    private int entryGap;

    public GameMenuScreen() {
        super(Component.translatable("menu.arcane_clash.game_title"));
    }

    @Override
    protected void init() {
        super.init();
        buttons.clear();

        List<Entry> entries = buildEntries();
        layout(entries.size());

        for (int index = 0; index < entries.size(); index++) {
            Entry entry = entries.get(index);
            int y = listY + index * (entryH + entryGap);
            MenuButton button = new MenuButton(listX, y, listW, entryH,
                    entry.label(), entry.hint(), ignored -> entry.action().run());
            button.active = entry.enabled();
            addRenderableWidget(button);
            buttons.add(button);
        }

        focusIndex = 0;
        updateFocus();
    }

    private void layout(int count) {
        entryH = height < 300 ? (count > 6 ? 24 : 28) : 34;
        entryGap = height < 300 ? 2 : 4;
        int listHeight = count * entryH + Math.max(0, count - 1) * entryGap;

        listW = Mth.clamp((int) (width * 0.52), 180, 300);
        cardW = Mth.clamp((int) (width * 0.34), 150, 240);
        int gap = Math.max(16, (width - cardW - listW) / 6);
        int totalWidth = cardW + gap + listW;

        cardX = Math.max(12, (width - totalWidth) / 2);
        listX = cardX + cardW + gap;
        listY = Math.max(46, (height - listHeight) / 2);

        cardH = Math.min(190, Math.max(130, height - 92));
        cardY = Math.max(46, (height - cardH) / 2);
    }

    private List<Entry> buildEntries() {
        CombatSyncPayload state = CombatHud.current();
        boolean inMatch = state != null && state.phase() != GamePhase.CLOSED;
        boolean canPickClass = AdminSettingsState.allowClassMenuBeforeStart()
                && (state == null
                || state.phase() == GamePhase.CLOSED
                || state.phase() == GamePhase.WAITING
                || state.phase() == GamePhase.COUNTDOWN);
        boolean operator = minecraft != null && minecraft.player != null
                && minecraft.player.hasPermissions(2);

        List<Entry> entries = new ArrayList<>(7);
        entries.add(new Entry(
                Component.translatable("menu.arcane_clash.game.resume"),
                Component.translatable("menu.arcane_clash.game.resume_hint"),
                true, this::onClose));
        entries.add(new Entry(
                Component.translatable("menu.arcane_clash.game.class"),
                Component.translatable("menu.arcane_clash.game.class_hint"),
                canPickClass, this::openClassMenu));
        entries.add(new Entry(
                Component.translatable("menu.arcane_clash.game.inventory"),
                Component.translatable("menu.arcane_clash.game.inventory_hint"),
                true, this::openInventory));
        entries.add(new Entry(
                Component.translatable("menu.arcane_clash.game.rules"),
                Component.translatable("menu.arcane_clash.game.rules_hint"),
                true, this::openRules));
        entries.add(new Entry(
                Component.translatable("menu.arcane_clash.game.settings"),
                Component.translatable("menu.arcane_clash.game.settings_hint"),
                true, this::openSettings));
        if (operator) {
            entries.add(new Entry(
                    Component.translatable("menu.arcane_clash.game.admin"),
                    Component.translatable("menu.arcane_clash.game.admin_hint"),
                    true, this::openAdminBackend));
        }
        entries.add(new Entry(
                Component.translatable("menu.arcane_clash.game.leave"),
                Component.translatable("menu.arcane_clash.game.leave_hint"),
                inMatch, this::leaveMatch));
        return entries;
    }

    private void openClassMenu() {
        if (minecraft == null) {
            return;
        }
        minecraft.setScreen(null);
        if (ClientPlayNetworking.canSend(RequestMenuPayload.TYPE)) {
            ClientPlayNetworking.send(new RequestMenuPayload(true));
        }
    }

    private void openInventory() {
        if (minecraft != null && minecraft.player != null) {
            minecraft.setScreen(new ArcaneInventoryScreen(minecraft.player));
        }
    }

    private void openRules() {
        if (minecraft != null) {
            minecraft.setScreen(new RulesScreen(this));
        }
    }

    private void openSettings() {
        if (minecraft != null) {
            minecraft.setScreen(new SettingsScreen(this));
        }
    }

    private void openAdminBackend() {
        if (minecraft != null && minecraft.player != null
                && minecraft.player.hasPermissions(2)) {
            minecraft.setScreen(new AdminBackendScreen(this));
        }
    }

    private void leaveMatch() {
        if (minecraft != null && minecraft.player != null) {
            minecraft.player.connection.sendCommand("ac leave");
        }
        onClose();
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        float appear = appear();

        graphics.fill(cardX - 1, cardY - 1, cardX + cardW + 1, cardY + cardH + 1,
                withAlpha(PANEL_BORDER, appear));
        graphics.fill(cardX, cardY, cardX + cardW, cardY + cardH, withAlpha(PANEL, appear));
        graphics.fill(cardX, cardY, cardX + cardW, cardY + 2, withAlpha(GOLD, appear));
        graphics.fill(cardX, 40, listX + listW, 41, withAlpha(0x66D8B45A, appear));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);

        float appear = appear();
        graphics.drawString(font, Component.translatable("menu.arcane_clash.game_title"),
                cardX, 16, withAlpha(GOLD, appear), true);
        graphics.drawString(font, Component.translatable("menu.arcane_clash.game_subtitle"),
                cardX, 28, withAlpha(MUTED, appear), false);

        Component closeHint = Component.translatable("menu.arcane_clash.game.close_hint");
        graphics.drawString(font, closeHint,
                width - font.width(closeHint) - cardX, 16, withAlpha(MUTED, appear), false);

        drawPlayerCard(graphics, appear);

        if (!buttons.isEmpty()) {
            MenuButton first = buttons.get(0);
            MenuButton last = buttons.get(buttons.size() - 1);
            graphics.fill(listX - 8, first.getY(), listX - 7,
                    last.getY() + last.getHeight(), withAlpha(0x553D5558, appear));
        }

        ThemedHotbar.renderOverlay(graphics);
    }

    private void drawPlayerCard(GuiGraphics graphics, float appear) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null) {
            return;
        }

        int faceSize = cardW < 190 ? 32 : 40;
        int textX = cardX + 14 + faceSize + 10;
        PlayerFaceRenderer.draw(graphics, client.player.getSkin(),
                cardX + 14, cardY + 16, faceSize);
        graphics.drawString(font, client.player.getName(), textX, cardY + 18,
                withAlpha(TEXT, appear), true);

        CombatSyncPayload state = CombatHud.current();
        if (state == null || state.phase() == GamePhase.CLOSED) {
            graphics.drawString(font, Component.translatable("menu.arcane_clash.game.not_in_match"),
                    textX, cardY + 34, withAlpha(MUTED, appear), false);
        } else {
            graphics.drawString(font, Component.translatable("menu.arcane_clash.game.player_line",
                            teamName(state), factionName(state), className(state)),
                    textX, cardY + 34, withAlpha(MUTED, appear), false);

            graphics.drawString(font, Component.translatable("menu.arcane_clash.game.phase_line",
                            Component.translatable(state.phase().hudKey())),
                    cardX + 14, cardY + 70, withAlpha(TEXT, appear), true);

            Component roundLine = state.roundNumber() > 0
                    ? Component.translatable("menu.arcane_clash.game.round_line",
                    Integer.toString(state.roundNumber()),
                    Integer.toString(state.redWins()),
                    Integer.toString(state.blueWins()))
                    : Component.translatable("menu.arcane_clash.game.round_pending");
            graphics.drawString(font, roundLine, cardX + 14, cardY + 84,
                    withAlpha(MUTED, appear), false);

            drawManaBar(graphics, state, appear);
        }

        graphics.drawString(font, Component.translatable("menu.arcane_clash.game.card_hint"),
                cardX + 14, cardY + cardH - 18, withAlpha(0xFF718284, appear), false);
    }

    private void drawManaBar(GuiGraphics graphics, CombatSyncPayload state, float appear) {
        PlayerClass playerClass = resolveClass(state.classId());
        ResourceKind resource = playerClass == null
                ? ResourceKind.NONE
                : playerClass.faction().resource();
        if (!resource.hasResource() || state.maxMana() <= 0) {
            return;
        }

        int barX = cardX + 14;
        int barY = cardY + 112;
        int barW = cardW - 28;
        int barH = 8;

        graphics.fill(barX - 1, barY - 1, barX + barW + 1, barY + barH + 1,
                withAlpha(0xFF0A1011, appear));
        graphics.fill(barX, barY, barX + barW, barY + barH, withAlpha(0xFF1E2A2C, appear));

        int maxMana = Math.max(1, state.maxMana());
        int mana = Mth.clamp(state.mana(), 0, maxMana);
        int color = resource == ResourceKind.CURSED_ENERGY
                ? 0xFFB36AE0
                : teamColor(state.teamBits());
        graphics.fill(barX, barY, barX + (int) ((long) barW * mana / maxMana), barY + barH,
                withAlpha(color, appear));

        graphics.drawString(font, Component.translatable(resource.labelKey(),
                        Integer.toString(mana), Integer.toString(maxMana)),
                barX, barY - 10, withAlpha(MUTED, appear), false);
    }

    private static Component teamName(CombatSyncPayload state) {
        return switch (state.teamBits()) {
            case 1 -> Team.RED.displayName();
            case 2 -> Team.BLUE.displayName();
            default -> Component.translatable("menu.arcane_clash.none");
        };
    }

    private static Component factionName(CombatSyncPayload state) {
        PlayerClass playerClass = resolveClass(state.classId());
        return playerClass == null
                ? Component.translatable("menu.arcane_clash.none")
                : playerClass.faction().displayName();
    }

    private static Component className(CombatSyncPayload state) {
        PlayerClass playerClass = resolveClass(state.classId());
        return playerClass == null
                ? Component.translatable("menu.arcane_clash.none")
                : playerClass.displayName();
    }

    private static PlayerClass resolveClass(String classId) {
        if (classId.isEmpty()) {
            return null;
        }
        ResourceLocation id = ResourceLocation.tryParse(classId);
        return id == null ? null : ClassRegistry.get(id);
    }

    private static int teamColor(int teamBits) {
        return switch (teamBits) {
            case 1 -> 0xFFE04A4A;
            case 2 -> 0xFF4A6AE0;
            default -> 0xFF4AB0E0;
        };
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_E || keyCode == GLFW.GLFW_KEY_ESCAPE) {
            onClose();
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_DOWN || keyCode == GLFW.GLFW_KEY_RIGHT
                || keyCode == GLFW.GLFW_KEY_TAB) {
            moveFocus(1);
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_UP || keyCode == GLFW.GLFW_KEY_LEFT) {
            moveFocus(-1);
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER
                || keyCode == GLFW.GLFW_KEY_SPACE) {
            if (!buttons.isEmpty()) {
                MenuButton button = buttons.get(focusIndex);
                if (button.active) {
                    button.onPress();
                }
            }
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void moveFocus(int delta) {
        if (buttons.isEmpty()) {
            return;
        }
        for (int attempt = 0; attempt < buttons.size(); attempt++) {
            focusIndex = (focusIndex + delta + buttons.size()) % buttons.size();
            if (buttons.get(focusIndex).active) {
                break;
            }
        }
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
            minecraft.setScreen(null);
        }
    }

    private static int withAlpha(int color, float factor) {
        int alpha = Mth.clamp((int) (((color >> 24) & 0xFF) * factor), 0, 255);
        return (alpha << 24) | (color & 0xFFFFFF);
    }

    private record Entry(Component label, Component hint, boolean enabled, Runnable action) {
    }

    private final class MenuButton extends Button {
        private final Component hint;
        private float hoverAmount;

        private MenuButton(int x, int y, int width, int height, Component message,
                           Component hint, OnPress onPress) {
            super(x, y, width, height, message, onPress, DEFAULT_NARRATION);
            this.hint = hint;
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            float target = active && isHoveredOrFocused() ? 1.0F : 0.0F;
            hoverAmount = Mth.lerp(0.25F, hoverAmount, target);
            float appear = appear();

            int x = getX();
            int y = getY();
            int w = getWidth();
            int h = getHeight();

            int base = active ? blend(0xCC1A2628, 0xE62B3B3D, hoverAmount) : 0x99101819;
            graphics.fill(x, y, x + w, y + h, withAlpha(base, appear));

            int accent = active && isHoveredOrFocused() ? GOLD : 0x663D5558;
            graphics.fill(x, y, x + (active && isHoveredOrFocused() ? 3 : 1), y + h,
                    withAlpha(accent, appear));

            if (active && isFocused()) {
                graphics.fill(x, y, x + w, y + 1, withAlpha(GOLD, appear));
                graphics.fill(x, y + h - 1, x + w, y + h, withAlpha(GOLD, appear));
            }

            int labelColor = active
                    ? (hoverAmount > 0.3F ? 0xFFFFFFFF : 0xFFDCE6E7)
                    : 0xFF5E6C6E;
            graphics.drawString(Minecraft.getInstance().font, getMessage(),
                    x + 14, y + (h - 8) / 2, withAlpha(labelColor, appear), true);

            if (hint != null) {
                int hintWidth = Minecraft.getInstance().font.width(hint);
                if (w > hintWidth + Minecraft.getInstance().font.width(getMessage()) + 34) {
                    graphics.drawString(Minecraft.getInstance().font, hint,
                            x + w - hintWidth - 12, y + (h - 8) / 2,
                            withAlpha(0xFF6F8082, appear), false);
                }
            }
        }
    }

    private static int blend(int from, int to, float t) {
        int a = (int) (((from >> 24) & 0xFF) + (((to >> 24) & 0xFF) - ((from >> 24) & 0xFF)) * t);
        int r = (int) (((from >> 16) & 0xFF) + (((to >> 16) & 0xFF) - ((from >> 16) & 0xFF)) * t);
        int g = (int) (((from >> 8) & 0xFF) + (((to >> 8) & 0xFF) - ((from >> 8) & 0xFF)) * t);
        int b = (int) ((from & 0xFF) + ((to & 0xFF) - (from & 0xFF)) * t);
        return (Mth.clamp(a, 0, 255) << 24)
                | (Mth.clamp(r, 0, 255) << 16)
                | (Mth.clamp(g, 0, 255) << 8)
                | Mth.clamp(b, 0, 255);
    }
}
