package com.arcaneclash.client;

import com.arcaneclash.classsystem.PlayerClass;
import com.arcaneclash.net.MenuStatePayload;
import com.arcaneclash.net.ModNetworking;
import com.arcaneclash.net.SelectLoadoutPayload;
import com.arcaneclash.spell.Spell;
import com.arcaneclash.spell.SpellAccess;
import com.arcaneclash.spell.SpellRegistry;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Edits the regular spell loadout from the class faction's shared pool.
 * The ultimate is fixed by the class and is not part of this list.
 */
public final class LoadoutScreen extends ArcaneMenuScreen {
    private static final int PAGE_SIZE = 8;

    private final Screen parent;
    private final PlayerClass playerClass;
    private final List<ResourceLocation> pool;
    private final List<ResourceLocation> selected = new ArrayList<>();

    private int page;

    public LoadoutScreen(Screen parent, MenuStatePayload state, PlayerClass playerClass) {
        super(Component.translatable("menu.arcane_clash.loadout.title", playerClass.displayName()));
        this.parent = parent;
        this.playerClass = playerClass;
        this.pool = SpellAccess.viewable(playerClass,
                        SpellUnlockState.black(), SpellUnlockState.ancient())
                .stream()
                .filter(id -> {
                    Spell spell = SpellRegistry.get(id);
                    return spell != null && spell.canUseClass(playerClass);
                })
                .toList();

        for (ResourceLocation id : ModNetworking.decodeLoadout(state.loadout())) {
            Spell spell = SpellRegistry.get(id);
            if (spell != null && spell.selectable()
                    && pool.contains(id) && !selected.contains(id) && selected.size() < 4) {
                selected.add(id);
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

        if (pool.isEmpty()) {
            addRenderableWidget(new MenuTheme.MenuThemeButton(centerX - 60, height - 24,
                    120, 18, Component.translatable("gui.back"), null, button -> onClose()));
            return;
        }

        int pages = Math.max(1, (pool.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        page = Math.max(0, Math.min(page, pages - 1));

        int buttonWidth = Math.min(190, (width - 60 - 8) / 2);
        int buttonHeight = 22;
        int gap = 8;
        int gridWidth = buttonWidth * 2 + gap;
        int gridX = centerX - gridWidth / 2;
        int gridY = 36;

        int start = page * PAGE_SIZE;
        for (int index = 0; index < PAGE_SIZE && start + index < pool.size(); index++) {
            ResourceLocation spellId = pool.get(start + index);
            Spell spell = SpellRegistry.get(spellId);
            if (spell == null) {
                continue;
            }
            int column = index % 2;
            int row = index / 2;
            int x = gridX + column * (buttonWidth + gap);
            int y = gridY + row * (buttonHeight + 4);
            boolean selectable = spell.selectable();
            MenuTheme.MenuThemeButton button = new MenuTheme.MenuThemeButton(x, y,
                    buttonWidth, buttonHeight, spellLabel(spell),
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
            int pageY = gridY + 4 * (buttonHeight + 4) + 2;
            addRenderableWidget(new MenuTheme.MenuThemeButton(centerX - 58, pageY, 20, 16,
                    Component.literal("<"), null, button -> changePage(-1)));
            addRenderableWidget(new MenuTheme.MenuThemeButton(centerX + 38, pageY, 20, 16,
                    Component.literal(">"), null, button -> changePage(1)));
        }

        addRenderableWidget(new MenuTheme.MenuThemeButton(centerX - 125, height - 24,
                120, 18, Component.translatable("gui.back"), null, button -> onClose()));
        addRenderableWidget(new MenuTheme.MenuThemeButton(centerX + 5, height - 24,
                120, 18, Component.translatable("menu.arcane_clash.loadout.save"), null,
                button -> save()));
    }

    private void changePage(int delta) {
        int pages = Math.max(1, (pool.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        page = (page + delta + pages) % pages;
        rebuild();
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
        if (minecraft != null) {
            minecraft.setScreen(parent);
        }
    }

    private Component spellLabel(Spell spell) {
        return spell.displayName();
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
        MenuTheme.drawTitle(graphics, font, title,
                Component.translatable("menu.arcane_clash.loadout.full"),
                centerX, 10, appear());
        MenuTheme.drawCompactProfile(graphics, font, 8, 6,
                playerClass.displayName(), appear());

        if (pool.isEmpty()) {
            graphics.drawCenteredString(font,
                    Component.translatable("menu.arcane_clash.loadout.empty"),
                    centerX, 60, MenuTheme.MUTED);
            return;
        }

        int pages = Math.max(1, (pool.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        if (pages > 1) {
            int pageY = 36 + 4 * (22 + 4) + 6;
            graphics.drawCenteredString(font,
                    Component.literal((page + 1) + " / " + pages),
                    centerX, pageY, MenuTheme.MUTED);
        }

        graphics.drawCenteredString(font, selectedSummary(), centerX, height - 44,
                MenuTheme.MUTED);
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
    public void onClose() {
        if (minecraft != null) {
            minecraft.setScreen(parent);
        }
    }
}
