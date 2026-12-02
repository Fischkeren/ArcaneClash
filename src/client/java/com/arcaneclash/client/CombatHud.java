package com.arcaneclash.client;

import com.arcaneclash.ArcaneClash;
import com.arcaneclash.classsystem.ClassRegistry;
import com.arcaneclash.classsystem.PlayerClass;
import com.arcaneclash.game.CombatTuning;
import com.arcaneclash.game.Faction;
import com.arcaneclash.game.GamePhase;
import com.arcaneclash.game.ResourceKind;
import com.arcaneclash.game.ShieldColor;
import com.arcaneclash.net.CombatSyncPayload;
import com.arcaneclash.net.ModNetworking;
import com.arcaneclash.spell.Spell;
import com.arcaneclash.spell.SpellRegistry;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Combat HUD.
 *
 * <p>The vanilla experience bar slot is reused for the resource bar: mana is
 * purple, cursed energy is orange. The vanilla level number is replaced by the
 * current resource amount. Above the bar, one large tilted square (like the
 * Spring Festival "福" diamond) contains four smaller tilted skill diamonds
 * split from its centre towards four vertices. A central diamond slightly
 * overlaps all four and is the source of the white glow.</p>
 */
public final class CombatHud {
    private static final long STALE_AFTER_MS = 2000L;

    private static final int BAR_WIDTH = 182;
    private static final int BAR_HEIGHT = 6;
    private static final int SLOT_RADIUS = 12;
    private static final int SLOT_OFFSET = 23;
    private static final int CENTER_RADIUS = 14;
    private static final int DIAMOND_ABOVE_BAR = 86;
    private static final int DIAMOND_RADIUS = 42;
    /** Keeps the left-hand skill name/keys from running off small GUIs. */
    private static final int SKILL_MIN_CENTER_X = 116;

    private static final int MANA_PURPLE = 0xFF9B5CF6;
    private static final int CURSED_ORANGE = 0xFFFF8A3C;

    private static final int SPELL_ICON_SIZE = 18;
    private static final Set<String> SPELL_ICON_IDS = Set.of(
            "incendio", "expelliarmus", "protego", "stupefy",
            "apparition", "lumos", "nox", "leviosa", "alohomora",
            "finite_incantatem", "avada_kedavra", "crucio", "imperio",
            "sectumsempra", "dark_mark", "bombarda", "hermione_barrier"
    );

    private static final int PANEL = 0xE6111B1D;
    private static final int PANEL_EMPTY = 0x99101819;
    private static final int BORDER = 0xFF3D5558;
    private static final int BORDER_EMPTY = 0x663D5558;
    private static final int GOLD = 0xFFD8B45A;
    private static final int GLYPH = 0xFFF1E6C8;
    private static final int DIM = 0xFF5E6C6E;

    private static final long KEY_PRESS_ANIM_MS = 170L;
    private static final int KEY_PRESS_BOUNCE = 4;

    private static CombatSyncPayload state;
    private static long lastUpdateMillis;
    private static long lastUpdateGameTime = -1L;
    /** Per-slot press timestamps; 0 means the key has not been pressed yet. */
    private static final long[] keyPressStart = new long[4];

    private CombatHud() {
    }

    /** Starts (or restarts) the key-box bounce for a skill slot. */
    public static void onSpellKeyPressed(int slot) {
        if (slot >= 0 && slot < keyPressStart.length) {
            keyPressStart[slot] = System.currentTimeMillis();
        }
    }

    public static void update(CombatSyncPayload payload) {
        state = payload;
        lastUpdateMillis = System.currentTimeMillis();
        Minecraft client = Minecraft.getInstance();
        lastUpdateGameTime = client.level == null ? -1L : client.level.getGameTime();
    }

    /** Latest non-stale snapshot, or null when the server stopped syncing. */
    public static CombatSyncPayload current() {
        CombatSyncPayload current = state;
        if (current == null) {
            return null;
        }
        if (System.currentTimeMillis() - lastUpdateMillis > STALE_AFTER_MS) {
            state = null;
            return null;
        }
        return current;
    }

