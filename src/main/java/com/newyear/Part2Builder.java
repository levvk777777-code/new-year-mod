package com.newyear;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Внутри замка, фабрика игрушек, арена гирлянд, терраса и гора. Координаты относительно кисти. */
public final class Part2Builder {
    private Part2Builder() {}

    public static final int F = PathMath.DOOR_Z;
    public static final int ROT_Z = 258, ROT_R = 46;
    public static final int TERRACE_Z0 = ROT_Z + 48;
    /** Станции мини-игр (x, высота, z). */
    public static final int[][] STATIONS = {{-15, 2, ROT_Z}, {15, 2, ROT_Z}, {0, 2, ROT_Z - 15}};

    public record Label(double x, double y, double z, String text) {}

    private static BlockState b(net.minecraft.world.level.block.Block block) {
        return block.defaultBlockState();
    }

    private static final BlockState WHITE = b(Blocks.WHITE_CONCRETE);
    private static final BlockState RED = b(Blocks.RED_CONCRETE);
    private static final BlockState LIGHT = b(Blocks.LIGHT);
    private static final BlockState FROG = b(Blocks.OCHRE_FROGLIGHT);
    private static final BlockState DEAD = b(Blocks.GRAY_CONCRETE);
    private static final BlockState AIR = b(Blocks.AIR);

    private static BlockState stripe(int i) {
        return (i & 1) == 0 ? WHITE : RED;
    }

    /** Деревянные стены разных пород; вдоль стены идут колонны. */
    public static BlockState plank(int y, int along) {
        if (y > 0 && Math.floorMod(along, 8) == 0) return b(Blocks.STRIPPED_DARK_OAK_LOG);
        if (y <= 3) return b(Blocks.DARK_OAK_PLANKS);
        if (y <= 10) return b(Blocks.SPRUCE_PLANKS);
        int k = Math.floorMod(along / 4, 3);
        return k == 0 ? b(Blocks.OAK_PLANKS) : k == 1 ? b(Blocks.BIRCH_PLANKS) : b(Blocks.ACACIA_PLANKS);
    }

    private static BlockState floor(int x, int z) {
        return (((x >> 1) + (z >> 1)) & 1) == 0 ? b(Blocks.SPRUCE_PLANKS) : b(Blocks.DARK_OAK_PLANKS);
    }

    private static void chandelier(Pen p, int x, int z, int topY, int botY) {
        for (int y = botY + 1; y <= topY; y++) p.set(x, y, z, b(Blocks.CHAIN));
        p.set(x, botY, z, b(Blocks.LANTERN).setValue(LanternBlock.HANGING, true));
        p.set(x, botY - 1, z, LIGHT);
    }

    private static final BlockState[] BRIGHT = {
            b(Blocks.RED_CONCRETE), b(Blocks.BLUE_CONCRETE), b(Blocks.YELLOW_CONCRETE), b(Blocks.PURPLE_CONCRETE),
            b(Blocks.ORANGE_CONCRETE), b(Blocks.LIGHT_BLUE_CONCRETE), b(Blocks.PINK_CONCRETE), b(Blocks.LIME_CONCRETE)};

    private static void gift(Pen p, int x, int z, Random r) {
        BlockState c1 = BRIGHT[r.nextInt(BRIGHT.length)];
        BlockState c2 = BRIGHT[r.nextInt(BRIGHT.length)];
        int h = 1 + r.nextInt(2);
        p.fill(x, 1, z, x + 1, h + 1, z + 1, c1);
        p.fill(x, 1, z, x + 1, h + 1, z, c1);
        p.fill(x, h + 1, z, x + 1, h + 1, z, c2);
        p.set(x, h + 2, z, c2);
    }

