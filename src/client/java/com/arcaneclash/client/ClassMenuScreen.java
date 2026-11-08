package com.arcaneclash.client;

import com.arcaneclash.classsystem.ClassRegistry;
import com.arcaneclash.classsystem.Passive;
import com.arcaneclash.classsystem.PlayerClass;
import com.arcaneclash.classsystem.Theme;
import com.arcaneclash.game.Faction;
import com.arcaneclash.game.GamePhase;
import com.arcaneclash.classsystem.House;
import com.arcaneclash.net.MenuStatePayload;
import com.arcaneclash.net.RequestMenuPayload;
import com.arcaneclash.net.SelectClassPayload;
import com.arcaneclash.spell.Spell;
import com.arcaneclash.spell.SpellPool;
import com.arcaneclash.spell.SpellPoolRegistry;
import com.arcaneclash.spell.SpellRegistry;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

/**
 * Class / team selection screen. Classes are grouped by theme and faction;
 * each faction's class list is paginated four at a time.
 */
public final class ClassMenuScreen extends ArcaneMenuScreen {
    private static final int PAGE_SIZE = 4;

    private MenuStatePayload state;
    private Theme theme = Theme.HOGWARTS;
    private Faction faction = Faction.WIZARD;
    private House selectedHouse;
    private int page;
    private int refreshTicks;
    private boolean selectionInitialized;

    private int cardX;
    private int cardTop;
    private int cardWidth;
    private int cardHeight;
    private int pageY;

    public ClassMenuScreen(MenuStatePayload state) {
        super(Component.translatable("menu.arcane_clash.title"));
        this.state = state;
    }

    @Override
    protected void init() {
        initSelection();
        rebuild();
    }

    private void initSelection() {
        if (selectionInitialized) {
            return;
        }
        selectionInitialized = true;
        PlayerClass selected = selectedClass();
        if (selected != null) {
            theme = selected.faction().theme();
            faction = selected.faction();
            if (faction == Faction.WIZARD && selected.house().isHouse()) {
                selectedHouse = selected.house();
            }
        }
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
        ensureValidSelection();
        rebuild();
    }

    private void ensureValidSelection() {
        if (faction.theme() != theme) {
            faction = firstFaction(theme);
            selectedHouse = null;
            page = 0;
        }
        if (faction != Faction.WIZARD) {
            selectedHouse = null;
        }
    }

    private void rebuild() {
        clearWidgets();
        layout();

        int centerX = width / 2;

        addRenderableWidget(new MenuTheme.MenuThemeButton(centerX - 155, 28, 150, 18,
                themeLabel(Theme.HOGWARTS), null, button -> switchTheme(Theme.HOGWARTS))
                .selected(theme == Theme.HOGWARTS));
        addRenderableWidget(new MenuTheme.MenuThemeButton(centerX + 5, 28, 150, 18,
                themeLabel(Theme.JUJUTSU), null, button -> switchTheme(Theme.JUJUTSU))
                .selected(theme == Theme.JUJUTSU));

        List<Faction> factions = factionsFor(theme);
        int tabWidth = Math.min(110, (width - 60 - 8 * (factions.size() - 1)) / factions.size());
        int tabsWidth = tabWidth * factions.size() + 8 * (factions.size() - 1);
        int tabX = centerX - tabsWidth / 2;
        for (Faction candidate : factions) {
            int x = tabX;
            addRenderableWidget(new MenuTheme.MenuThemeButton(x, 50, tabWidth, 16,
                    factionLabel(candidate), null, button -> switchFaction(candidate))
                    .selected(faction == candidate));
            tabX += tabWidth + 8;
        }

        PlayerClass selected = selectedClass();
        boolean houseList = faction == Faction.WIZARD && selectedHouse == null;

        if (houseList) {
            House[] houses = {House.GRYFFINDOR, House.SLYTHERIN,
                    House.RAVENCLAW, House.HUFFLEPUFF};
            for (int index = 0; index < houses.length; index++) {
                House house = houses[index];
                int column = index % 2;
                int row = index / 2;
                int x = cardX + column * (cardWidth + 8);
                int y = cardTop + row * (cardHeight + 6);
                int count = ClassRegistry.byHouse(Faction.WIZARD, house).size();
                MenuTheme.MenuThemeButton button = new MenuTheme.MenuThemeButton(
                        x, y, cardWidth, cardHeight, house.displayName(),
                        Component.translatable("menu.arcane_clash.house.class_count",
                                Integer.toString(count)),
                        pressed -> {
                            selectedHouse = house;
                            page = 0;
                            rebuild();
                        });
                addRenderableWidget(button);
            }
        } else {
            List<PlayerClass> classes = currentClasses();
            int pages = Math.max(1, (classes.size() + PAGE_SIZE - 1) / PAGE_SIZE);
            page = Math.max(0, Math.min(page, pages - 1));

            int start = page * PAGE_SIZE;
            for (int index = 0; index < PAGE_SIZE && start + index < classes.size(); index++) {
                PlayerClass playerClass = classes.get(start + index);
                int column = index % 2;
                int row = index / 2;
                int x = cardX + column * (cardWidth + 8);
                int y = cardTop + row * (cardHeight + 6);
                Component subtitle = playerClass.ultimate() == null
                        ? null
                        : playerClass.ultimate().displayName();
                MenuTheme.MenuThemeButton button = new MenuTheme.MenuThemeButton(x, y,
                        cardWidth, cardHeight, classLabel(playerClass), subtitle,
                        pressed -> selectClass(playerClass))
                        .selected(selected != null && selected.id().equals(playerClass.id()));
                button.setTooltip(classTooltip(playerClass));
                addRenderableWidget(button);
            }

            if (selectedHouse != null) {
                addRenderableWidget(new MenuTheme.MenuThemeButton(
                        centerX - 58, pageY, 116, 16,
                        Component.translatable("menu.arcane_clash.house.back"), null,
                        button -> {
                            selectedHouse = null;
                            page = 0;
                            rebuild();
                        }));
            }
            if (pages > 1) {
                int controlY = selectedHouse != null ? pageY + 20 : pageY;
                addRenderableWidget(new MenuTheme.MenuThemeButton(centerX - 58, controlY, 20, 16,
                        Component.literal("<"), null, button -> changePage(-1)));
                addRenderableWidget(new MenuTheme.MenuThemeButton(centerX + 38, controlY, 20, 16,
                        Component.literal(">"), null, button -> changePage(1)));
            }
        }

        boolean canEditLoadout = selected != null
                && (state.phase() == GamePhase.WAITING
                || state.phase() == GamePhase.COUNTDOWN
                || state.phase() == GamePhase.CLOSED)
                && hasSpellPool(selected);
        MenuTheme.MenuThemeButton configure = new MenuTheme.MenuThemeButton(centerX - 125,
                height - 24, 120, 18,
                Component.translatable("menu.arcane_clash.class.configure"), null,
                button -> openLoadout());
        configure.active = canEditLoadout;
        addRenderableWidget(configure);
        addRenderableWidget(new MenuTheme.MenuThemeButton(centerX + 5, height - 24, 120, 18,
                Component.translatable("gui.done"), null, button -> onClose()));
    }

