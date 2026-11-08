package com.arcaneclash.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/**
 * Base screen for all Arcane Clash menus, matching the E-key game menu style.
 */
public abstract class ArcaneMenuScreen extends Screen {
    private final long openedAt = System.currentTimeMillis();
    private final boolean pausesGame;

    protected ArcaneMenuScreen(Component title) {
        this(title, false);
    }

    protected ArcaneMenuScreen(Component title, boolean pausesGame) {
        super(title);
        this.pausesGame = pausesGame;
    }

    protected float appear() {
        return Mth.clamp((System.currentTimeMillis() - openedAt) / 220.0F, 0.0F, 1.0F);
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY,
                                 float partialTick) {
        MenuTheme.drawBackdrop(graphics, width, height, appear());
    }

    @Override
    public boolean isPauseScreen() {
        return pausesGame;
    }
}