    private static void smallTree(Pen p, int x, int z, Random r) {
        BlockState leaf = b(Blocks.SPRUCE_LEAVES).setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true);
        p.fill(x, 1, z, x, 2, z, b(Blocks.SPRUCE_LOG));
        for (int y = 3; y <= 11; y++) {
            double rad = (12 - y) * 0.55;
            int ir = (int) Math.ceil(rad);
            for (int dx = -ir; dx <= ir; dx++)
                for (int dz = -ir; dz <= ir; dz++)
                    if (dx * dx + dz * dz <= rad * rad + 0.3) {
                        boolean orn = r.nextInt(5) == 0 && (Math.abs(dx) == ir || Math.abs(dz) == ir || y == 11);
                        p.set(x + dx, y, z + dz, orn ? BRIGHT[r.nextInt(BRIGHT.length)] : leaf);
                    }
        }
        p.set(x, 12, z, b(Blocks.GOLD_BLOCK));
        p.set(x, 13, z, LIGHT);
    }

    // ---------------------------------------------------------------- метки на местности

    public static List<Label> castleLabels() {
        List<Label> l = new ArrayList<>();
        l.add(new Label(-12, 13.5, F + 11, "ГИРЛЯНДЫ"));
        l.add(new Label(11.5, 13.5, F + 11, "КОНВЕЙЕРЫ"));
        l.add(new Label(-12, 13.5, F + 30, "Склад подарков"));
        l.add(new Label(11.5, 13.5, F + 30, "Склад подарков"));
        l.add(new Label(0.5, 18.5, F + 50, "Дальше: зал с ёлкой"));
        l.add(new Label(0.5, 10.5, ROT_Z + 44, "Терраса"));
        l.add(new Label(STATIONS[0][0] + 0.5, 5.2, STATIONS[0][2] + 0.5, "Станция 1: Игрушки"));
        l.add(new Label(STATIONS[1][0] + 0.5, 5.2, STATIONS[1][2] + 0.5, "Станция 2: Гирлянды"));
        l.add(new Label(STATIONS[2][0] + 0.5, 5.2, STATIONS[2][2] + 0.5, "Станция 3: Мишура"));
        return l;
    }

    /** Клетки гирлянд внутри замка (сначала серые, потом загораются). */
    public static List<int[]> castleGarlands() {
        List<int[]> out = new ArrayList<>();
        for (int i = 0; i <= 38; i++) {
            int sag = (int) Math.round(3 * Math.sin(Math.PI * (i % 13) / 12.0));
            out.add(new int[]{-10, 22 - sag, F + 2 + i});
            out.add(new int[]{9, 22 - sag, F + 2 + i});
        }
        for (int i = 0; i <= 14; i++) {
            int sag = (int) Math.round(2 * Math.sin(Math.PI * i / 14.0));
            out.add(new int[]{-28, 20 - sag, F + 2 + i});
            out.add(new int[]{-28 + i, 20 - sag, F + 2});
        }
        return out;
    }

    // ---------------------------------------------------------------- замок изнутри

    public static void interior(Pen p) {
        Random r = new Random(2024);
        int back = F + 41;

        // пол из досок и ковровая дорожка
        for (int x = -29; x <= 29; x++)
            for (int z = F + 1; z <= back; z++) p.set(x, 0, z, floor(x, z));
        for (int z = F + 1; z <= back; z++) {
            for (int x = -2; x <= 1; x++) p.set(x, 1, z, b(Blocks.RED_CARPET));
            p.set(-3, 1, z, b(Blocks.YELLOW_CARPET));
            p.set(2, 1, z, b(Blocks.YELLOW_CARPET));
        }

        // деревянная обшивка внешних стен
        for (int y = 1; y <= 30; y++) {
            for (int z = F + 1; z <= back; z++) {
                p.set(-29, y, z, plank(y, z));
                p.set(29, y, z, plank(y, z));
            }
            for (int x = -28; x <= 28; x++) {
                boolean arch = x >= -8 && x <= 7 && y <= 16;
                if (!arch) p.set(x, y, back, plank(y, x));
                boolean door = x >= -5 && x <= 4 && y <= 12;
                if (!door && !p.get(x, y, F + 1).is(Blocks.LIGHT)) p.set(x, y, F + 1, plank(y, x));
            }
        }

        // перегородки комнат (арки), стены между комнатами
        for (int y = 1; y <= 30; y++) {
            for (int z = F + 2; z <= back - 1; z++) {
                boolean archN = z >= F + 7 && z <= F + 15;
                boolean archS = z >= F + 26 && z <= F + 34;
                boolean arch = (archN || archS) && y <= 11;
                if (!arch) {
                    p.set(-12, y, z, plank(y, z));
                    p.set(11, y, z, plank(y, z));
                }
            }
            for (int x = -28; x <= -13; x++) p.set(x, y, F + 23, plank(y, x));
            for (int x = 12; x <= 28; x++) p.set(x, y, F + 23, plank(y, x));
        }
        for (int z = F + 7; z <= F + 15; z++) {
            p.set(-12, 12, z, b(Blocks.STRIPPED_DARK_OAK_LOG));
            p.set(11, 12, z, b(Blocks.STRIPPED_DARK_OAK_LOG));
        }
        for (int z = F + 26; z <= F + 34; z++) {
            p.set(-12, 12, z, b(Blocks.STRIPPED_DARK_OAK_LOG));
            p.set(11, 12, z, b(Blocks.STRIPPED_DARK_OAK_LOG));
        }

        // яркий свет: люстры на цепях и невидимые лампы на уровне головы
        for (int x : new int[]{-6, 4})
            for (int z = F + 6; z <= F + 38; z += 8) chandelier(p, x, z, 30, 13);
        for (int[] c : new int[][]{{-20, F + 12}, {20, F + 12}, {-20, F + 32}, {20, F + 32}}) chandelier(p, c[0], c[1], 30, 13);
        for (int x : new int[]{-24, -18, -6, 0, 6, 12, 18, 24})
            for (int z = F + 4; z <= F + 40; z += 6) p.set(x, 5, z, LIGHT);

        // леденцовые колонны и арки
        for (int z : new int[]{F + 4, F + 17, F + 24, F + 37}) {
            for (int y = 1; y <= 10; y++) {
                p.set(-11, y, z, stripe(y));
                p.set(10, y, z, stripe(y));
            }
            p.set(-11, 11, z, RED);
            p.set(10, 11, z, RED);
        }
        BlockState leaf = b(Blocks.SPRUCE_LEAVES).setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true);
        for (int z : new int[]{F + 17, F + 37}) {
            for (int x = -10; x <= 9; x++) {
                p.set(x, 11, z, stripe(x));
                p.set(x, 12, z, leaf);
                if (x % 3 == 0) p.set(x, 13, z, FROG);
            }
        }
        // венки над арками и ёлочки
        for (int zc : new int[]{F + 11, F + 30}) {
            for (int sx : new int[]{-11, 10}) {
                for (int dy = -3; dy <= 3; dy++)
                    for (int dz = -3; dz <= 3; dz++) {
                        double d = Math.sqrt(dy * dy + dz * dz);
                        if (d >= 1.8 && d <= 3.1) p.set(sx, 18 + dy, zc + dz, leaf);
                    }
                p.set(sx, 15, zc, RED);
            }
        }
        for (int[] t : new int[][]{{-9, F + 5}, {8, F + 5}, {-9, F + 21}, {8, F + 21}, {-9, F + 30}, {8, F + 30}, {-9, F + 38}, {8, F + 38}})
            smallTree(p, t[0], t[1], r);
        // шарики и банты на цепях под потолком
        for (int i = 0; i < 70; i++) {
            int x = -26 + r.nextInt(53), z = F + 3 + r.nextInt(37);
            if (Math.abs(x + 0.5) < 1.5 && false) continue;
            int len = 3 + r.nextInt(5);
            for (int y = 30 - len; y <= 30; y++) p.set(x, y, z, b(Blocks.CHAIN));
            p.set(x, 29 - len, z, BRIGHT[r.nextInt(BRIGHT.length)]);
        }
        // яркие полотнища на стенах концовки
        for (int z = F + 3; z <= F + 39; z += 6)
            for (int y = 16; y <= 26; y++) {
                p.set(-11, y, z, (z / 6) % 2 == 0 ? b(Blocks.RED_WOOL) : b(Blocks.GREEN_WOOL));
                p.set(10, y, z, (z / 6) % 2 == 0 ? b(Blocks.GREEN_WOOL) : b(Blocks.RED_WOOL));
            }

        // подарки: по краям холла и во всех комнатах
        for (int i = 0; i < 90; i++) {
            int x = -27 + r.nextInt(55), z = F + 2 + r.nextInt(38);
            boolean concourse = x >= -11 && x <= 10;
            if (concourse && !((x >= -10 && x <= -7) || (x >= 6 && x <= 9))) continue;
            if (!concourse && Math.abs(x) < 14) continue;
            if (x >= 12 && z >= F + 3 && z <= F + 21) continue;   // конвейерная комната
            if (Math.abs(x) <= 14 && ((z >= F + 6 && z <= F + 16) || (z >= F + 25 && z <= F + 35))) continue;
            gift(p, x, z, r);
        }

        // комната конвейеров справа (всё стоит)
        for (int z : new int[]{F + 7, F + 13, F + 19}) {
            p.fill(14, 0, z, 26, 0, z, b(Blocks.GRAY_CONCRETE));
            p.fill(14, 0, z - 1, 26, 0, z - 1, b(Blocks.BLACK_CONCRETE));
            p.fill(14, 0, z + 1, 26, 0, z + 1, b(Blocks.BLACK_CONCRETE));
            p.fill(27, 1, z - 1, 28, 3, z + 1, b(Blocks.IRON_BLOCK));
            p.set(27, 4, z, b(Blocks.HOPPER));
            for (int x = 16; x <= 24; x += 4) p.set(x, 1, z, b(Blocks.GOLD_BLOCK));   // застрявшие игрушки
        }
        // комната гирлянд слева: катушки и столы
        for (int z = F + 4; z <= F + 20; z += 4) {
            p.fill(-27, 1, z, -26, 2, z + 1, b(z % 8 == 0 ? Blocks.RED_WOOL : Blocks.GREEN_WOOL));
            p.set(-22, 1, z, b(Blocks.CRAFTING_TABLE));
        }

        // серые гирлянды
        for (int[] g : castleGarlands()) p.set(g[0], g[1], g[2], DEAD);

        // вход в зал с ёлкой: проход в задней стене и вестибюль
        for (int y = 1; y <= 16; y++)
            for (int x = -8; x <= 7; x++) p.air(x, y, F + 42);
        for (int z = F + 43; z <= F + 56; z++) {
            for (int x = -9; x <= 8; x++) {
                p.set(x, 0, z, floor(x, z));
                p.set(x, 17, z, plank(17, x));
                p.set(x, 18, z, b(Blocks.DEEPSLATE_TILES));
            }
            for (int y = 1; y <= 16; y++) {
                p.set(-9, y, z, plank(y, z));
                p.set(8, y, z, plank(y, z));
            }
            for (int x = -2; x <= 1; x++) p.set(x, 1, z, b(Blocks.RED_CARPET));
        }
        chandelier(p, 0, F + 47, 16, 9);
        chandelier(p, 0, F + 53, 16, 9);
        p.set(0, 5, F + 47, LIGHT);
        p.set(0, 5, F + 53, LIGHT);

        rotunda(p, r);

        // проходы всегда свободны, что бы ни стояло рядом
        p.fill(-5, 2, F + 1, 4, 4, F + 57, AIR);
        for (int z = F + 7; z <= F + 15; z++) {
            for (int x = -12; x <= -6; x++) p.fill(x, 2, z, x, 4, z, AIR);
            for (int x = 5; x <= 11; x++) p.fill(x, 2, z, x, 4, z, AIR);
        }
    }

    private static void rotunda(Pen p, Random r) {
        int cz = ROT_Z;
        double R = ROT_R;
        BlockState leaf = b(Blocks.SPRUCE_LEAVES).setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true);
        // пол и стены
        for (int x = -50; x <= 50; x++)
            for (int z = cz - 50; z <= cz + 50; z++) {
                double d = Math.hypot(x, z - cz);
                if (d < R - 0.5) {
                    p.set(x, 0, z, ((int) (d / 3.0) & 1) == 0 ? b(Blocks.SPRUCE_PLANKS) : b(Blocks.DARK_OAK_PLANKS));
                } else if (d < R + 1.5) {
                    int along = (int) Math.round(Math.atan2(z - cz, x) * R);
                    for (int y = 1; y <= 24; y++) p.set(x, y, z, plank(y, along));
                }
            }
        // купол
        double prevIn = R - 0.5;
        for (int y = 25; y <= 48; y++) {
            double t = (y - 24) / 24.0;
            double rin = (R - 0.5) * Math.sqrt(Math.max(0.0, 1 - t * t));
            double outer = prevIn + 1.5;
            int lim = (int) Math.ceil(outer) + 1;
            for (int x = -lim; x <= lim; x++)
                for (int z = cz - lim; z <= cz + lim; z++) {
                    double d = Math.hypot(x, z - cz);
                    if (d >= rin && d < outer)
                        p.set(x, y, z, d < rin + 1.3 ? b(Blocks.SPRUCE_PLANKS) : b(Blocks.DEEPSLATE_TILES));
                }
            prevIn = rin;
        }
        // проход из вестибюля и выход на террасу
        for (int y = 1; y <= 16; y++)
            for (int x = -8; x <= 7; x++)
                for (int z = F + 50; z <= F + 58; z++) p.air(x, y, z);
        for (int y = 1; y <= 8; y++)
            for (int x = -3; x <= 2; x++)
                for (int z = cz + 43; z <= TERRACE_Z0; z++) p.air(x, y, z);
        // люстры и лампы
        for (int x = -30; x <= 30; x += 15)
            for (int z = cz - 30; z <= cz + 30; z += 15) {
                if (Math.hypot(x, z - cz) > 38) continue;
                double top = 24 + 23 * Math.sqrt(Math.max(0, 1 - Math.pow(Math.hypot(x, z - cz) / R, 2)));
                chandelier(p, x, z, (int) top - 2, 15);
            }
        for (int x = -36; x <= 36; x += 9)
            for (int z = cz - 36; z <= cz + 36; z += 9)
                if (Math.hypot(x, z - cz) < 42) p.set(x, 6, z, LIGHT);
        // украшения по кругу: колонны-леденцы, ёлочки, подарки
        for (int i = 0; i < 24; i++) {
            double a = i * Math.PI * 2 / 24;
            int x = (int) Math.round(Math.cos(a) * 43), z = cz + (int) Math.round(Math.sin(a) * 43);
            for (int y = 1; y <= 12; y++) p.set(x, y, z, stripe(y));
            p.set(x, 13, z, FROG);
        }
        for (int i = 0; i < 10; i++) {
            double a = i * Math.PI * 2 / 10 + 0.3;
            smallTree(p, (int) Math.round(Math.cos(a) * 36), cz + (int) Math.round(Math.sin(a) * 36), r);
        }
        for (int i = 0; i < 40; i++) {
            double a = r.nextDouble() * Math.PI * 2, rr = 22 + r.nextDouble() * 18;
            gift(p, (int) Math.round(Math.cos(a) * rr), cz + (int) Math.round(Math.sin(a) * rr), r);
        }
        // площадка и голая ёлка в центре
        for (int x = -8; x <= 8; x++)
            for (int z = cz - 8; z <= cz + 8; z++)
                if (x * x + (z - cz) * (z - cz) <= 64) p.set(x, 1, z, ((Math.abs(x) + Math.abs(z - cz)) & 1) == 0 ? RED : WHITE);
        p.fill(-1, 2, cz - 1, 1, 26, cz + 1, b(Blocks.SPRUCE_LOG));
        for (int y = 5; y <= 32; y++) {
            double rad = 9.0 * (33 - y) / 28.0;
            int ir = (int) Math.ceil(rad);
            for (int dx = -ir; dx <= ir; dx++)
                for (int dz = -ir; dz <= ir; dz++)
                    if (dx * dx + dz * dz <= rad * rad && !(Math.abs(dx) <= 1 && Math.abs(dz) <= 1 && y <= 26))
                        p.set(dx, y, cz + dz, leaf);
        }
        // станции мини-игр
        BlockState[] sc = {b(Blocks.RED_CONCRETE), b(Blocks.GREEN_CONCRETE), b(Blocks.YELLOW_CONCRETE)};
        for (int i = 0; i < 3; i++) {
            int x = STATIONS[i][0], z = STATIONS[i][2];
            p.set(x, 1, z, sc[i]);
            p.set(x, 2, z, b(Blocks.LECTERN));
            p.set(x, 3, z, b(Blocks.SEA_LANTERN));
        }
        // терраса за залом
        for (int x = -22; x <= 22; x++)
            for (int z = cz + 47; z <= TERRACE_Z0 + 14; z++) {
                p.set(x, 0, z, b(Blocks.STONE_BRICKS));
                if (Math.hypot(x, z - cz) > R + 1.5)
                    p.set(x, 1, z, b(Blocks.SNOW).setValue(BlockStateProperties.LAYERS, 2));
            }
        for (int x = -22; x <= 22; x++) p.set(x, 1, TERRACE_Z0 + 14, b(Blocks.STONE_BRICK_WALL));
        for (int z = cz + 47; z <= TERRACE_Z0 + 14; z++) {
            if (Math.hypot(-22, z - cz) > R + 1.5) p.set(-22, 1, z, b(Blocks.STONE_BRICK_WALL));
            if (Math.hypot(22, z - cz) > R + 1.5) p.set(22, 1, z, b(Blocks.STONE_BRICK_WALL));
        }
        for (int[] l : new int[][]{{-22, TERRACE_Z0 + 14}, {22, TERRACE_Z0 + 14}}) {
            p.set(l[0], 2, l[1], b(Blocks.STONE_BRICK_WALL));
            p.set(l[0], 3, l[1], b(Blocks.LANTERN));
        }
        // дорога к террасе всегда свободна
        for (int y = 1; y <= 8; y++)
            for (int x = -3; x <= 2; x++)
                for (int z = cz + 43; z <= TERRACE_Z0 + 2; z++) p.air(x, y, z);
    }

    // ---------------------------------------------------------------- фабрика игрушек

    public static final int[][] FACTORY_PARTS = {{-30, 11, 44}, {30, 11, 44}, {0, 15, 56}};
    public static final int FACTORY_INSTALL_Z = 16;

    public static List<int[]> beltCells() {
        List<int[]> out = new ArrayList<>();
        for (int bx : new int[]{-30, 0, 30})
            for (int dx = -1; dx <= 1; dx++)
                for (int z = 22; z <= 52; z++) out.add(new int[]{bx + dx, z});
        return out;
    }

    public static List<Label> factoryLabels() {
        List<Label> l = new ArrayList<>();
        l.add(new Label(0.5, 6.5, FACTORY_INSTALL_Z + 0.5, "Главный конвейер: сюда вставить детали"));
        l.add(new Label(0.5, 4.0, 9.5, "Старт: прыгай по красно-белым платформам вверх"));
        return l;
    }

    private static void plat(Pen p, int x, int y, int z, int i) {
        p.fill(x - 1, y, z - 1, x + 1, y, z + 1, (i & 1) == 0 ? b(Blocks.RED_WOOL) : b(Blocks.WHITE_WOOL));
    }

    private static void leg(Pen p, int x1, int y1, int z1, int x2, int y2, int z2) {
        double dist = Math.hypot(x2 - x1, z2 - z1);
        int n = Math.max((int) Math.ceil(dist / 5.0), Math.abs(y2 - y1));
        for (int i = 1; i <= n; i++) {
            double t = i / (double) n;
            plat(p, (int) Math.round(x1 + (x2 - x1) * t), (int) Math.round(y1 + (y2 - y1) * t), (int) Math.round(z1 + (z2 - z1) * t), i);
        }
    }

    public static void factory(Pen p) {
        for (int x = -40; x <= 40; x++)
            for (int z = 0; z <= 60; z++) {
                p.set(x, 0, z, floor(x, z));
                p.set(x, 24, z, b(Blocks.SPRUCE_PLANKS));
            }
        for (int y = 1; y <= 23; y++) {
            for (int x = -41; x <= 41; x++) {
                p.set(x, y, -1, plank(y, x));
                p.set(x, y, 61, plank(y, x));
            }
            for (int z = 0; z <= 60; z++) {
                p.set(-41, y, z, plank(y, z));
                p.set(41, y, z, plank(y, z));
            }
        }
        for (int x = -36; x <= 36; x += 8)
            for (int z = 4; z <= 56; z += 8) {
                p.set(x, 22, z, LIGHT);
                p.set(x, 23, z, FROG);
                p.set(x, 5, z, LIGHT);
            }
        for (int[] c : beltCells()) p.set(c[0], 0, c[1], DEAD);
        for (int bx : new int[]{-30, 0, 30}) {
            p.fill(bx - 2, 1, 53, bx + 2, 3, 55, b(Blocks.IRON_BLOCK));
            p.fill(bx - 2, 1, 19, bx + 2, 2, 21, b(Blocks.IRON_BLOCK));
        }
        p.fill(-2, 0, 6, 2, 0, 10, b(Blocks.PACKED_ICE));
        leg(p, 0, 0, 8, 0, 8, 28);
        leg(p, 0, 8, 28, -30, 10, 44);
        leg(p, 0, 8, 28, 30, 10, 44);
        leg(p, 0, 8, 28, 0, 14, 56);
        for (int[] part : FACTORY_PARTS) p.set(part[0], part[1], part[2], b(Blocks.GOLD_BLOCK));
        p.fill(-3, 1, 14, 3, 2, 18, b(Blocks.IRON_BLOCK));
        for (int x = -1; x <= 1; x++) p.set(x, 3, 16, b(Blocks.HOPPER));
        Random r = new Random(7);
        for (int x : new int[]{-38, 38})
            for (int z = 5; z <= 55; z += 10)
                for (int y = 1; y <= 9; y++) p.set(x, y, z, stripe(y));
        for (int i = 0; i < 40; i++) {
            int x = -36 + r.nextInt(73), z = 3 + r.nextInt(55);
            if (Math.abs(x) < 4 && z < 20) continue;
            gift(p, x, z, r);
        }
    }

    // ---------------------------------------------------------------- арена гирлянд

    public static final int ROPE_Z = 0;
    public static final int[] ROPE_X = {-8, -4, 0, 4, 8};
    public static final int TOP_Y = 40;
    public static final int POOL_Z = 66;

    public static List<Label> garlandLabels() {
        List<Label> l = new ArrayList<>();
        l.add(new Label(0.5, 6, 1.5, "Верёвки: W вверх, S вниз, или A и D по очереди"));
        l.add(new Label(0.5, TOP_Y + 6, 8.5, "Вилка: встаньте рядом вдвоём"));
        l.add(new Label(0.5, 6.5, POOL_Z + 0.5, "Бассейн с розеткой: прыгайте вниз!"));
        return l;
    }

    public static List<int[]> garlandCells2() {
        List<int[]> out = new ArrayList<>();
        for (int i = 1; i <= 69; i++) {
            int sag = (int) Math.round(2 * Math.sin(Math.PI * ((i % 14) / 14.0)));
            out.add(new int[]{-20, 52 - sag, i});
            out.add(new int[]{20, 52 - sag, i});
            out.add(new int[]{-20, 46 - sag, i});
            out.add(new int[]{20, 46 - sag, i});
        }
        return out;
    }

    public static void garland(Pen p) {
        for (int x = -20; x <= 20; x++)
            for (int z = 0; z <= 70; z++) {
                p.set(x, 0, z, floor(x, z));
                p.set(x, 60, z, b(Blocks.SPRUCE_PLANKS));
            }
        for (int y = 1; y <= 59; y++) {
            for (int x = -21; x <= 21; x++) {
                p.set(x, y, -1, plank(y, x));
                p.set(x, y, 71, plank(y, x));
            }
            for (int z = 0; z <= 70; z++) {
                p.set(-21, y, z, plank(y, z));
                p.set(21, y, z, plank(y, z));
            }
        }
        for (int y = 6; y <= 56; y += 10)
            for (int x = -16; x <= 16; x += 8)
                for (int z = 4; z <= 68; z += 8) p.set(x, y, z, LIGHT);
        for (int x = -16; x <= 16; x += 8)
            for (int z = 4; z <= 68; z += 8) p.set(x, 58, z, FROG);

        // верёвки у стены
        for (int rx : ROPE_X)
            for (int y = 1; y <= TOP_Y + 3; y++) p.set(rx, y, ROPE_Z, ModBlocks.ROPE.get().defaultBlockState());
        // верхняя площадка
        p.fill(-14, TOP_Y, 1, 14, TOP_Y, 13, b(Blocks.WHITE_WOOL));
        p.fill(-14, TOP_Y, 1, 14, TOP_Y, 1, b(Blocks.RED_WOOL));
        // вилка: корпус, два штыря, провод
        p.fill(-1, TOP_Y + 1, 7, 1, TOP_Y + 3, 8, b(Blocks.LIGHT_GRAY_CONCRETE));
        p.fill(-1, TOP_Y + 2, 9, -1, TOP_Y + 2, 11, b(Blocks.IRON_BLOCK));
        p.fill(1, TOP_Y + 2, 9, 1, TOP_Y + 2, 11, b(Blocks.IRON_BLOCK));
        p.fill(0, TOP_Y + 1, 3, 0, TOP_Y + 1, 6, b(Blocks.BLACK_CONCRETE));
        // полоса препятствий
        for (int z = 14; z <= 24; z++) p.set(0, TOP_Y, z, stripe(z));
        for (int z : new int[]{27, 31, 35, 39}) p.fill(-1, TOP_Y, z, 0, TOP_Y, z + 1, stripe(z));
        for (int z = 42; z <= 50; z++) p.fill(-1, TOP_Y, z, 1, TOP_Y, z, b(Blocks.PACKED_ICE));
        int[] stepZ = {53, 56, 59};
        for (int i = 0; i < stepZ.length; i++) p.fill(-1, TOP_Y + 1 + i, stepZ[i], 1, TOP_Y + 1 + i, stepZ[i] + 1, stripe(i));
        p.fill(-3, TOP_Y + 3, 61, 3, TOP_Y + 3, 63, b(Blocks.WHITE_WOOL));
        p.fill(-3, TOP_Y + 3, 61, 3, TOP_Y + 3, 61, b(Blocks.RED_WOOL));
        // бассейн 3x3 на полу, розетка на стенке
        p.fill(-2, 1, POOL_Z - 2, 2, 3, POOL_Z + 2, b(Blocks.WHITE_CONCRETE));
        p.fill(-1, 1, POOL_Z - 1, 1, 3, POOL_Z + 1, b(Blocks.WATER));
        p.set(0, 2, POOL_Z - 2, b(Blocks.REDSTONE_LAMP));
        for (int dx : new int[]{-2, 2})
            for (int dz : new int[]{-2, 2}) p.fill(dx, 4, POOL_Z + dz, dx, 6, POOL_Z + dz, b(Blocks.SEA_LANTERN));
        for (int[] g : garlandCells2()) p.set(g[0], g[1], g[2], DEAD);
    }

    // ---------------------------------------------------------------- гора

    public static final int MOUNTAIN_Z = 481, MOUNTAIN_R = 50, MOUNTAIN_H = 180;

    public static void mountain(Pen p) {
        BlockState snow = b(Blocks.SNOW_BLOCK), stone = b(Blocks.STONE), deep = b(Blocks.DEEPSLATE), ice = b(Blocks.PACKED_ICE);
        Random r = new Random(11);
        for (int y = 0; y <= MOUNTAIN_H; y++) {
            double rad = MOUNTAIN_R * (1.0 - y / (double) MOUNTAIN_H);
            int ir = (int) Math.ceil(rad) + 1;
            for (int dx = -ir; dx <= ir; dx++)
                for (int dz = -ir; dz <= ir; dz++) {
                    double d = Math.sqrt(dx * dx + dz * dz);
                    if (d > rad || d < rad - 2.2) continue;
                    BlockState s = y > MOUNTAIN_H * 0.45 ? (r.nextInt(6) == 0 ? ice : snow) : (r.nextInt(5) == 0 ? deep : (y > 20 ? stone : snow));
                    p.set(dx, y, MOUNTAIN_Z + dz, s);
                }
        }
        p.fill(-2, MOUNTAIN_H, MOUNTAIN_Z - 2, 2, MOUNTAIN_H + 4, MOUNTAIN_Z + 2, b(Blocks.OCHRE_FROGLIGHT));
        p.fill(-1, MOUNTAIN_H + 5, MOUNTAIN_Z - 1, 1, MOUNTAIN_H + 6, MOUNTAIN_Z + 1, b(Blocks.SEA_LANTERN));
        p.set(0, MOUNTAIN_H + 7, MOUNTAIN_Z, LIGHT);
    }
}
