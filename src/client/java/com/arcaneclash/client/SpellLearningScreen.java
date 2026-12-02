package com.arcaneclash.client;

import com.arcaneclash.classsystem.ClassRegistry;
import com.arcaneclash.classsystem.PlayerClass;
import com.arcaneclash.game.Faction;
import com.arcaneclash.net.CombatSyncPayload;
import com.arcaneclash.net.ModNetworking;
import com.arcaneclash.net.SelectLoadoutPayload;
import com.arcaneclash.spell.Spell;
import com.arcaneclash.spell.SpellAccess;
import com.arcaneclash.spell.SpellRegistry;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * In-match spell learning menu opened with E after the match starts.
 * The player equips up to four spells from the currently unlocked pool;
 * black magic unlocks for Death Eaters from round 2, ancient magic is never
 * learnable, and Jujutsu characters have their public pool from the start.
 */
public final class SpellLearningScreen extends ArcaneMenuScreen {
    private static final int PAGE_SIZE = 8;

    private final PlayerClass playerClass;
    private final int round;
    private final List<ResourceLocation> available;
    private final List<ResourceLocation> selected = new ArrayList<>();

    private int page;
    private int gridY;
    private int pageY;

    public SpellLearningScreen() {
        super(Component.translatable("menu.arcane_clash.learning.title"));
        CombatSyncPayload state = CombatHud.current();
        this.round = state == null ? 1 : Math.max(1, state.roundNumber());
        this.playerClass = state == null ? null : resolveClass(state.classId());
        this.available = playerClass == null
                ? List.of()
                : SpellAccess.viewable(playerClass,
                                SpellUnlockState.black(), SpellUnlockState.ancient())
                        .stream()
                        .filter(id -> {
                            Spell spell = SpellRegistry.get(id);
                            return spell != null && spell.canUseClass(playerClass);
                        })
                        .toList();
        if (state != null) {
            for (ResourceLocation id : ModNetworking.decodeLoadout(state.loadout())) {
                Spell spell = SpellRegistry.get(id);
                if (spell != null && spell.selectable()
                        && available.contains(id) && !selected.contains(id)
                        && selected.size() < 4) {
                    selected.add(id);
                }
            }
        }
    }

    @Override
    protected void init() {
        rebuild();
    }

    private void rebuild() {
        clearWidgets();
        int centerX = width / 2;
        int buttonWidth = Math.min(190, (width - 60 - 8) / 2);
        int buttonHeight = 22;
        int gap = 8;
        int gridWidth = buttonWidth * 2 + gap;
        int gridX = centerX - gridWidth / 2;
        gridY = 42;

        if (!available.isEmpty()) {
            int pages = pages();
            page = Math.max(0, Math.min(page, pages - 1));
            int start = page * PAGE_SIZE;
            for (int index = 0; index < PAGE_SIZE && start + index < available.size(); index++) {
                ResourceLocation spellId = available.get(start + index);
                Spell spell = SpellRegistry.get(spellId);
                if (spell == null) {
                    continue;
                }
                int column = index % 2;
                int row = index / 2;
                int x = gridX + column * (buttonWidth + gap);
                int y = gridY + row * (buttonHeight + 4);
                boolean selectable = spell.selectable();
                MenuTheme.MenuThemeButton button = new MenuTheme.MenuThemeButton(
                        x, y, buttonWidth, buttonHeight, spell.displayName(),
                        selectable
                                ? Component.literal(CombatHud.effectiveCost(spell) + " MP")
                                : Component.translatable(
                                        "menu.arcane_clash.learning.view_only"),
                        pressed -> toggle(spellId))
                        .selected(selected.contains(spellId));
                button.active = selectable;
                button.setTooltip(spellTooltip(spell));
                addRenderableWidget(button);
            }

            if (pages > 1) {
                pageY = gridY + 4 * (buttonHeight + 4) + 2;
                addRenderableWidget(new MenuTheme.MenuThemeButton(centerX - 58, pageY, 20, 16,
                        Component.literal("<"), null, button -> changePage(-1)));
                addRenderableWidget(new MenuTheme.MenuThemeButton(centerX + 38, pageY, 20, 16,
                        Component.literal(">"), null, button -> changePage(1)));
            } else {
                pageY = gridY + 4 * (buttonHeight + 4) + 2;
            }
        } else {
            pageY = gridY + 24;
        }

        addRenderableWidget(new MenuTheme.MenuThemeButton(centerX - 125, height - 24,
                120, 18, Component.translatable("menu.arcane_clash.learning.close"), null,
                button -> onClose()));
        MenuTheme.MenuThemeButton save = new MenuTheme.MenuThemeButton(centerX + 5,
                height - 24, 120, 18,
                Component.translatable("menu.arcane_clash.learning.save"), null,
                button -> save());
        long selectableCount = available.stream()
                .map(SpellRegistry::get)
                .filter(spell -> spell != null && spell.selectable())
                .count();
        int required = (int) Math.min(4L, selectableCount);
        save.active = required > 0 && selected.size() == required;
        addRenderableWidget(save);
    }

