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
    public static final int ROT_Z = 248, ROT_R = 46;
    public static final int TERRACE_Z0 = ROT_Z + 48;
    /** Станции мини-игр (x, высота, z). */
    public static final int[][] STATIONS = {{-15, 1, ROT_Z}, {15, 1, ROT_Z}, {0, 1, ROT_Z - 15}};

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
        l.add(new Label(0.5, 20.5, F + 38, "Дальше: зал с ёлкой"));
        l.add(new Label(33.5, 5.0, F + 10.5, "Секретная комната! Автор: levvk7777"));
        l.add(new Label(0.5, 10.5, ROT_Z + 44, "Терраса"));
        l.add(new Label(STATIONS[0][0] + 0.5, 3.3, STATIONS[0][2] + 0.5, "Станция 1: Игрушки"));
        l.add(new Label(STATIONS[1][0] + 0.5, 3.3, STATIONS[1][2] + 0.5, "Станция 2: Гирлянды"));
        l.add(new Label(STATIONS[2][0] + 0.5, 3.3, STATIONS[2][2] + 0.5, "Станция 3: Мишура"));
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
                boolean arch = x >= -11 && x <= 10 && y <= 24;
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
        // призрачная стена с секретной комнатой (без столкновений)
        BlockState ghost = ModBlocks.GHOST_WALL.get().defaultBlockState();
        for (int z = F + 10; z <= F + 11; z++)
            for (int y = 1; y <= 2; y++) {
                p.set(29, y, z, ghost);
                p.set(30, y, z, ghost);
                p.air(31, y, z);
            }
        p.fill(31, 0, F + 8, 36, 0, F + 13, b(Blocks.SPRUCE_PLANKS));
        p.walls(31, 1, F + 8, 36, 4, F + 13, b(Blocks.DARK_OAK_PLANKS));
        p.fill(31, 5, F + 8, 36, 5, F + 13, b(Blocks.SPRUCE_PLANKS));
        for (int y = 1; y <= 2; y++)
            for (int z = F + 10; z <= F + 11; z++) p.air(31, y, z);
        p.set(34, 4, F + 10, b(Blocks.LANTERN).setValue(LanternBlock.HANGING, true));
        p.set(34, 3, F + 10, LIGHT);
        for (int i = 0; i < 6; i++) gift(p, 32 + (i % 3) * 2, F + 12 - (i / 3) * 3, r);
        p.set(35, 1, F + 9, b(Blocks.CAKE));

        // зал с ёлкой начинается сразу за холлом: без коридора и без стены
        for (int y = 1; y <= 24; y++)
            for (int x = -11; x <= 10; x++) {
                p.air(x, y, F + 41);
                p.air(x, y, F + 42);
            }
        for (int x = -11; x <= 10; x++)
            for (int z = F + 41; z <= F + 52; z++) p.set(x, 0, z, floor(x, z));
        for (int x = -2; x <= 1; x++)
            for (int z = F + 41; z <= F + 52; z++) p.set(x, 1, z, b(Blocks.RED_CARPET));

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
        for (int y = 1; y <= 24; y++)
            for (int x = -11; x <= 10; x++)
                for (int z = F + 42; z <= F + 52; z++) p.air(x, y, z);
        for (int x = -11; x <= 10; x++)
            for (int z = F + 42; z <= F + 52; z++) p.set(x, 0, z, floor(x, z));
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
        BlockState[] sc = {ModBlocks.STATION_TOYS.get().defaultBlockState(), ModBlocks.STATION_GARLAND.get().defaultBlockState(),
                ModBlocks.STATION_TINSEL.get().defaultBlockState()};
        for (int i = 0; i < 3; i++) {
            int x = STATIONS[i][0], z = STATIONS[i][2];
            for (int dx = -2; dx <= 2; dx++)
                for (int dz = -2; dz <= 2; dz++)
                    if (dx * dx + dz * dz <= 5) p.set(x + dx, 1, z + dz, ((dx + dz) & 1) == 0 ? b(Blocks.RED_CARPET) : b(Blocks.WHITE_CARPET));
            p.set(x, 1, z, sc[i]);
            for (int dy = 2; dy <= 4; dy++) p.air(x, dy, z);
            p.set(x, 4, z, LIGHT);
        }
        // терраса за залом
        for (int x = -22; x <= 22; x++)
            for (int z = cz + 47; z <= TERRACE_Z0 + 14; z++) {
                p.set(x, 0, z, b(Blocks.STONE_BRICKS));
                if (Math.hypot(x, z - cz) > R + 1.5)
                    p.set(x, 1, z, b(Blocks.SNOW).setValue(BlockStateProperties.LAYERS, 2));
            }
        for (int x = -22; x <= 22; x++) if (x < -2 || x > 1) p.set(x, 1, TERRACE_Z0 + 14, b(Blocks.STONE_BRICK_WALL));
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

    // ---------------------------------------------------------------- квест 1: комната конвейеров (справа)

    public static final int[] BELT_Z = {F + 7, F + 13, F + 19};
    public static final int INSTALL_X = 27, INSTALL_Z = F + 13;

    public static List<int[]> beltCells() {
        List<int[]> out = new ArrayList<>();
        for (int z : BELT_Z) for (int x = 14; x <= 26; x++) out.add(new int[]{x, z});
        return out;
    }

    public static List<Label> conveyorLabels() {
        List<Label> l = new ArrayList<>();
        l.add(new Label(20.5, 9.0, F + 11.5, "Забирайся по платформам вверх и найди 3 золотые детали"));
        l.add(new Label(INSTALL_X + 0.5, 6.5, INSTALL_Z + 0.5, "Сюда вставить детали"));
        return l;
    }

    private static double[] along(double[][] poly, double d) {
        double total = 0;
        double[] len = new double[poly.length];
        for (int i = 0; i < poly.length; i++) {
            double[] a = poly[i], c = poly[(i + 1) % poly.length];
            len[i] = Math.hypot(c[0] - a[0], c[1] - a[1]);
            total += len[i];
        }
        d = d % total;
        for (int i = 0; i < poly.length; i++) {
            if (d <= len[i]) {
                double[] a = poly[i], c = poly[(i + 1) % poly.length];
                double t = len[i] == 0 ? 0 : d / len[i];
                return new double[]{a[0] + (c[0] - a[0]) * t, a[1] + (c[1] - a[1]) * t};
            }
            d -= len[i];
        }
        return poly[0];
    }

    /** Паркур по спирали вдоль стен комнаты конвейеров. parts получает координаты трёх золотых деталей. */
    public static void conveyorQuest(Pen p, List<int[]> parts) {
        double[][] poly = {{14, F + 4}, {26, F + 4}, {26, F + 20}, {14, F + 20}, {14, F + 6}};
        for (int k = 0; k < 32; k++) {
            double[] pt = along(poly, 5.0 * (k + 1));
            int x = (int) Math.round(pt[0]), z = (int) Math.round(pt[1]);
            int y = Math.min(25, 1 + (int) (k * 0.8));
            BlockState s = (k % 4 == 3) ? b(Blocks.PACKED_ICE) : ((k & 1) == 0 ? b(Blocks.RED_WOOL) : b(Blocks.WHITE_WOOL));
            if (k % 3 == 2) p.fill(x, y, z, x + 1, y, z + 1, s);
            else p.fill(x - 1, y, z - 1, x + 1, y, z + 1, s);
            if (k == 8 || k == 18 || k == 28) {
                p.set(x, y + 1, z, b(Blocks.GOLD_BLOCK));
                parts.add(new int[]{x, y + 1, z});
            }
        }
        for (int y : new int[]{6, 12, 18, 24}) {
            p.set(20, y, F + 4, LIGHT);
            p.set(20, y, F + 20, LIGHT);
            p.set(14, y, F + 12, LIGHT);
            p.set(26, y, F + 12, LIGHT);
            p.set(20, y, F + 12, LIGHT);
        }
        for (int z : BELT_Z) p.set(INSTALL_X, 4, z, b(Blocks.HOPPER));
    }

    // ---------------------------------------------------------------- квест 2: комната гирлянд (слева)

    public static final int ROPE_X = -28;
    public static final int[] ROPE_ZS = {F + 3, F + 5, F + 7, F + 9, F + 11};
    public static final int TOP_Y = 26;
    public static final int POOL_X = -16, POOL_Z = F + 7;

    public static List<Label> garlandLabels() {
        List<Label> l = new ArrayList<>();
        l.add(new Label(ROPE_X + 0.5, 6.5, F + 7.5, "Верёвки: W / S, или A и D по очереди. Пробел: спрыгнуть"));
        l.add(new Label(-24.5, TOP_Y + 7.5, F + 6.0, "Вилка: возьмите вдвоём"));
        l.add(new Label(POOL_X + 0.5, 7.0, POOL_Z + 0.5, "Бассейн с розеткой: прыгайте вниз!"));
        return l;
    }

    public static List<Object[]> plugCells() {
        List<Object[]> out = new ArrayList<>();
        BlockState body = b(Blocks.LIGHT_GRAY_CONCRETE), prong = b(Blocks.IRON_BLOCK), cable = b(Blocks.BLACK_CONCRETE);
        for (int x = -26; x <= -24; x++)
            for (int y = TOP_Y + 1; y <= TOP_Y + 3; y++)
                for (int z = F + 5; z <= F + 6; z++) out.add(new Object[]{x, y, z, body});
        for (int z = F + 7; z <= F + 9; z++) {
            out.add(new Object[]{-26, TOP_Y + 2, z, prong});
            out.add(new Object[]{-24, TOP_Y + 2, z, prong});
        }
        for (int z = F + 2; z <= F + 4; z++) out.add(new Object[]{-25, TOP_Y + 1, z, cable});
        return out;
    }

    /** Убирает люстру (цепи мешают паркуру). */
    public static void removeChandelier(Pen p, int x, int z) {
        for (int y = 12; y <= 30; y++) p.air(x, y, z);
    }

    public static void permanentLights(Pen p, int x, int z) {
        p.set(x, 5, z, LIGHT);
        p.set(x, 10, z, LIGHT);
        p.set(x, 18, z, LIGHT);
    }

    public static void garlandQuest(Pen p) {
        BlockState rope = ModBlocks.ROPE.get().defaultBlockState();
        for (int z : ROPE_ZS)
            for (int y = 1; y <= TOP_Y + 2; y++) p.set(ROPE_X, y, z, rope);
        // верхняя площадка
        p.fill(-27, TOP_Y, F + 2, -24, TOP_Y, F + 13, b(Blocks.WHITE_WOOL));
        p.fill(-27, TOP_Y, F + 2, -27, TOP_Y, F + 13, b(Blocks.RED_WOOL));
        // вилка: корпус, два штыря, провод
        for (Object[] c : plugCells()) p.set((int) c[0], (int) c[1], (int) c[2], (BlockState) c[3]);
        // полоса препятствий
        for (int z = F + 14; z <= F + 20; z++) p.set(-25, TOP_Y, z, stripe(z));
        int pz = F + 20;
        p.fill(-22, TOP_Y, pz, -21, TOP_Y, pz + 1, b(Blocks.RED_WOOL));
        p.fill(-19, TOP_Y + 1, pz, -18, TOP_Y + 1, pz + 1, b(Blocks.WHITE_WOOL));
        p.fill(-16, TOP_Y + 1, pz, -15, TOP_Y + 1, pz + 1, b(Blocks.RED_WOOL));
        p.fill(-15, TOP_Y + 1, F + 16, -14, TOP_Y + 1, F + 17, b(Blocks.PACKED_ICE));
        p.fill(-15, TOP_Y + 1, F + 12, -14, TOP_Y + 1, F + 13, b(Blocks.PACKED_ICE));
        p.fill(-15, TOP_Y + 1, F + 8, -14, TOP_Y + 1, F + 9, b(Blocks.WHITE_WOOL));
        p.fill(-16, TOP_Y + 1, F + 2, -13, TOP_Y + 1, F + 5, b(Blocks.WHITE_WOOL));
        p.fill(-16, TOP_Y + 1, F + 2, -16, TOP_Y + 1, F + 5, b(Blocks.RED_WOOL));
        // бассейн 3x3 на полу, розетка на стенке
        p.fill(POOL_X - 2, 1, POOL_Z - 2, POOL_X + 2, 3, POOL_Z + 2, b(Blocks.WHITE_CONCRETE));
        p.fill(POOL_X - 1, 1, POOL_Z - 1, POOL_X + 1, 3, POOL_Z + 1, b(Blocks.WATER));
        p.set(POOL_X, 2, POOL_Z - 2, b(Blocks.REDSTONE_LAMP));
        for (int dx : new int[]{-2, 2})
            for (int dz : new int[]{-2, 2}) p.fill(POOL_X + dx, 4, POOL_Z + dz, POOL_X + dx, 6, POOL_Z + dz, b(Blocks.SEA_LANTERN));
        for (int[] l : new int[][]{{-20, 8, F + 12}, {-20, 16, F + 12}, {-20, 23, F + 12}, {-26, 22, F + 18}, {-16, 22, F + 18}, {-22, 29, F + 7}, {-18, 29, F + 14}})
            p.set(l[0], l[1], l[2], LIGHT);
    }

    // ---------------------------------------------------------------- гора Гринча

    public static final int MOUNTAIN_Z = 481, MOUNTAIN_R = 50, MOUNTAIN_H = 110, MB = -14;
    public static final int SUMMIT_Y = MB + MOUNTAIN_H;

    /** Гора с паркуром-спиралью и дверью на вершине. cps получает контрольные точки (x, y, z). */
    public static void mountain(Pen p, List<int[]> cps) {
        BlockState snow = b(Blocks.SNOW_BLOCK), stone = b(Blocks.STONE), deep = b(Blocks.DEEPSLATE), ice = b(Blocks.PACKED_ICE);
        Random r = new Random(11);
        for (int y = 0; y <= MOUNTAIN_H; y++) {
            double rad = MOUNTAIN_R * (1.0 - y / (double) MOUNTAIN_H);
            int ir = (int) Math.ceil(rad) + 1;
            for (int dx = -ir; dx <= ir; dx++)
                for (int dz = -ir; dz <= ir; dz++) {
                    double d = Math.sqrt(dx * dx + dz * dz);
                    if (d > rad || d < rad - 2.2) continue;
                    BlockState s2 = y > MOUNTAIN_H * 0.45 ? (r.nextInt(6) == 0 ? ice : snow) : (r.nextInt(5) == 0 ? deep : (y > 20 ? stone : snow));
                    p.set(dx, MB + y, MOUNTAIN_Z + dz, s2);
                }
        }
        for (int dx = -MOUNTAIN_R - 8; dx <= MOUNTAIN_R + 8; dx++)
            for (int dz = -MOUNTAIN_R - 8; dz <= MOUNTAIN_R + 8; dz++)
                if (dx * dx + dz * dz <= (MOUNTAIN_R + 8) * (MOUNTAIN_R + 8)) p.set(dx, MB, MOUNTAIN_Z + dz, snow);
        // вершина и дверь
        for (int dx = -9; dx <= 9; dx++)
            for (int dz = -9; dz <= 9; dz++)
                if (dx * dx + dz * dz <= 81) p.set(dx, SUMMIT_Y, MOUNTAIN_Z + dz, ((dx + dz) & 1) == 0 ? b(Blocks.POLISHED_DEEPSLATE) : b(Blocks.DEEPSLATE_TILES));
        int dz0 = 6;
        p.fill(-4, SUMMIT_Y + 1, MOUNTAIN_Z + dz0, 4, SUMMIT_Y + 8, MOUNTAIN_Z + dz0, b(Blocks.DEEPSLATE_BRICKS));
        p.fill(-2, SUMMIT_Y + 1, MOUNTAIN_Z + dz0, 2, SUMMIT_Y + 5, MOUNTAIN_Z + dz0, ModBlocks.GHOST_WALL.get().defaultBlockState());
        p.fill(-4, SUMMIT_Y + 9, MOUNTAIN_Z + dz0, 4, SUMMIT_Y + 9, MOUNTAIN_Z + dz0, b(Blocks.OCHRE_FROGLIGHT));
        p.set(-5, SUMMIT_Y + 1, MOUNTAIN_Z + dz0 - 1, b(Blocks.SEA_LANTERN));
        p.set(5, SUMMIT_Y + 1, MOUNTAIN_Z + dz0 - 1, b(Blocks.SEA_LANTERN));
        p.set(0, SUMMIT_Y + 1, MOUNTAIN_Z + dz0 + 1, LIGHT);
        // спираль платформ
        cps.add(new int[]{0, MB + 1, MOUNTAIN_Z - MOUNTAIN_R - 6});
        double th0 = -Math.PI / 2;
        for (int k = 0; k < MOUNTAIN_H; k++) {
            int y = MB + 1 + k;
            double rad = MOUNTAIN_R * (1.0 - (k + 1.0) / MOUNTAIN_H) + 2.0;
            double th = th0 + k * 0.06;
            int x = (int) Math.round(rad * Math.cos(th)), z = MOUNTAIN_Z + (int) Math.round(rad * Math.sin(th));
            if (k % 25 == 24) {
                p.fill(x - 2, y, z - 2, x + 2, y, z + 2, b(Blocks.POLISHED_ANDESITE));
                p.set(x - 2, y + 1, z - 2, b(Blocks.LANTERN));
                p.set(x + 2, y + 1, z + 2, b(Blocks.LANTERN));
                cps.add(new int[]{x, y + 1, z});
            } else if (k % 12 == 11) {
                p.fill(x, y, z, x + 1, y, z + 1, ice);
            } else if (k % 17 == 16) {
                p.set(x, y, z, stone);
            } else {
                p.fill(x, y, z, x + 1, y, z + 1, (k & 1) == 0 ? b(Blocks.RED_WOOL) : b(Blocks.WHITE_WOOL));
            }
        }
        p.fill(-2, SUMMIT_Y + 11, MOUNTAIN_Z + dz0, 2, SUMMIT_Y + 14, MOUNTAIN_Z + dz0, b(Blocks.OCHRE_FROGLIGHT));
        p.set(0, SUMMIT_Y + 15, MOUNTAIN_Z + dz0, LIGHT);
    }

    // ---------------------------------------------------------------- логово и туннель Гринча

    public static final int[][] TERMINALS = {{-11, 1, 12}, {11, 1, 12}, {0, 1, 34}};
    public static final int TUNNEL_Z0 = 42, TUNNEL_LEN = 300;

    public static void lair(Pen p) {
        BlockState tile = b(Blocks.DEEPSLATE_TILES), brick = b(Blocks.DEEPSLATE_BRICKS);
        for (int x = -16; x <= 16; x++)
            for (int z = -1; z <= 41; z++) {
                p.set(x, -1, z, tile);
                p.set(x, 0, z, tile);
                p.set(x, 21, z, brick);
                if (Math.abs(x) == 16 || z == -1 || z == 41)
                    for (int y = 1; y <= 20; y++) p.set(x, y, z, brick);
            }
        for (int x = -3; x <= 3; x++)
            for (int z = 2; z <= 8; z++) p.set(x, 0, z, b(Blocks.WATER));
        for (int x = -4; x <= 4; x++)
            for (int z = 20 - 4; z <= 20 + 4; z++)
                if (x * x + (z - 20) * (z - 20) <= 20) p.set(x, 0, z, b(Blocks.OBSIDIAN));
        for (int x = -12; x <= 12; x += 6)
            for (int z = 4; z <= 38; z += 6) {
                p.set(x, 20, z, b(Blocks.SEA_LANTERN));
                p.set(x, 12, z, LIGHT);
                p.set(x, 4, z, LIGHT);
            }
        for (int z = 6; z <= 36; z += 10)
            for (int sx : new int[]{-15, 15}) {
                p.set(sx, 8, z, b(Blocks.SEA_LANTERN));
                p.fill(sx, 9, z, sx, 14, z, b(Blocks.GREEN_WOOL));
            }
        BlockState[] term = {ModBlocks.TERMINAL.get().defaultBlockState(), ModBlocks.TERMINAL.get().defaultBlockState(), ModBlocks.TERMINAL.get().defaultBlockState()};
        for (int i = 0; i < 3; i++) p.set(TERMINALS[i][0], TERMINALS[i][1], TERMINALS[i][2], term[i]);
        for (int y = 1; y <= 6; y++)
            for (int x = -3; x <= 3; x++) p.air(x, y, 41);
    }

    public static List<Label> lairLabels() {
        List<Label> l = new ArrayList<>();
        for (int i = 0; i < 3; i++) l.add(new Label(TERMINALS[i][0] + 0.5, 3.3, TERMINALS[i][2] + 0.5, "Терминал " + (i + 1)));
        return l;
    }

    public static void doorBlocks(Pen p, boolean closed) {
        BlockState s = closed ? b(Blocks.IRON_BLOCK) : AIR;
        for (int y = 1; y <= 6; y++)
            for (int x = -3; x <= 3; x++) p.set(x, y, 41, s);
    }

    public static void tunnel(Pen p) {
        BlockState floorB = b(Blocks.POLISHED_BLACKSTONE), wall = b(Blocks.BLACKSTONE), ceil = b(Blocks.POLISHED_BLACKSTONE_BRICKS);
        int z1 = TUNNEL_Z0 + TUNNEL_LEN;
        for (int z = TUNNEL_Z0; z <= z1; z++) {
            for (int x = -8; x <= 8; x++) {
                p.set(x, -1, z, floorB);
                p.set(x, 0, z, floorB);
                p.set(x, 16, z, ceil);
            }
            for (int y = 1; y <= 15; y++) {
                p.set(-8, y, z, wall);
                p.set(8, y, z, wall);
            }
            if (z % 5 == 0) {
                p.set(-8, 4, z, b(Blocks.SEA_LANTERN));
                p.set(8, 4, z, b(Blocks.SEA_LANTERN));
                p.set(-8, 12, z, b(Blocks.SEA_LANTERN));
                p.set(8, 12, z, b(Blocks.SEA_LANTERN));
                p.set(0, 16, z, b(Blocks.SEA_LANTERN));
                p.set(-6, 8, z, LIGHT);
                p.set(6, 8, z, LIGHT);
                p.set(0, 12, z, LIGHT);
            }
        }
        for (int x = -8; x <= 8; x++)
            for (int y = 0; y <= 16; y++) p.set(x, y, z1 + 1, wall);
    }

    /** Лава на полу туннеля с каменными площадками для паркура (или обратно камень). */
    public static void lavaFloor(Pen p, int z0, int z1, boolean lava) {
        BlockState floorB = b(Blocks.POLISHED_BLACKSTONE), pad = b(Blocks.STONE_BRICKS), lv = b(Blocks.LAVA);
        for (int z = z0; z <= z1; z++) {
            int k = Math.round((z - z0) / 5f);
            int cz = z0 + 5 * k;
            int cx = Math.floorMod(k * 7919 + 13, 9) - 4;
            for (int x = -7; x <= 7; x++) {
                boolean landing = z < z0 + 4;
                boolean onPad = Math.abs(z - cz) <= 1 && Math.abs(x - cx) <= 1;
                p.set(x, 0, z, (lava && !landing && !onPad) ? lv : (lava ? pad : floorB));
            }
        }
    }
}
