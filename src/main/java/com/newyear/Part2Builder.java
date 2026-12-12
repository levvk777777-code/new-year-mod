package com.newyear;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/** Внутри замка, фабрика игрушек, арена гирлянд, терраса и гора. Координаты относительно кисти. */
public final class Part2Builder {
    private Part2Builder() {}

    public static final int F = PathMath.DOOR_Z;

    private static BlockState b(net.minecraft.world.level.block.Block block) {
        return block.defaultBlockState();
    }

    private static final BlockState WHITE = b(Blocks.WHITE_CONCRETE);
    private static final BlockState RED = b(Blocks.RED_CONCRETE);
    private static final BlockState LIGHT = b(Blocks.LIGHT);
    private static final BlockState FROG = b(Blocks.OCHRE_FROGLIGHT);
    private static final BlockState DEAD = b(Blocks.GRAY_CONCRETE);

    private static BlockState stripe(int i) {
        return (i & 1) == 0 ? WHITE : RED;
    }

    // ---------------------------------------------------------------- замок изнутри

    /** Клетки гирлянд внутри замка (сначала серые, потом загораются). */
    public static List<int[]> castleGarlands() {
        List<int[]> out = new ArrayList<>();
        for (int i = 0; i <= 12; i++) {
            int sag = (int) Math.round(2 * Math.sin(Math.PI * i / 12.0));
            out.add(new int[]{-28, 24 - sag, F + 1 + i});
            out.add(new int[]{28, 24 - sag, F + 1 + i});
        }
        for (int i = 0; i <= 20; i++) {
            int sag = (int) Math.round(2 * Math.sin(Math.PI * i / 20.0));
            out.add(new int[]{-28 + i, 22 - sag, F + 13});
            out.add(new int[]{8 + i, 22 - sag, F + 13});
        }
        return out;
    }

    public static void interior(Pen p) {
        Random r = new Random(2024);
        // пол
        for (int x = -29; x <= 29; x++)
            for (int z = F + 1; z <= F + 41; z++)
                p.set(x, 0, z, ((x + z) & 1) == 0 ? b(Blocks.WHITE_TERRACOTTA) : b(Blocks.RED_TERRACOTTA));

        // яркий свет с потолка
        for (int x = -24; x <= 24; x += 6)
            for (int z = F + 4; z <= F + 40; z += 6) {
                p.set(x, 29, z, LIGHT);
                p.set(x, 30, z, FROG);
            }

        // боковые комнаты и перегородки
        for (int y = 1; y <= 30; y++) {
            BlockState s = y <= 3 ? RED : WHITE;
            for (int z = F + 1; z <= F + 13; z++) {
                p.set(-7, y, z, s);
                p.set(6, y, z, s);
            }
            for (int x = -29; x <= -8; x++) p.set(x, y, F + 14, s);
            for (int x = 7; x <= 29; x++) p.set(x, y, F + 14, s);
        }
        for (int y = 1; y <= 8; y++)
            for (int z = F + 5; z <= F + 9; z++) {
                p.air(-7, y, z);
                p.air(6, y, z);
            }

        // овальный зал под ёлку
        for (int x = -29; x <= 29; x++)
            for (int z = F + 15; z <= F + 41; z++) {
                double dx = x / 26.0, dz = (z - (F + 28)) / 13.0;
                boolean inside = dx * dx + dz * dz <= 1.0 || (z <= F + 20 && Math.abs(x) <= 6) || (z >= F + 37 && Math.abs(x) <= 4);
                if (inside) continue;
                for (int y = 1; y <= 30; y++) p.set(x, y, z, stripe(x));
            }

        // площадка и ёлка без украшений
        int tz = F + 28;
        for (int x = -6; x <= 6; x++)
            for (int z = tz - 6; z <= tz + 6; z++)
                if (x * x + (z - tz) * (z - tz) <= 36) p.set(x, 1, z, (Math.abs(x) + Math.abs(z - tz)) % 2 == 0 ? RED : WHITE);
        BlockState log = b(Blocks.SPRUCE_LOG);
        BlockState leaf = b(Blocks.SPRUCE_LEAVES).setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true);
        p.fill(-1, 2, tz - 1, 1, 24, tz + 1, log);
        for (int y = 4; y <= 26; y++) {
            double rad = 9.0 * (27 - y) / 23.0;
            int ir = (int) Math.ceil(rad);
            for (int dx = -ir; dx <= ir; dx++)
                for (int dz = -ir; dz <= ir; dz++)
                    if (dx * dx + dz * dz <= rad * rad && !(Math.abs(dx) <= 1 && Math.abs(dz) <= 1 && y <= 24))
                        p.set(dx, y, tz + dz, leaf);
        }