    private void layout() {
        int gap = 8;
        cardWidth = Math.min(210, (width - 40 - gap) / 2);
        cardX = (width - (cardWidth * 2 + gap)) / 2;
        cardHeight = height < 280 ? 34 : 40;
        cardTop = height < 280 ? 72 : 76;
        pageY = cardTop + cardHeight * 2 + 6 + 1;
    }

    private List<PlayerClass> currentClasses() {
        if (faction == Faction.WIZARD && selectedHouse != null) {
            return ClassRegistry.byHouse(faction, selectedHouse);
        }
        return ClassRegistry.byFaction(faction);
    }

    private void changePage(int delta) {
        List<PlayerClass> classes = currentClasses();
        int pages = Math.max(1, (classes.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        page = (page + delta + pages) % pages;
        rebuild();
    }

    private void switchTheme(Theme newTheme) {
        theme = newTheme;
        faction = firstFaction(newTheme);
        selectedHouse = null;
        page = 0;
        rebuild();
    }

    private void switchFaction(Faction newFaction) {
        faction = newFaction;
        selectedHouse = null;
        page = 0;
        rebuild();
    }

    private static Faction firstFaction(Theme theme) {
        return theme == Theme.JUJUTSU ? Faction.JUJUTSU : Faction.WIZARD;
    }

    private static List<Faction> factionsFor(Theme theme) {
        if (theme == Theme.JUJUTSU) {
            return List.of(Faction.JUJUTSU);
        }
        return List.of(Faction.WIZARD, Faction.DEATH_EATER, Faction.MUGGLE);
    }

    private void openLoadout() {
        PlayerClass selected = selectedClass();
        if (minecraft == null || selected == null || !hasSpellPool(selected)) {
            return;
        }
        minecraft.setScreen(new LoadoutScreen(this, state, selected));
    }

    private static boolean hasSpellPool(PlayerClass playerClass) {
        SpellPool pool = SpellPoolRegistry.get(playerClass.faction());
        return pool != null && !pool.isEmpty();
    }

    private void selectClass(PlayerClass playerClass) {
        if (ClientPlayNetworking.canSend(SelectClassPayload.TYPE)) {
            ClientPlayNetworking.send(new SelectClassPayload(playerClass.id().toString()));
        }
    }

    private PlayerClass selectedClass() {
        if (state.classId().isEmpty()) {
            return null;
        }
        ResourceLocation id = ResourceLocation.tryParse(state.classId());
        return id == null ? null : ClassRegistry.get(id);
    }

    private Component themeLabel(Theme candidate) {
        return candidate.displayName();
    }

    private Component factionLabel(Faction candidate) {
        int count = ClassRegistry.byFaction(candidate).size();
        MutableComponent label = Component.empty();
        label.append(candidate.displayName());
        label.append(Component.literal(" (" + count + ")").withStyle(ChatFormatting.GRAY));
        return label;
    }

    private Component classLabel(PlayerClass playerClass) {
        return playerClass.displayName();
    }

    private Tooltip classTooltip(PlayerClass playerClass) {
        MutableComponent text = Component.empty();
        text.append(playerClass.description()).append(Component.literal("\n"));
        text.append(Component.translatable("menu.arcane_clash.class.faction",
                playerClass.faction().displayName())).append(Component.literal("\n"));

        Passive passive = playerClass.passive();
        if (passive != null) {
            text.append(Component.translatable("menu.arcane_clash.class.passive",
                    passive.displayName())).append(Component.literal("\n"));
            text.append(passive.description()).append(Component.literal("\n"));
        }
        Spell ultimate = playerClass.ultimate();
        if (ultimate != null) {
            text.append(Component.translatable("menu.arcane_clash.class.ultimate",
                            ultimate.displayName(),
                            String.format(java.util.Locale.ROOT, "%.1f", ultimate.channelTicks() / 20.0)))
                    .append(Component.literal("\n"));
            String detailKey = ultimate.nameKey() + ".detail";
            if (I18n.exists(detailKey)) {
                text.append(Component.translatable(detailKey))
                        .append(Component.literal("\n"));
            }
        }
        text.append(Component.translatable("menu.arcane_clash.class.resource",
                Integer.toString(playerClass.maxResource()))).append(Component.literal("\n"));
        text.append(Component.translatable("menu.arcane_clash.class.default_loadout",
                loadoutNames(playerClass.defaultLoadout())));
        return Tooltip.create(text);
    }

    private static Component loadoutNames(List<ResourceLocation> loadout) {
        MutableComponent text = Component.empty();
        for (int index = 0; index < loadout.size(); index++) {
            Spell spell = SpellRegistry.get(loadout.get(index));
            if (spell == null) {
                continue;
            }
            if (index > 0) {
                text.append(Component.literal(" / "));
            }
            text.append(spell.displayName());
        }
        return text;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);

        int centerX = width / 2;
        Component subtitle = Component.translatable("menu.arcane_clash.phase",
                Component.translatable(state.phase().hudKey()));
        if (selectedHouse != null) {
            subtitle = subtitle.copy().append(" · ").append(selectedHouse.displayName());
        }
        MenuTheme.drawTitle(graphics, font, title, subtitle, centerX, 6, appear());
        PlayerClass selected = selectedClass();
        MenuTheme.drawCompactProfile(graphics, font, 8, 6,
                selected == null
                        ? Component.translatable("menu.arcane_clash.no_class")
                        : selected.displayName(),
                appear());

        boolean houseList = faction == Faction.WIZARD && selectedHouse == null;
        if (houseList) {
            graphics.drawCenteredString(font,
                    Component.translatable("menu.arcane_clash.house.hint"),
                    centerX, pageY, MenuTheme.MUTED);
        } else {
            List<PlayerClass> classes = currentClasses();
            if (classes.isEmpty()) {
                graphics.drawCenteredString(font,
                        Component.translatable(selectedHouse != null
                                ? "menu.arcane_clash.house.empty"
                                : "menu.arcane_clash.faction_empty"),
                        centerX, cardTop + 30, MenuTheme.MUTED);
            } else {
                int pages = Math.max(1, (classes.size() + PAGE_SIZE - 1) / PAGE_SIZE);
                if (pages > 1) {
                    int controlY = selectedHouse != null ? pageY + 20 : pageY;
                    graphics.drawCenteredString(font,
                            Component.literal((page + 1) + " / " + pages),
                            centerX, controlY + 4, MenuTheme.MUTED);
                }
            }
        }

        graphics.drawCenteredString(font, selectedSummary(), centerX, height - 42,
                MenuTheme.MUTED);
        graphics.drawCenteredString(font,
                Component.translatable("menu.arcane_clash.hint"),
                centerX, height - 33, MenuTheme.DIM);
    }

    private Component selectedSummary() {
        PlayerClass selected = selectedClass();
        if (selected == null) {
            return Component.translatable("menu.arcane_clash.none").withStyle(ChatFormatting.GRAY);
        }
        return Component.translatable("menu.arcane_clash.class.selected_summary",
                        selected.displayName(), selected.faction().displayName())
                .withStyle(ChatFormatting.GRAY);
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
}