    /** Cost multiplier in percent (200 during Hermione's mana drought). */
    public static int costMultiplierPercent() {
        CombatSyncPayload current = current();
        return current == null || current.costMultiplier() <= 0
                ? 100 : current.costMultiplier();
    }

    /** Passive cooldown multiplier in percent (85 for Hermione). */
    public static int cooldownMultiplierPercent() {
        CombatSyncPayload current = current();
        return current == null || current.cooldownMultiplier() <= 0
                ? 100 : current.cooldownMultiplier();
    }

    /** Remaining mana drought ticks, 0 when not in drought. */
    public static int droughtRemainingTicks() {
        CombatSyncPayload current = current();
        return current == null ? 0 : current.droughtRemaining();
    }

    /** Displayed resource cost after the server-side multipliers. */
    public static int effectiveCost(Spell spell) {
        if (spell == null) {
            return 0;
        }
        return (int) Math.ceil(spell.manaCost() * costMultiplierPercent() / 100.0);
    }

    /** Displayed cooldown seconds after the passive (ultimates are unchanged). */
    public static double effectiveCooldownSeconds(Spell spell) {
        if (spell == null) {
            return 0.0;
        }
        double base = spell.cooldownTicks() / 20.0;
        return spell.isUltimate() ? base : base * cooldownMultiplierPercent() / 100.0;
    }

    /**
     * The combat HUD is always shown during a match. Before the match it is
     * shown when the admin allows the lobby HUD or pre-match spell casting.
     */
    private static boolean shouldDisplay(CombatSyncPayload current) {
        if (!current.alive()) {
            return false;
        }
        GamePhase phase = current.phase();
        if (phase == GamePhase.COUNTDOWN
                || phase == GamePhase.RUNNING
                || phase == GamePhase.ROUND_END) {
            return true;
        }
        if (phase == GamePhase.CLOSED || phase == GamePhase.WAITING) {
            return AdminSettingsState.showCombatHudBeforeStart()
                    || AdminSettingsState.allowSkillsBeforeStart();
        }
        return false;
    }

    /** True while the custom HUD owns the bottom of the screen. */
    public static boolean replacesVanillaHud() {
        CombatSyncPayload current = current();
        if (current == null || !shouldDisplay(current)) {
            return false;
        }
        Minecraft client = Minecraft.getInstance();
        return client.player != null && !client.options.hideGui;
    }

    public static void render(GuiGraphics graphics) {
        CombatSyncPayload current = current();
        if (current == null || !shouldDisplay(current)) {
            return;
        }

        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.options.hideGui || client.screen != null) {
            return;
        }

        PlayerClass playerClass = resolveClass(current.classId());
        List<ResourceLocation> loadout = ModNetworking.decodeLoadout(current.loadout());
        ResourceKind resource = playerClass == null
                ? ResourceKind.NONE
                : playerClass.faction().resource();

        if (playerClass != null) {
            drawPlayerStatus(graphics, client, current, playerClass);
        }

        int centerX = graphics.guiWidth() / 2;
        // Same row as the vanilla experience bar (guiHeight - 32 + 3).
        int barY = graphics.guiHeight() - 29;
        int diamondY = barY - DIAMOND_ABOVE_BAR;

        // The skill cube sits to the left of the hotbar instead of above its
        // centre. Keep a little room for the off-hand slot when it is drawn
        // on the left side of the hotbar.
        int hotbarLeft = graphics.guiWidth() / 2 - 91;
        int offhandGap = 6;
        if (client.player != null
                && !client.player.getOffhandItem().isEmpty()
                && client.player.getMainArm().getOpposite()
                == net.minecraft.world.entity.HumanoidArm.LEFT) {
            offhandGap = 30;
        }
        int skillCenterX = Math.max(SKILL_MIN_CENTER_X,
                hotbarLeft - offhandGap - DIAMOND_RADIUS - 6);

        drawSkillCube(graphics, client, current, playerClass, loadout, skillCenterX, diamondY);