        // станции мини-игр: красная, зелёная, жёлтая
        station(p, -14, 184, b(Blocks.RED_CONCRETE));
        station(p, 14, 184, b(Blocks.GREEN_CONCRETE));
        station(p, 9, 195, b(Blocks.YELLOW_CONCRETE));

        // конвейеры справа (стоят)
        for (int z : new int[]{F + 3, F + 7, F + 11}) {
            p.fill(9, 0, z, 27, 0, z, b(Blocks.GRAY_CONCRETE));
            p.fill(9, 0, z - 1, 27, 0, z - 1, b(Blocks.BLACK_CONCRETE));
            p.fill(9, 0, z + 1, 27, 0, z + 1, b(Blocks.BLACK_CONCRETE));
            p.fill(8, 1, z - 1, 8, 2, z + 1, b(Blocks.IRON_BLOCK));
            p.fill(28, 1, z - 1, 28, 2, z + 1, b(Blocks.IRON_BLOCK));
        }

        // украшения: леденцовые колонны
        int[][] canes = {{-6, F + 3}, {5, F + 3}, {-6, F + 11}, {5, F + 11}, {-28, F + 2}, {-28, F + 12}, {28, F + 2}, {28, F + 12}};
        for (int[] c : canes)
            for (int y = 1; y <= 9; y++) p.set(c[0], y, c[1], stripe(y));
        // подарки
        BlockState[] colors = {b(Blocks.RED_CONCRETE), b(Blocks.BLUE_CONCRETE), b(Blocks.GREEN_CONCRETE), b(Blocks.PURPLE_CONCRETE), b(Blocks.ORANGE_CONCRETE)};
        for (int i = 0; i < 26; i++) {
            int gx = -26 + r.nextInt(52), gz = F + 2 + r.nextInt(38);
            if (Math.abs(gx) <= 8 && gz < F + 28) continue;
            if (gz >= F + 15 && (gx * gx / 600.0 + (gz - (F + 28)) * (gz - (F + 28)) / 140.0) > 0.95) continue;
            if (Math.abs(gx) < 8 && Math.abs(gz - (F + 28)) < 8) continue;
            BlockState c1 = colors[r.nextInt(colors.length)];
            p.fill(gx, 1, gz, gx + 1, 2, gz + 1, c1);
            p.fill(gx, 2, gz, gx + 1, 2, gz, stripe(1) == WHITE ? b(Blocks.YELLOW_CONCRETE) : WHITE);
        }
        // леденцы на палочках
        for (int i = 0; i < 12; i++) {
            int gx = -26 + r.nextInt(52), gz = F + 2 + r.nextInt(38);
            if (Math.abs(gx) < 9 || (gz >= F + 15 && (gx * gx / 600.0 + (gz - (F + 28)) * (gz - (F + 28)) / 140.0) > 0.95)) continue;
            p.fill(gx, 1, gz, gx, 3, gz, b(Blocks.BIRCH_FENCE));
            p.fill(gx, 4, gz, gx + 1, 5, gz + 1, colors[r.nextInt(colors.length)]);
        }
        // серые (неработающие) гирлянды
        for (int[] g : castleGarlands()) p.set(g[0], g[1], g[2], DEAD);