    private void toggle(ResourceLocation spellId) {
        Spell spell = SpellRegistry.get(spellId);
        if (spell == null || !spell.selectable()) {
            return;
        }
        if (selected.contains(spellId)) {
            selected.remove(spellId);
        } else if (selected.size() < 4) {
            selected.add(spellId);
        }
        rebuild();
    }

    private void save() {
        if (ClientPlayNetworking.canSend(SelectLoadoutPayload.TYPE)) {
            ClientPlayNetworking.send(new SelectLoadoutPayload(ModNetworking.encodeLoadout(selected)));
        }
        onClose();
    }

    private int pages() {
        return Math.max(1, (available.size() + PAGE_SIZE - 1) / PAGE_SIZE);
    }

    private void changePage(int delta) {
        int pages = pages();
        page = (page + delta + pages) % pages;
        rebuild();
    }

    private Tooltip spellTooltip(Spell spell) {
        MutableComponent text = Component.empty();
        text.append(Component.translatable("menu.arcane_clash.loadout.spell_info",
                Integer.toString(CombatHud.effectiveCost(spell)),
                String.format(Locale.ROOT, "%.1f", CombatHud.effectiveCooldownSeconds(spell))));
        String detailKey = spell.nameKey() + ".detail";
        if (I18n.exists(detailKey)) {
            text.append(Component.literal("\n\n"))
                    .append(Component.translatable(detailKey));
        }
        return Tooltip.create(text);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);

        int centerX = width / 2;
        Component subtitle = playerClass == null
                ? Component.translatable("menu.arcane_clash.no_class")
                : Component.translatable("menu.arcane_clash.learning.subtitle",
                        Integer.toString(round), playerClass.displayName());
        MenuTheme.drawTitle(graphics, font, title, subtitle, centerX, 10, appear());
        MenuTheme.drawCompactProfile(graphics, font, 8, 6,
                playerClass == null
                        ? Component.translatable("menu.arcane_clash.no_class")
                        : playerClass.displayName(), appear());

        if (available.isEmpty()) {
            graphics.drawCenteredString(font,
                    Component.translatable("menu.arcane_clash.learning.no_spells"),
                    centerX, gridY + 8, MenuTheme.MUTED);
        } else if (pages() > 1) {
            graphics.drawCenteredString(font,
                    Component.literal((page + 1) + " / " + pages()),
                    centerX, pageY + 4, MenuTheme.MUTED);
        }

