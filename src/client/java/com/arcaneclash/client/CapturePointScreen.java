package com.arcaneclash.client;

import com.arcaneclash.net.UpdateCapturePointPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/**
 * Admin screen opened by right-clicking a capture point altar with the
 * capture point adjuster. Edits the altar's radius and square/circle style.
 */
public final class CapturePointScreen extends ArcaneMenuScreen {
    private static final int ROW_Y = 74;
    private static final int ROW_GAP = 30;

    private final BlockPos pos;

    private int radius;
    private boolean circular;

    public CapturePointScreen(BlockPos pos, int radius, boolean circular) {
        super(Component.translatable("menu.arcane_clash.capture_point.title"));
        this.pos = pos;
        this.radius = Math.max(1, Math.min(64, radius));
        this.circular = circular;
    }

    @Override
    protected void init() {
        clearWidgets();
        int centerX = width / 2;

        addArrow(centerX + 96, ROW_Y, "<", () -> changeRadius(-1));
        addArrow(centerX + 124, ROW_Y, ">", () -> changeRadius(1));
        addArrow(centerX + 96, ROW_Y + ROW_GAP, "<", this::toggleStyle);
        addArrow(centerX + 124, ROW_Y + ROW_GAP, ">", this::toggleStyle);

        addRenderableWidget(new MenuTheme.MenuThemeButton(centerX - 125, height - 24,
                120, 18, Component.translatable("menu.arcane_clash.capture_point.close"),
                null, button -> onClose()));
        addRenderableWidget(new MenuTheme.MenuThemeButton(centerX + 5, height - 24,
                120, 18, Component.translatable("menu.arcane_clash.capture_point.save"),
                null, button -> save()));
    }

    private void addArrow(int x, int y, String glyph, Runnable action) {
        addRenderableWidget(new MenuTheme.MenuThemeButton(x, y, 22, 20,
                Component.literal(glyph), null, button -> action.run()));
    }

    private void changeRadius(int delta) {
        radius = Math.max(1, Math.min(64, radius + delta));
        rebuild();
    }

    private void toggleStyle() {
        circular = !circular;
        rebuild();
    }

    private Component styleName() {
        return Component.translatable(circular
                ? "menu.arcane_clash.capture_point.circle"
                : "menu.arcane_clash.capture_point.square");
    }

    private void rebuild() {
        clearWidgets();
        init();
    }

    private void save() {
        if (ClientPlayNetworking.canSend(UpdateCapturePointPayload.TYPE)) {
            ClientPlayNetworking.send(new UpdateCapturePointPayload(pos, radius, circular));
        }
        onClose();
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        int centerX = width / 2;
        MenuTheme.drawPanel(graphics, centerX - 170, 44, 340,
                Math.min(180, height - 78), true);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);

        int centerX = width / 2;
        MenuTheme.drawTitle(graphics, font, title, null, centerX, 14, appear());
        MenuTheme.drawCompactProfile(graphics, font, 8, 6,
                Component.translatable("menu.arcane_clash.game.admin"), appear());

        drawRow(graphics, centerX, ROW_Y,
                Component.translatable("menu.arcane_clash.capture_point.radius_label"),
                Component.literal(Integer.toString(radius)));
        drawRow(graphics, centerX, ROW_Y + ROW_GAP,
                Component.translatable("menu.arcane_clash.capture_point.style_label"),
                styleName());

        graphics.drawCenteredString(font,
                Component.translatable("menu.arcane_clash.capture_point.hint"),
                centerX, height - 46, MenuTheme.MUTED);
        graphics.drawCenteredString(font,
                Component.translatable("menu.arcane_clash.capture_point.pos",
                        pos.getX() + ", " + pos.getY() + ", " + pos.getZ()),
                centerX, height - 34, MenuTheme.DIM);
    }

    private void drawRow(GuiGraphics graphics, int centerX, int y,
                         Component label, Component value) {
        graphics.drawString(font, label, centerX - 150, y + 6, MenuTheme.TEXT, false);
        int valueWidth = font.width(value);
        graphics.drawString(font, value, centerX + 88 - valueWidth, y + 6,
                MenuTheme.GOLD, false);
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
}
