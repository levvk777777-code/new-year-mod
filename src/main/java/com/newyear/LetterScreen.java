package com.newyear;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** Письмо-приглашение на весь экран. */
public class LetterScreen extends Screen {
    private static final ResourceLocation LETTER = ResourceLocation.fromNamespaceAndPath(NewYear.MODID, "textures/gui/letter.png");
    private static final int TW = 1792, TH = 772;

    public LetterScreen() {
        super(Component.literal("Письмо"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        g.fill(0, 0, width, height, 0xCC000000);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        double s = Math.min(width * 0.9 / TW, height * 0.8 / TH);
        int dw = (int) (TW * s), dh = (int) (TH * s);
        int x = (width - dw) / 2, y = (height - dh) / 2;
        g.fill(x - 6, y - 6, x + dw + 6, y + dh + 6, 0xFFE8DCC0);
        g.blit(LETTER, x, y, dw, dh, 0, 0, TW, TH, TW, TH);
        String hint = "Нажмите X, чтобы закрыть";
        g.drawString(font, hint, width - font.width(hint) - 10, height - 20, 0xFFFFFFFF);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == 88 || key == 256) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        onClose();
        return true;
    }

    @Override
    public void onClose() {
        super.onClose();
        ClientScene.letterClosed();
    }
}