        // дверь на террасу в задней стене и сама терраса
        for (int y = 1; y <= 8; y++)
            for (int x = -3; x <= 2; x++) p.air(x, y, F + 42);
        for (int x = -22; x <= 22; x++)
            for (int z = F + 43; z <= F + 56; z++) {
                p.set(x, 0, z, b(Blocks.STONE_BRICKS));
                p.set(x, 1, z, b(Blocks.SNOW).setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LAYERS, 2));
            }
        for (int x = -22; x <= 22; x++) p.set(x, 1, F + 56, b(Blocks.STONE_BRICK_WALL));
        for (int z = F + 43; z <= F + 56; z++) {
            p.set(-22, 1, z, b(Blocks.STONE_BRICK_WALL));
            p.set(22, 1, z, b(Blocks.STONE_BRICK_WALL));
        }
        for (int[] l : new int[][]{{-22, F + 56}, {22, F + 56}, {-22, F + 44}, {22, F + 44}}) {
            p.set(l[0], 2, l[1], b(Blocks.STONE_BRICK_WALL));
            p.set(l[0], 3, l[1], b(Blocks.LANTERN));
        }
    }

    private static void station(Pen p, int x, int z, BlockState c) {
        p.fill(x, 1, z, x, 1, z, c);
        p.set(x, 2, z, b(Blocks.LECTERN));
        p.set(x, 3, z, b(Blocks.SEA_LANTERN));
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
                p.set(x, 0, z, ((x / 2 + z / 2) & 1) == 0 ? b(Blocks.LIGHT_GRAY_CONCRETE) : b(Blocks.WHITE_CONCRETE));
                p.set(x, 24, z, b(Blocks.SPRUCE_PLANKS));
            }
        for (int y = 1; y <= 23; y++) {
            BlockState s = (y % 6 < 3) ? RED : WHITE;
            for (int x = -41; x <= 41; x++) {
                p.set(x, y, -1, s);
                p.set(x, y, 61, s);
            }
            for (int z = 0; z <= 60; z++) {
                p.set(-41, y, z, s);
                p.set(41, y, z, s);
            }
        }
        for (int x = -36; x <= 36; x += 8)
            for (int z = 4; z <= 56; z += 8) {
                p.set(x, 22, z, LIGHT);
                p.set(x, 23, z, FROG);
            }
        // конвейеры стоят
        for (int[] c : beltCells()) p.set(c[0], 0, c[1], DEAD);
        for (int bx : new int[]{-30, 0, 30}) {
            p.fill(bx - 2, 1, 53, bx + 2, 3, 55, b(Blocks.IRON_BLOCK));
            p.fill(bx - 2, 1, 19, bx + 2, 2, 21, b(Blocks.IRON_BLOCK));
        }
        // паркур
        p.fill(-2, 0, 6, 2, 0, 10, b(Blocks.PACKED_ICE));
        leg(p, 0, 0, 8, 0, 8, 28);
        leg(p, 0, 8, 28, -30, 10, 44);
        leg(p, 0, 8, 28, 30, 10, 44);
        leg(p, 0, 8, 28, 0, 14, 56);
        for (int[] part : FACTORY_PARTS) p.set(part[0], part[1], part[2], b(Blocks.GOLD_BLOCK));
        // главный конвейер у входа: три гнезда
        p.fill(-3, 1, 14, 3, 2, 18, b(Blocks.IRON_BLOCK));
        for (int x = -1; x <= 1; x++) p.set(x, 3, 16, b(Blocks.HOPPER));
        // украшения
        for (int x : new int[]{-38, 38})
            for (int z = 5; z <= 55; z += 10)
                for (int y = 1; y <= 8; y++) p.set(x, y, z, stripe(y));
    }

    // ---------------------------------------------------------------- арена гирлянд

    public static final int ROPE_Z = 6;
    public static final int[] ROPE_X = {-8, -4, 0, 4, 8};
    public static final int TOP_Y = 40;

    public static List<int[]> garlandCells2() {
        List<int[]> out = new ArrayList<>();
        for (int i = 1; i <= 69; i++) {
            int sag = (int) Math.round(2 * Math.sin(Math.PI * ((i % 14) / 14.0)));
            out.add(new int[]{-19, 52 - sag, i});
            out.add(new int[]{19, 52 - sag, i});
            out.add(new int[]{-19, 46 - sag, i});
            out.add(new int[]{19, 46 - sag, i});
        }
        return out;
    }

    public static void garland(Pen p) {
        for (int x = -20; x <= 20; x++)
            for (int z = 0; z <= 70; z++) {
                p.set(x, 0, z, ((x + z) & 1) == 0 ? b(Blocks.WHITE_TERRACOTTA) : b(Blocks.RED_TERRACOTTA));
                p.set(x, 60, z, b(Blocks.SPRUCE_PLANKS));
            }
        for (int y = 1; y <= 59; y++) {
            BlockState s = (y % 8 < 4) ? RED : WHITE;
            for (int x = -21; x <= 21; x++) {
                p.set(x, y, -1, s);
                p.set(x, y, 71, s);
            }
            for (int z = 0; z <= 70; z++) {
                p.set(-21, y, z, s);
                p.set(21, y, z, s);
            }
        }
        for (int y = 8; y <= 56; y += 12)
            for (int x = -16; x <= 16; x += 8)
                for (int z = 4; z <= 68; z += 8) p.set(x, y, z, LIGHT);
        for (int x = -16; x <= 16; x += 8)
            for (int z = 4; z <= 68; z += 8) p.set(x, 58, z, FROG);

        // верёвки
        for (int rx : ROPE_X)
            for (int y = 1; y <= TOP_Y + 2; y++) p.set(rx, y, ROPE_Z, ModBlocks.ROPE.get().defaultBlockState());
        // верхняя площадка и вилка
        p.fill(-14, TOP_Y, 7, 14, TOP_Y, 13, b(Blocks.WHITE_WOOL));
        p.fill(-14, TOP_Y, 7, 14, TOP_Y, 7, b(Blocks.RED_WOOL));
        p.fill(-1, TOP_Y + 1, 10, 1, TOP_Y + 2, 10, b(Blocks.COPPER_BLOCK));
        // полоса препятствий
        for (int z = 14; z <= 24; z++) p.set(0, TOP_Y, z, stripe(z));
        for (int z : new int[]{27, 31, 35, 39}) p.fill(-1, TOP_Y, z, 0, TOP_Y, z + 1, stripe(z));
        for (int z = 42; z <= 50; z++) p.fill(-1, TOP_Y, z, 1, TOP_Y, z, b(Blocks.PACKED_ICE));
        int[] stepZ = {53, 56, 59, 62};
        for (int i = 0; i < stepZ.length; i++) p.fill(-1, TOP_Y + 1 + i, stepZ[i], 1, TOP_Y + 1 + i, stepZ[i] + 1, stripe(i));
        // бассейн 3x3 с розеткой
        p.fill(-4, TOP_Y + 3, 64, 4, TOP_Y + 4, 70, b(Blocks.WHITE_CONCRETE));
        p.fill(-4, TOP_Y + 5, 64, 4, TOP_Y + 5, 70, b(Blocks.WHITE_CONCRETE));
        p.fill(-1, TOP_Y + 3, 66, 1, TOP_Y + 5, 68, b(Blocks.WATER));
        p.set(0, TOP_Y + 4, 69, b(Blocks.REDSTONE_LAMP));
        // тёмные гирлянды
        for (int[] g : garlandCells2()) p.set(g[0], g[1], g[2], DEAD);
    }

    // ---------------------------------------------------------------- гора

    public static final int MOUNTAIN_Z = 320, MOUNTAIN_R = 70, MOUNTAIN_H = 160;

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
        // огонёк на вершине
        p.fill(-2, MOUNTAIN_H, MOUNTAIN_Z - 2, 2, MOUNTAIN_H + 4, MOUNTAIN_Z + 2, b(Blocks.OCHRE_FROGLIGHT));
        p.fill(-1, MOUNTAIN_H + 5, MOUNTAIN_Z - 1, 1, MOUNTAIN_H + 6, MOUNTAIN_Z + 1, b(Blocks.SEA_LANTERN));
        p.set(0, MOUNTAIN_H + 7, MOUNTAIN_Z, LIGHT);
    }
}