        boolean channeling = current.channelTotal() > 0 && current.channelRemaining() > 0;
        boolean hasResource = resource.hasResource() && current.maxMana() > 0;
        if (channeling) {
            drawChannelBar(graphics, client, current, centerX, barY);
        } else if (hasResource) {
            drawResourceBar(graphics, client, current, resource, centerX, barY);
        }
    }

    /**
     * Top-left player status card: circular side portrait, class name, and
     * shield / health / hunger bars.
     */
    private static void drawPlayerStatus(GuiGraphics graphics, Minecraft client,
                                         CombatSyncPayload current, PlayerClass playerClass) {
        if (client.player == null) {
            return;
        }

        int centerX = 36;
        int centerY = 36;
        fillCircle(graphics, centerX, centerY, 24, 0xCC0B1415);

        // Flat, front-facing 2D player head inside the circular frame.
        PlayerFaceRenderer.draw(graphics, client.player.getSkin(),
                centerX - 16, centerY - 16, 32);
        fillRing(graphics, centerX, centerY, 16, 22, 0xE6121D1F);
        fillRing(graphics, centerX, centerY, 22, 24, GOLD);

        int barX = 68;
        int barW = 140;
        graphics.fill(barX - 6, 6, barX + barW + 6, 54, 0x990B1415);
        graphics.fill(barX - 6, 6, barX + barW + 6, 7, GOLD);
        graphics.drawCenteredString(client.font, playerClass.displayName(),
                barX + barW / 2, 12, 0xFFFFFFFF);

        float shield = Mth.clamp((float) current.shield()
                / (float) CombatTuning.SHIELD_CAPACITY, 0.0F, 1.0F);
        float resilience = Mth.clamp((float) current.resilience()
                / (float) CombatTuning.BASE_RESILIENCE, 0.0F, 1.0F);
        float health = Mth.clamp(client.player.getHealth()
                / client.player.getMaxHealth(), 0.0F, 1.0F);
        float absorption = Mth.clamp(client.player.getAbsorptionAmount()
                / client.player.getMaxHealth(), 0.0F, 1.0F);
        float food = Mth.clamp(client.player.getFoodData().getFoodLevel() / 20.0F,
                0.0F, 1.0F);
        int shieldColor = current.shieldColor() == ShieldColor.RED.ordinal()
                ? 0xFFE04A4A : 0xFFD8B45A;

        drawStatusBar(graphics, barX, 30, barW, 3, shield, shieldColor);
        drawStatusBar(graphics, barX, 37, barW, 6, health, 0xFFE04A4A);
        if (absorption > 0.0F) {
            drawBarOverlay(graphics, barX, 35, barW, 2, absorption, 0xFFF2C94C);
        }
        drawStatusBar(graphics, barX, 44, barW, 2, resilience, 0xFF8FA3A5);
        drawStatusBar(graphics, barX, 48, barW, 3, food, 0xFFD8A24A);
    }

    /** Draws a value over an existing bar without repainting the frame. */
    private static void drawBarOverlay(GuiGraphics graphics, int x, int y,
                                       int width, int height, float ratio, int color) {
        int filled = (int) (width * Mth.clamp(ratio, 0.0F, 1.0F));
        if (filled <= 0) {
            return;
        }
        graphics.fill(x, y, x + filled, y + height, color);
        graphics.fill(x, y, x + filled, y + 1, 0x55FFFFFF);
    }

    private static void drawStatusBar(GuiGraphics graphics, int x, int y,
                                      int width, int height, float ratio, int color) {
        graphics.fill(x - 1, y - 1, x + width + 1, y + height + 1, 0xFF0A1011);
        graphics.fill(x, y, x + width, y + height, 0xFF1A2224);
        int filled = (int) (width * Mth.clamp(ratio, 0.0F, 1.0F));
        if (filled <= 0) {
            return;
        }
        graphics.fill(x, y, x + filled, y + height, color);
        graphics.fill(x, y, x + filled, y + 1, 0x55FFFFFF);
    }

    private static void fillCircle(GuiGraphics graphics, int centerX, int centerY,
                                   int radius, int color) {
        for (int dy = -radius; dy <= radius; dy++) {
            int half = (int) Math.sqrt((double) (radius * radius - dy * dy));
            graphics.fill(centerX - half, centerY + dy,
                    centerX + half + 1, centerY + dy + 1, color);
        }
    }

    private static void fillRing(GuiGraphics graphics, int centerX, int centerY,
                                 int innerRadius, int outerRadius, int color) {
        for (int dy = -outerRadius; dy <= outerRadius; dy++) {
            int outerHalf = (int) Math.sqrt((double)
                    (outerRadius * outerRadius - dy * dy));
            int innerHalf = Math.abs(dy) < innerRadius
                    ? (int) Math.sqrt((double) (innerRadius * innerRadius - dy * dy))
                    : 0;
            if (outerHalf <= innerHalf) {
                continue;
            }
            graphics.fill(centerX - outerHalf, centerY + dy,
                    centerX - innerHalf, centerY + dy + 1, color);
            graphics.fill(centerX + innerHalf, centerY + dy,
                    centerX + outerHalf + 1, centerY + dy + 1, color);
        }
    }

    private static void drawSkillCube(GuiGraphics graphics, Minecraft client,
                                      CombatSyncPayload current, PlayerClass playerClass,
                                      List<ResourceLocation> loadout, int centerX, int centerY) {
        int topY = centerY - SLOT_OFFSET;
        int bottomY = centerY + SLOT_OFFSET;
        int leftX = centerX - SLOT_OFFSET;
        int rightX = centerX + SLOT_OFFSET;

        // One large tilted square (like the Spring Festival "福" diamond)
        // with four smaller diamonds split towards its four vertices.
        drawDiamondPanel(graphics, centerX, centerY, DIAMOND_RADIUS);

        drawSkillSlot(graphics, client, spellAt(playerClass, loadout, 0), current.cooldown(0),
                centerX, topY);
        drawSkillSlot(graphics, client, spellAt(playerClass, loadout, 1), current.cooldown(1),
                leftX, centerY);
        drawSkillSlot(graphics, client, spellAt(playerClass, loadout, 2), current.cooldown(2),
                rightX, centerY);
        drawSkillSlot(graphics, client, spellAt(playerClass, loadout, 3), current.cooldown(3),
                centerX, bottomY);

        CenterTheme centerTheme = centerTheme(playerClass);
        drawCenterDiamond(graphics, centerX, centerY, centerTheme);
        // Glow on top of the central diamond so it actually reads as glowing.
        drawGlow(graphics, centerX, centerY, 20, centerTheme.glowColor());

        // The central diamond is the class ultimate: icon plus the same
        // grey-wipe cooldown used by the four regular skill slots.
        Spell ultimate = playerClass == null ? null : playerClass.ultimate();
        if (ultimate != null) {
            fillDiamond(graphics, centerX, centerY, CENTER_RADIUS - 3, 0x8A0B1415);
            drawSpellIcon(graphics, client, ultimate, centerX, centerY);
            drawCooldownOverlay(graphics, client, centerX, centerY, CENTER_RADIUS,
                    current.cooldown(4), ultimate.cooldownTicks(), 0.72F);
        }

        drawSkillName(graphics, client, spellAt(playerClass, loadout, 0),
                centerX, centerY - DIAMOND_RADIUS - 29, 0, 0);
        drawSkillName(graphics, client, spellAt(playerClass, loadout, 1),
                centerX - DIAMOND_RADIUS - 6, centerY - 4, 1, 1);
        drawSkillName(graphics, client, spellAt(playerClass, loadout, 2),
                centerX + DIAMOND_RADIUS + 6, centerY - 4, 2, 2);
        drawSkillName(graphics, client, spellAt(playerClass, loadout, 3),
                centerX, centerY + DIAMOND_RADIUS + 21, 3, 3);
    }

    private static void drawSkillSlot(GuiGraphics graphics, Minecraft client, Spell spell,
                                      int cooldown, int centerX, int centerY) {
        boolean exists = spell != null;
        int border = exists ? 0xFFB99A52 : BORDER_EMPTY;
        int background = exists ? PANEL : PANEL_EMPTY;

        fillDiamond(graphics, centerX, centerY, SLOT_RADIUS + 1, border);
        fillDiamond(graphics, centerX, centerY, SLOT_RADIUS, background);

        if (!exists) {
            drawGlyph(graphics, client.font, "-", centerX, centerY - 2, 1.3F, DIM);
            return;
        }

        drawSpellIcon(graphics, client, spell, centerX, centerY);
        drawCooldownOverlay(graphics, client, centerX, centerY, SLOT_RADIUS,
                cooldown, spell.cooldownTicks(), 0.8F);
    }

    /** Shared spell icon / first-character fallback. */
    private static void drawSpellIcon(GuiGraphics graphics, Minecraft client, Spell spell,
                                      int centerX, int centerY) {
        ResourceLocation icon = spellIcon(spell);
        if (icon != null) {
            int half = SPELL_ICON_SIZE / 2;
            // GuiGraphics.blit() does not force blending; without it the
            // transparent texture background is drawn as an opaque black box.
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            graphics.blit(icon, centerX - half, centerY - half,
                    SPELL_ICON_SIZE, SPELL_ICON_SIZE,
                    0, 0, 128, 128, 128, 128);
        } else {
            String name = spell.displayName().getString();
            String glyph = name.isEmpty() ? "?" : name.substring(0, 1);
            drawGlyph(graphics, client.font, glyph, centerX, centerY - 2, 1.3F, GLYPH);
        }
    }

    /**
     * Grey cooldown wipe + remaining-time readout, shared by the four skill
     * diamonds and the central ultimate diamond.
     */
    private static void drawCooldownOverlay(GuiGraphics graphics, Minecraft client,
                                            int centerX, int centerY, int radius,
                                            int cooldown, int totalTicks,
                                            float textScale) {
        if (cooldown <= 0) {
            return;
        }
        // Extrapolate between server syncs so the number refreshes every
        // 0.1s instead of every 0.5s network tick. Game time is preferred
        // because the server cooldowns are measured in game ticks.
        double elapsedTicks;
        if (lastUpdateGameTime >= 0L && client.level != null) {
            elapsedTicks = Math.max(0L,
                    client.level.getGameTime() - lastUpdateGameTime);
        } else {
            elapsedTicks = Math.max(0.0,
                    (System.currentTimeMillis() - lastUpdateMillis) / 50.0);
        }
        double remainingTicks = Math.max(0.0, cooldown - elapsedTicks);
        if (remainingTicks <= 0.0) {
            return;
        }
        int total = Math.max(1, totalTicks);
        double remaining = Mth.clamp(remainingTicks / total, 0.0, 1.0);

        // Grey cover over the part still on cooldown. As time passes its
        // upper edge travels downwards, revealing the icon from the top;
        // when it reaches the bottom the spell is ready again.
        int fromDy = (int) (-radius + 2.0 * radius * (1.0 - remaining));
        fillDiamondRows(graphics, centerX, centerY, radius,
                fromDy, radius, 0xC85B6367);

        String text = String.format(Locale.ROOT, "%.1f", remainingTicks / 20.0) + "s";
        drawScaledCentered(graphics, client.font, text,
                centerX, centerY - 3, textScale, 0xFFFFFFFF);
    }

    private static void drawScaledCentered(GuiGraphics graphics, Font font, String text,
                                           float centerX, float centerY, float scale,
                                           int color) {
        graphics.pose().pushPose();
        graphics.pose().translate(centerX, centerY, 0.0F);
        graphics.pose().scale(scale, scale, 1.0F);
        graphics.drawCenteredString(font, text, 0, 0, color);
        graphics.pose().popPose();
    }

    /** Centre diamond coloured by the selected faction / house. */
    private static void drawCenterDiamond(GuiGraphics graphics, int centerX, int centerY,
                                          CenterTheme theme) {
        fillDiamond(graphics, centerX, centerY, CENTER_RADIUS, theme.fillColor());
        strokeDiamond(graphics, centerX, centerY, CENTER_RADIUS, theme.borderColor());
        strokeDiamond(graphics, centerX, centerY, CENTER_RADIUS - 3,
                MenuTheme.withAlpha(theme.borderColor(), 0.4F));
    }

    private static CenterTheme centerTheme(PlayerClass playerClass) {
        if (playerClass == null) {
            return new CenterTheme(0xAA0B1415, 0xFFD8B45A, 0xFFFFFFFF);
        }
        Faction faction = playerClass.faction();
        if (faction == Faction.DEATH_EATER) {
            // Every Death Eater: dark red.
            return new CenterTheme(0xCC3A0808, 0xFFB03030, 0xFF8B1A1A);
        }
        if (faction == Faction.MUGGLE) {
            // Muggle: black.
            return new CenterTheme(0xCC000000, 0xFF3A3A3A, 0xFF000000);
        }
        if (faction == Faction.WIZARD) {
            return switch (playerClass.house()) {
                case GRYFFINDOR ->
                        new CenterTheme(0xCC5A2A08, 0xFFFFA04A, 0xFFFF8A3C);
                case SLYTHERIN ->
                        new CenterTheme(0xCC0B2E1A, 0xFF2E8B57, 0xFF1E6B3A);
                case RAVENCLAW ->
                        new CenterTheme(0xCC0E3A52, 0xFF8AD8FF, 0xFF5BC0EB);
                case HUFFLEPUFF ->
                        new CenterTheme(0xCC5A4A0E, 0xFFFFE066, 0xFFE8C84A);
                default ->
                        new CenterTheme(0xAA0B1415, 0xFFD8B45A, 0xFFFFFFFF);
            };
        }
        // Jujutsu / future factions: cursed-energy orange fallback.
        return new CenterTheme(0xCC3A1A08, 0xFFFF8A3C, 0xFFFF8A3C);
    }

    private record CenterTheme(int fillColor, int borderColor, int glowColor) {
    }

    private static void drawSkillName(GuiGraphics graphics, Minecraft client, Spell spell,
                                      int anchorX, int anchorY, int side, int slot) {
        if (spell == null) {
            return;
        }
        String name = spell.displayName().getString();
        String key = keyLabel(slot);
        int nameWidth = client.font.width(name);
        int keyWidth = Math.max(20, client.font.width(key) + 8);
        int keyHeight = 13;

        switch (side) {
            case 0 -> { // top: name, key box below it
                drawNamePlate(graphics, client.font, name,
                        anchorX - nameWidth / 2, anchorY);
                drawKeyBox(graphics, client.font, key,
                        anchorX - keyWidth / 2, anchorY + 12, keyWidth, keyHeight, slot);
            }
            case 1 -> { // left: [name] [key]
                int keyX = anchorX - keyWidth;
                drawNamePlate(graphics, client.font, name,
                        keyX - 4 - nameWidth, anchorY);
                drawKeyBox(graphics, client.font, key,
                        keyX, anchorY - 2, keyWidth, keyHeight, slot);
            }
            case 2 -> { // right: [key] [name]
                drawNamePlate(graphics, client.font, name,
                        anchorX + keyWidth + 4, anchorY);
                drawKeyBox(graphics, client.font, key,
                        anchorX, anchorY - 2, keyWidth, keyHeight, slot);
            }
            default -> { // bottom: key box above the name
                drawKeyBox(graphics, client.font, key,
                        anchorX - keyWidth / 2, anchorY - keyHeight - 2,
                        keyWidth, keyHeight, slot);
                drawNamePlate(graphics, client.font, name,
                        anchorX - nameWidth / 2, anchorY);
            }
        }
    }

    private static String keyLabel(int slot) {
        KeyMapping mapping = ArcaneClashClient.spellKey(slot);
        return mapping == null ? "?" : mapping.getTranslatedKeyMessage().getString();
    }

    private static void drawNamePlate(GuiGraphics graphics, Font font,
                                      String name, int x, int y) {
        int width = font.width(name);
        graphics.fill(x - 2, y - 1, x + width + 2, y + 9, 0x990B1415);
        graphics.drawString(font, name, x, y, 0xFFF1F1F1, true);
    }

    private static void drawKeyBox(GuiGraphics graphics, Font font, String key,
                                   int x, int y, int width, int height, int slot) {
        int drawY = y;
        float pulse = 0.0F;
        if (slot >= 0 && slot < keyPressStart.length) {
            long start = keyPressStart[slot];
            long elapsed = System.currentTimeMillis() - start;
            if (start > 0L && elapsed >= 0L && elapsed < KEY_PRESS_ANIM_MS) {
                float progress = elapsed / (float) KEY_PRESS_ANIM_MS;
                pulse = (float) Math.sin(progress * Math.PI);
                drawY -= Math.round(pulse * KEY_PRESS_BOUNCE);
            }
        }

        int border = pulse > 0.0F
                ? MenuTheme.blend(0xFFB99A52, 0xFFFFFFFF, pulse)
                : 0xFFB99A52;
        int background = pulse > 0.0F
                ? MenuTheme.blend(0xCC0B1415, 0xFFFFF4CC, pulse * 0.55F)
                : 0xCC0B1415;
        int textColor = pulse > 0.0F
                ? MenuTheme.blend(0xFFFFE6A8, 0xFFFFFFFF, pulse)
                : 0xFFFFE6A8;

        graphics.fill(x - 1, drawY - 1, x + width + 1, drawY + height + 1, border);
        graphics.fill(x, drawY, x + width, drawY + height, background);
        graphics.fill(x, drawY, x + width, drawY + 1,
                pulse > 0.0F ? border : GOLD);
        graphics.drawCenteredString(font, key, x + width / 2,
                drawY + (height - 8) / 2, textColor);
    }

    private static void drawDiamondPanel(GuiGraphics graphics, int centerX, int centerY,
                                         int radius) {
        // Translucent teal body so the aim area stays visible in front of it.
        fillDiamond(graphics, centerX, centerY, radius, 0x99121D1F);
        // Solid gold border plus a thin inner accent ring.
        strokeDiamond(graphics, centerX, centerY, radius + 1, 0xF2D8B45A);
        strokeDiamond(graphics, centerX, centerY, radius + 2, 0xF2D8B45A);
        strokeDiamond(graphics, centerX, centerY, radius - 6, 0x66D8B45A);
    }

    private static void fillDiamond(GuiGraphics graphics, int centerX, int centerY,
                                    int radius, int color) {
        fillDiamondRows(graphics, centerX, centerY, radius, -radius, radius, color);
    }

    private static void fillDiamondRows(GuiGraphics graphics, int centerX, int centerY,
                                        int radius, int fromDy, int toDy, int color) {
        int start = Math.max(fromDy, -radius);
        int end = Math.min(toDy, radius);
        for (int dy = start; dy <= end; dy++) {
            int half = radius - Math.abs(dy);
            if (half < 0) {
                continue;
            }
            graphics.fill(centerX - half, centerY + dy,
                    centerX + half + 1, centerY + dy + 1, color);
        }
    }

    private static void strokeDiamond(GuiGraphics graphics, int centerX, int centerY,
                                      int radius, int color) {
        for (int dy = -radius; dy <= radius; dy++) {
            int half = radius - Math.abs(dy);
            if (half < 0) {
                continue;
            }
            graphics.fill(centerX - half, centerY + dy,
                    centerX - half + 1, centerY + dy + 1, color);
            graphics.fill(centerX + half, centerY + dy,
                    centerX + half + 1, centerY + dy + 1, color);
        }
    }

    private static void drawGlyph(GuiGraphics graphics, Font font, String glyph,
                                  int centerX, int centerY, float scale, int color) {
        graphics.pose().pushPose();
        graphics.pose().translate(centerX, centerY - 4.0F * scale, 0.0F);
        graphics.pose().scale(scale, scale, 1.0F);
        graphics.drawCenteredString(font, glyph, 0, 0, color);
        graphics.pose().popPose();
    }

    /**
     * Soft radial white glow made from stacked translucent circles, so it
     * fades from the inside out. Used by the central diamond.
     */
    private static void drawGlow(GuiGraphics graphics, int centerX, int centerY,
                                 int radius, int color) {
        int rgb = color & 0xFFFFFF;
        float pulse = 0.65F + 0.35F * (float) Math.sin(System.currentTimeMillis() / 420.0);
        int layers = 8;
        int perLayerAlpha = Mth.clamp((int) (pulse * 190.0F / layers), 1, 255);

        for (int layer = layers; layer >= 1; layer--) {
            int r = Math.max(1, radius * layer / layers);
            for (int dy = -r; dy <= r; dy++) {
                int half = (int) Math.sqrt((double) (r * r - dy * dy));
                if (half <= 0) {
                    continue;
                }
                graphics.fill(centerX - half, centerY + dy,
                        centerX + half + 1, centerY + dy + 1,
                        (perLayerAlpha << 24) | rgb);
            }
        }
    }

    private static void drawResourceBar(GuiGraphics graphics, Minecraft client,
                                        CombatSyncPayload current, ResourceKind resource,
                                        int centerX, int barY) {
        int x = centerX - BAR_WIDTH / 2;
        int color = resourceColor(resource);

        graphics.fill(x - 1, barY - 1, x + BAR_WIDTH + 1, barY + BAR_HEIGHT + 1,
                0xFF0A1011);
        graphics.fill(x, barY, x + BAR_WIDTH, barY + BAR_HEIGHT, 0xFF1A2224);

        int max = Math.max(1, current.maxMana());
        int value = Mth.clamp(current.mana(), 0, max);
        int width = (int) ((long) BAR_WIDTH * value / max);
        graphics.fill(x, barY, x + width, barY + BAR_HEIGHT, color);
        if (width > 0) {
            graphics.fill(x, barY, x + width, barY + 1, 0x55FFFFFF);
        }

        graphics.drawCenteredString(client.font, Integer.toString(value),
                centerX, barY - 10, 0xFFFFFFFF);

        int drought = current.droughtRemaining();
        if (drought > 0) {
            int seconds = (int) Math.ceil(drought / 20.0);
            graphics.drawString(client.font, Component.translatable(
                            "hud.arcane_clash.mana_drought_short", Integer.toString(seconds)),
                    x + BAR_WIDTH + 8, barY - 2, 0xFFF2C94C);
        }
    }

    private static void drawChannelBar(GuiGraphics graphics, Minecraft client,
                                       CombatSyncPayload current, int centerX, int barY) {
        int x = centerX - BAR_WIDTH / 2;
        graphics.fill(x - 1, barY - 1, x + BAR_WIDTH + 1, barY + BAR_HEIGHT + 1,
                0xFF0A1011);
        graphics.fill(x, barY, x + BAR_WIDTH, barY + BAR_HEIGHT, 0xFF1A2224);

        int total = Math.max(1, current.channelTotal());
        double progress = 1.0 - (double) current.channelRemaining() / total;
        int width = (int) (BAR_WIDTH * Mth.clamp(progress, 0.0, 1.0));
        graphics.fill(x, barY, x + width, barY + BAR_HEIGHT, GOLD);

        graphics.drawCenteredString(client.font,
                Component.translatable("hud.arcane_clash.channel_bar",
                        String.format(Locale.ROOT, "%.1f", current.channelRemaining() / 20.0)),
                centerX, barY - 10, GOLD);
    }

    private static Spell spellAt(PlayerClass playerClass, List<ResourceLocation> loadout, int slot) {
        if (playerClass == null) {
            return null;
        }
        if (slot < 0 || slot >= loadout.size()) {
            return null;
        }
        return SpellRegistry.get(loadout.get(slot));
    }

    private static ResourceLocation spellIcon(Spell spell) {
        String path = spell.id().getPath();
        if (!"arcane_clash".equals(spell.id().getNamespace())
                || !SPELL_ICON_IDS.contains(path)) {
            return null;
        }
        return ArcaneClash.id("textures/spell/" + path + ".png");
    }

    private static PlayerClass resolveClass(String classId) {
        if (classId.isEmpty()) {
            return null;
        }
        ResourceLocation id = ResourceLocation.tryParse(classId);
        return id == null ? null : ClassRegistry.get(id);
    }

    private static int resourceColor(ResourceKind resource) {
        if (resource == ResourceKind.CURSED_ENERGY) {
            return CURSED_ORANGE;
        }
        if (resource == ResourceKind.MANA) {
            return MANA_PURPLE;
        }
        return 0xFF7A8A8C;
    }
}