        drawLockNotes(graphics, centerX);
        graphics.drawCenteredString(font, selectedSummary(), centerX, height - 44,
                MenuTheme.MUTED);
        graphics.drawCenteredString(font,
                Component.translatable("menu.arcane_clash.learning.hint"),
                centerX, height - 34, MenuTheme.DIM);
    }

    private void drawLockNotes(GuiGraphics graphics, int centerX) {
        if (playerClass == null) {
            return;
        }
        int y = pageY + 22;
        Faction faction = playerClass.faction();
        if (faction == Faction.DEATH_EATER) {
            drawSchoolStatus(graphics, centerX, y, true);
            y += 12;
            graphics.drawCenteredString(font,
                    Component.translatable("menu.arcane_clash.learning.ancient_never"),
                    centerX, y, MenuTheme.MUTED);
        } else if (faction == Faction.WIZARD) {
            graphics.drawCenteredString(font,
                    Component.translatable("menu.arcane_clash.learning.black_never"),
                    centerX, y, MenuTheme.MUTED);
            y += 12;
            drawSchoolStatus(graphics, centerX, y, false);
        } else if (faction == Faction.JUJUTSU) {
            Spell ultimate = playerClass.ultimate();
            if (ultimate != null) {
                graphics.drawCenteredString(font,
                        Component.translatable("menu.arcane_clash.learning.independent",
                                ultimate.displayName()), centerX, y, MenuTheme.GOLD);
            }
        }
    }

    /**
     * Draws the unlock status of black magic ({@code black == true}) or
     * ancient magic for the player's faction.
     */
    private void drawSchoolStatus(GuiGraphics graphics, int centerX, int y, boolean black) {
        List<ResourceLocation> pool = black
                ? SpellAccess.blackPool()
                : SpellAccess.ancientPool();
        int unlocked = 0;
        for (ResourceLocation id : pool) {
            if ((black ? SpellUnlockState.black() : SpellUnlockState.ancient()).contains(id)) {
                unlocked++;
            }
        }
        if (pool.isEmpty()) {
            graphics.drawCenteredString(font,
                    Component.translatable(black
                            ? "menu.arcane_clash.learning.black_empty"
                            : "menu.arcane_clash.learning.ancient_empty"),
                    centerX, y, MenuTheme.MUTED);
            return;
        }
        if (unlocked >= pool.size()) {
            return;
        }

        int unlockRound = black
                ? AdminSettingsState.blackUnlockRound()
                : AdminSettingsState.ancientUnlockRound();
        boolean randomized = black
                ? AdminSettingsState.blackRandom()
                : AdminSettingsState.ancientRandom();
        int interval = black
                ? AdminSettingsState.blackUnlockInterval()
                : AdminSettingsState.ancientUnlockInterval();
        String school = black ? "black" : "ancient";

        if (unlockRound <= 0) {
            graphics.drawCenteredString(font,
                    Component.translatable("menu.arcane_clash.learning." + school + "_disabled"),
                    centerX, y, MenuTheme.MUTED);
        } else if (round < unlockRound) {
            graphics.drawCenteredString(font,
                    Component.translatable("menu.arcane_clash.learning." + school + "_locked_round",
                            Integer.toString(unlockRound)),
                    centerX, y, MenuTheme.GOLD);
        } else if (randomized) {
            graphics.drawCenteredString(font,
                    Component.translatable("menu.arcane_clash.learning." + school + "_random",
                            Integer.toString(interval)),
                    centerX, y, MenuTheme.GOLD);
        }
    }

    private Component selectedSummary() {
        if (selected.isEmpty()) {
            return Component.translatable("menu.arcane_clash.loadout.selected",
                    Component.translatable("menu.arcane_clash.loadout.none"))
                    .withStyle(ChatFormatting.GRAY);
        }
        MutableComponent names = Component.empty();
        for (int index = 0; index < selected.size(); index++) {
            if (index > 0) {
                names.append(Component.literal(" / "));
            }
            Spell spell = SpellRegistry.get(selected.get(index));
            names.append(spell == null ? Component.literal("?") : spell.displayName());
        }
        return Component.translatable("menu.arcane_clash.loadout.selected", names)
                .withStyle(ChatFormatting.GRAY);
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
            minecraft.setScreen(null);
        }
    }

    private static PlayerClass resolveClass(String classId) {
        if (classId == null || classId.isEmpty()) {
            return null;
        }
        ResourceLocation id = ResourceLocation.tryParse(classId);
        return id == null ? null : ClassRegistry.get(id);
    }
}
