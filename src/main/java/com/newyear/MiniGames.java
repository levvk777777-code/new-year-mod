package com.newyear;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/** Четыре простые мини-игры: игрушки, гирлянды, мишура и починка розетки. */
public final class MiniGames {
    private MiniGames() {}

    public static Screen make(int id) {
        return switch (id) {
            case 1 -> new Catch();
            case 2 -> new Wires();
            case 3 -> new Rhythm();
            default -> new Fix();
        };
    }

    abstract static class Game extends Screen {
        final int id;
        boolean won;

        Game(int id, String title) {
            super(Component.literal(title));
            this.id = id;
        }

        @Override
        public boolean isPauseScreen() {
            return false;
        }

        @Override
        public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
            g.fill(0, 0, width, height, 0xE0101820);
        }

        void win() {
            if (won) return;
            won = true;
            PacketDistributor.sendToServer(new ActionPacket(2, id, 0, 0));
            onClose();
        }

        void header(GuiGraphics g, String hint) {
            g.drawCenteredString(font, title, width / 2, 14, 0xFFFFD700);
            g.drawCenteredString(font, hint, width / 2, 28, 0xFFCCCCCC);
        }
    }

    // ------------------------------------------------------------ 1. ловим игрушки
    static class Catch extends Game {
        double cx = 100;
        int caught, ticks;
        final List<double[]> balls = new ArrayList<>();
        final Random r = new Random();
        static final int[] COLORS = {0xFFE03030, 0xFF3070E0, 0xFFF0C020, 0xFFB040E0, 0xFF202020};

        Catch() {
            super(1, "Игрушки на ёлку");
        }

        @Override
        public void tick() {
            ticks++;
            if (ticks % 14 == 0) balls.add(new double[]{40 + r.nextInt(Math.max(1, width - 80)), 40, 2.2 + r.nextDouble() * 1.6, r.nextInt(5)});
            for (Iterator<double[]> it = balls.iterator(); it.hasNext(); ) {
                double[] b = it.next();
                b[1] += b[2];
                if (b[1] >= height - 40 && b[1] <= height - 22 && Math.abs(b[0] - cx) < 36) {
                    caught = b[3] == 4 ? Math.max(0, caught - 1) : caught + 1;
                    it.remove();
                } else if (b[1] > height) it.remove();
            }
            if (caught >= 8) win();
        }

        @Override
        public void mouseMoved(double x, double y) {
            cx = x;
        }

        @Override
        public boolean keyPressed(int key, int scan, int mods) {
            if (key == 65 || key == 263) cx -= 28;
            if (key == 68 || key == 262) cx += 28;
            return super.keyPressed(key, scan, mods);
        }

        @Override
        public void render(GuiGraphics g, int mx, int my, float pt) {
            super.render(g, mx, my, pt);
            header(g, "Лови корзиной игрушки (мышь или A/D). Чёрные угли не ловить! Поймано: " + caught + " из 8");
            for (double[] b : balls) g.fill((int) b[0] - 8, (int) b[1] - 8, (int) b[0] + 8, (int) b[1] + 8, COLORS[(int) b[3]]);
            g.fill((int) cx - 34, height - 40, (int) cx + 34, height - 24, 0xFFB07030);
        }
    }

    // ------------------------------------------------------------ 2. провода гирлянды
    static class Wires extends Game {
        final int[] colors = {0xFFE03030, 0xFF30C040, 0xFF3070E0, 0xFFF0C020};
        final int[] right = new int[4];
        final boolean[] linked = new boolean[4];
        int selected = -1;

        Wires() {
            super(2, "Починить гирлянду");
            List<Integer> idx = new ArrayList<>(List.of(0, 1, 2, 3));
            java.util.Collections.shuffle(idx);
            for (int i = 0; i < 4; i++) right[i] = idx.get(i);
        }

        int ly(int i) {
            return height / 2 - 70 + i * 46;
        }

        @Override
        public boolean mouseClicked(double mx, double my, int button) {
            for (int i = 0; i < 4; i++) {
                if (Math.abs(mx - (width / 2 - 130)) < 14 && Math.abs(my - ly(i)) < 14 && !linked[i]) selected = i;
                if (Math.abs(mx - (width / 2 + 130)) < 14 && Math.abs(my - ly(i)) < 14 && selected >= 0) {
                    if (right[i] == selected) linked[selected] = true;
                    selected = -1;
                    boolean all = true;
                    for (boolean l : linked) if (!l) all = false;
                    if (all) win();
                }
            }
            return super.mouseClicked(mx, my, button);
        }

        void line(GuiGraphics g, int x1, int y1, int x2, int y2, int c) {
            int steps = Math.max(Math.abs(x2 - x1), Math.abs(y2 - y1));
            for (int s = 0; s <= steps; s++) {
                int x = x1 + (x2 - x1) * s / Math.max(1, steps), y = y1 + (y2 - y1) * s / Math.max(1, steps);
                g.fill(x - 1, y - 1, x + 2, y + 2, c);
            }
        }

        @Override
        public void render(GuiGraphics g, int mx, int my, float pt) {
            super.render(g, mx, my, pt);
            header(g, "Соедини провода одного цвета: нажми слева, затем справа");
            for (int i = 0; i < 4; i++) {
                int lx = width / 2 - 130, rx = width / 2 + 130;
                if (linked[i]) {
                    int j = 0;
                    for (int k = 0; k < 4; k++) if (right[k] == i) j = k;
                    line(g, lx, ly(i), rx, ly(j), colors[i]);
                }
                g.fill(lx - 12, ly(i) - 12, lx + 12, ly(i) + 12, selected == i ? 0xFFFFFFFF : colors[i]);
                g.fill(rx - 12, ly(i) - 12, rx + 12, ly(i) + 12, colors[right[i]]);
            }
        }
    }

    // ------------------------------------------------------------ 3. мишура: ритм
    static class Rhythm extends Game {
        final int[] seq = new int[8];
        int idx, timer;
        static final String[] NAMES = {"W", "A", "S", "D"};
        final Random r = new Random();

        Rhythm() {
            super(3, "Обернуть ёлку мишурой");
            for (int i = 0; i < seq.length; i++) seq[i] = r.nextInt(4);
        }

        @Override
        public void tick() {
            if (++timer > 70) {
                timer = 0;
                idx = 0;
            }
        }

        @Override
        public boolean keyPressed(int key, int scan, int mods) {
            int k = switch (key) {
                case 87, 265 -> 0;
                case 65, 263 -> 1;
                case 83, 264 -> 2;
                case 68, 262 -> 3;
                default -> -1;
            };
            if (k >= 0) {
                if (k == seq[idx]) {
                    idx++;
                    timer = 0;
                    if (idx >= seq.length) win();
                } else {
                    idx = 0;
                    timer = 0;
                }
                return true;
            }
            return super.keyPressed(key, scan, mods);
        }

        @Override
        public void render(GuiGraphics g, int mx, int my, float pt) {
            super.render(g, mx, my, pt);
            header(g, "Нажимай кнопки по порядку (W A S D или стрелки) и успевай!");
            for (int i = 0; i < seq.length; i++) {
                int x = width / 2 - 8 * 24 / 2 + i * 24;
                g.fill(x, height / 2, x + 20, height / 2 + 20, i < idx ? 0xFF30C040 : (i == idx ? 0xFFF0C020 : 0xFF404858));
                g.drawCenteredString(font, NAMES[seq[i]], x + 10, height / 2 + 6, 0xFF000000);
            }
            g.fill(width / 2 - 100, height / 2 + 40, width / 2 - 100 + (200 * (70 - timer) / 70), height / 2 + 46, 0xFFE03030);
        }
    }

    // ------------------------------------------------------------ 4. починка розетки
    static class Fix extends Game {
        double pos;
        int dir = 1, hits;
        int zoneStart = 120;
        final Random r = new Random();

        Fix() {
            super(4, "Починить розетку");
        }

        @Override
        public void tick() {
            pos += dir * 4;
            if (pos >= 300 || pos <= 0) dir = -dir;
        }

        void hit() {
            if (pos >= zoneStart && pos <= zoneStart + 60) {
                hits++;
                zoneStart = 20 + r.nextInt(220);
                if (hits >= 3) win();
            } else hits = 0;
        }

        @Override
        public boolean keyPressed(int key, int scan, int mods) {
            if (key == 32) {
                hit();
                return true;
            }
            return super.keyPressed(key, scan, mods);
        }

        @Override
        public boolean mouseClicked(double mx, double my, int button) {
            hit();
            return true;
        }

        @Override
        public void render(GuiGraphics g, int mx, int my, float pt) {
            super.render(g, mx, my, pt);
            header(g, "Нажми пробел или клик, когда маркер в зелёной зоне. Попаданий: " + hits + " из 3");
            int x0 = width / 2 - 150, y = height / 2;
            g.fill(x0, y, x0 + 300, y + 20, 0xFF404858);
            g.fill(x0 + zoneStart, y, x0 + zoneStart + 60, y + 20, 0xFF30C040);
            g.fill(x0 + (int) pos - 2, y - 6, x0 + (int) pos + 2, y + 26, 0xFFFFFFFF);
        }
    }
}
