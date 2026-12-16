package com.newyear;

import java.util.Random;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Строит тёмный заснеженный лес, тропинку и серый замок со статуями. Координаты rel: x от центра, y от земли, z вдоль тропы. */
public class SceneBuilder {
    public static final int X_MIN = -80, X_MAX = 80, Z_MIN = 20, Z_MAX = 440;

    private static final BlockState LOG = Blocks.SPRUCE_LOG.defaultBlockState();
    private static final BlockState LOG_X = LOG.setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
    private static final BlockState LEAF = Blocks.SPRUCE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
    private static final BlockState DIRT = Blocks.DIRT.defaultBlockState();
    private static final BlockState SNOW_BLOCK = Blocks.SNOW_BLOCK.defaultBlockState();
    private static final BlockState GRASS = Blocks.GRASS_BLOCK.defaultBlockState().setValue(BlockStateProperties.SNOWY, true);
    private static final BlockState BRICK = Blocks.STONE_BRICKS.defaultBlockState();
    private static final BlockState ROOF = Blocks.DEEPSLATE_TILES.defaultBlockState();
    private static final BlockState FRAME = Blocks.DEEPSLATE_BRICKS.defaultBlockState();
    private static final BlockState TRIM = Blocks.POLISHED_ANDESITE.defaultBlockState();
    private static final BlockState PLANK = Blocks.OAK_PLANKS.defaultBlockState();
    private static final BlockState LIGHT = Blocks.LIGHT.defaultBlockState();
    private static final BlockState PANE = Blocks.GLASS_PANE.defaultBlockState()
            .setValue(BlockStateProperties.EAST, true).setValue(BlockStateProperties.WEST, true);
    private static final BlockState BUSH = Blocks.SWEET_BERRY_BUSH.defaultBlockState();
    private static final BlockState VINE = Blocks.VINE.defaultBlockState()
            .setValue(VineBlock.NORTH, true).setValue(VineBlock.SOUTH, true)
            .setValue(VineBlock.EAST, true).setValue(VineBlock.WEST, true);
    private static final BlockState POST = Blocks.SPRUCE_LOG.defaultBlockState();
    private static final BlockState PACKED = Blocks.PACKED_ICE.defaultBlockState();
    private static final BlockState BLUE = Blocks.BLUE_ICE.defaultBlockState();

    private static final BlockState MOSSY = Blocks.MOSSY_STONE_BRICKS.defaultBlockState();
    private static final BlockState CRACKED = Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
    private static final BlockState ANDESITE = Blocks.ANDESITE.defaultBlockState();
    private static final BlockState COBBLE = Blocks.COBBLESTONE.defaultBlockState();
    private static final BlockState MOSSY_COBBLE = Blocks.MOSSY_COBBLESTONE.defaultBlockState();

    private final Random pal = new Random(4242);
    private final ServerLevel level;
    private final int ox, oy, oz;
    private final int cxMin, cxMax, czMin, czMax;
    private int cx, cz;
    private boolean finished;
    private int phase = 0;
    private final boolean needClear;
    public final int total;
    public int done;

    public SceneBuilder(ServerLevel level, int ox, int oy, int oz) {
        this.level = level;
        this.ox = ox;
        this.oy = oy;
        this.oz = oz;
        cxMin = (ox + X_MIN) >> 4;
        cxMax = (ox + X_MAX) >> 4;
        czMin = (oz + Z_MIN) >> 4;
        czMax = (oz + Z_MAX) >> 4;
        cx = cxMin;
        cz = czMin;
        needClear = !level.getBlockState(new BlockPos(ox + X_MIN, oy - 2, oz + Z_MIN)).isAir();
        total = (cxMax - cxMin + 1) * (czMax - czMin + 1) * (needClear ? 2 : 1);
    }

    public boolean step() {
        if (phase == 0 && !needClear) phase = 1;
        if (cz > czMax) {
            if (phase == 0) {
                phase = 1;
                cx = cxMin;
                cz = czMin;
                return false;
            }
            if (!finished) {
                buildStructures();
                purgeItems();
                finished = true;
            }
            return true;
        }
        level.setChunkForced(cx, cz, true);
        if (phase == 0) clearChunk(cx, cz);
        else buildChunk(cx, cz);
        done++;
        cx++;
        if (cx > cxMax) {
            cx = cxMin;
            cz++;
        }
        return false;
    }

    /** Стирает остатки прошлой постройки, чтобы ничего не висело в воздухе (например, фонари без опоры). */
    private void clearChunk(int ccx, int ccz) {
        int x0 = Math.max(ccx * 16, ox + X_MIN), x1 = Math.min(ccx * 16 + 15, ox + X_MAX);
        int z0 = Math.max(ccz * 16, oz + Z_MIN), z1 = Math.min(ccz * 16 + 15, oz + Z_MAX);
        BlockState air = Blocks.AIR.defaultBlockState();
        for (int x = x0; x <= x1; x++)
            for (int z = z0; z <= z1; z++)
                for (int y = -22; y <= 110; y++)
                    level.setBlock(new BlockPos(x, oy + y, z), air, 2);
    }

    /** Убираем выпавшие когда-то предметы (например, фонари) из зоны сцены. */
    private void purgeItems() {
        AABB box = new AABB(ox + X_MIN, oy - 10, oz + Z_MIN, ox + X_MAX, oy + 140, oz + Z_MAX);
        for (ItemEntity it : level.getEntitiesOfClass(ItemEntity.class, box)) it.discard();
    }

    public void release() {
        for (int x = cxMin; x <= cxMax; x++)
            for (int z = czMin; z <= czMax; z++)
                level.setChunkForced(x, z, false);
    }

    private void rel(int rx, int ry, int rz, BlockState s) {
        level.setBlock(new BlockPos(ox + rx, oy + ry, oz + rz), s, 2);
    }

    private void fill(int x1, int y1, int z1, int x2, int y2, int z2, BlockState s) {
        for (int x = x1; x <= x2; x++)
            for (int y = y1; y <= y2; y++)
                for (int z = z1; z <= z2; z++)
                    rel(x, y, z, s);
    }

    private void walls(int x1, int y1, int z1, int x2, int y2, int z2, BlockState s) {
        for (int x = x1; x <= x2; x++)
            for (int y = y1; y <= y2; y++)
                for (int z = z1; z <= z2; z++)
                    if (x == x1 || x == x2 || z == z1 || z == z2)
                        rel(x, y, z, s);
    }

    private void leaf(int x, int y, int z) {
        BlockPos p = new BlockPos(x, y, z);
        if (level.getBlockState(p).isAir()) level.setBlock(p, LEAF, 2);
    }

    private void tree(int x, int z, int h) {
        tree(x, z, h, 0);
    }

    private void tree(int x, int z, int h, int gy) {
        int b0 = oy + gy;
        for (int i = 1; i <= h; i++) level.setBlock(new BlockPos(x, b0 + i, z), LOG, 2);
        int top = b0 + h + 1;
        for (int y = top; y >= b0 + 3; y--) {
            int t = top - y;
            int rad = Math.min(3, (t + 1) / 2);
            for (int dx = -rad; dx <= rad; dx++)
                for (int dz = -rad; dz <= rad; dz++) {
                    if (dx * dx + dz * dz > rad * rad + 1) continue;
                    if (dx == 0 && dz == 0 && y <= b0 + h) continue;
                    leaf(x + dx, y, z + dz);
                }
        }
    }

    private void bush(int x, int z, int gy) {
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++)
                for (int y = 1; y <= 2; y++)
                    if (Math.abs(dx) + Math.abs(dz) < 3) leaf(x + dx, oy + gy + y, z + dz);
    }

    private void buildChunk(int ccx, int ccz) {
        int x0 = Math.max(ccx * 16, ox + X_MIN), x1 = Math.min(ccx * 16 + 15, ox + X_MAX);
        int z0 = Math.max(ccz * 16, oz + Z_MIN), z1 = Math.min(ccz * 16 + 15, oz + Z_MAX);
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                int rx = x - ox, rz = z - oz;
                boolean forestZone = rz < PathMath.COURT_Z;
                boolean far = rz >= PathMath.FAR_Z0;
                int px = PathMath.centerXi(rz);
                int fpx = far ? PathMath.farCenterXi(rz) : 0;
                boolean onPath = (forestZone && Math.abs(rx - px) <= PathMath.HALF)
                        || (far && Math.abs(rx - fpx) <= PathMath.HALF);
                boolean court = !forestZone && !far && Math.abs(rx) <= 52;
                Random r = new Random(x * 341873128712L + z * 132897987541L);
                int gy = PathMath.groundY(rz);
                for (int dy = gy - 4; dy <= gy - 1; dy++) rel(rx, dy, rz, DIRT);
                if (onPath || court) {
                    rel(rx, gy, rz, SNOW_BLOCK);
                } else {
                    rel(rx, gy, rz, GRASS);
                    rel(rx, gy + 1, rz, Blocks.SNOW.defaultBlockState().setValue(BlockStateProperties.LAYERS, 1 + r.nextInt(3)));
                }
                boolean nearPath = (forestZone && Math.abs(rx - px) <= 3) || (far && Math.abs(rx - fpx) <= 3);
                boolean treeZone = far || (forestZone ? (rz <= 121 || Math.abs(rx) > 9) : !court);
                if (treeZone && !nearPath) {
                    double d = r.nextDouble();
                    if (d < 0.085) tree(x, z, far ? 6 + r.nextInt(5) : 16 + r.nextInt(11), gy);
                    else if (d < 0.115) bush(x, z, gy);
                }
            }
        }
    }

    private void buildStructures() {
        branches();
        wall();
        lamps();
        statues();
        castle();
        Part2Builder.interior(new Pen(level, ox, oy, oz));
    }

    private void branches() {
        Random r = new Random(777);
        int z = PathMath.START_Z + 8;
        while (z <= 112) {
            int side = r.nextBoolean() ? 1 : -1;
            int px = PathMath.centerXi(z);
            tree(ox + px + side * 4, oz + z, 20);
            rel(px + side * 3, 3, z, LOG_X);
            rel(px + side * 2, 3, z, LOG_X);
            rel(px + side * 2, 4, z, LEAF);
            rel(px + side * 2, 3, z + 1, LEAF);
            rel(px + side * 2, 3, z - 1, LEAF);
            rel(px + side * 1, 4, z, LEAF);
            z += 6 + r.nextInt(5);
        }
    }

    private void wall() {
        Random r = new Random(5);
        for (int rz = PathMath.WALL_Z; rz < PathMath.COURT_Z; rz++)
            for (int rx = -8; rx <= 8; rx++)
                for (int ry = 1; ry <= 14; ry++) {
                    if (ry >= 11 && Math.abs(rx) > 6) continue;
                    if (ry >= 13 && Math.abs(rx) > 4) continue;
                    boolean gap = Math.abs(rx) <= 1 && ry <= 3;
                    rel(rx, ry, rz, gap ? ModBlocks.SOFT_LEAVES.get().defaultBlockState() : LEAF);
                }
    }

    private void clearLeaves(int rx, int rz) {
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++)
                for (int y = 2; y <= 5; y++) {
                    BlockPos p = new BlockPos(ox + rx + dx, oy + y, oz + rz + dz);
                    if (level.getBlockState(p).is(BlockTags.LEAVES)) level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
                }
    }

    private void lamps() {
        BlockState lantern = Blocks.LANTERN.defaultBlockState();
        int i = 0;
        for (int z = PathMath.START_Z + 6; z <= 118; z += 12) {
            int side = (i++ % 2 == 0) ? 3 : -3;
            int px = PathMath.centerXi(z) + side;
            rel(px, 1, z, POST);
            rel(px, 2, z, lantern);
            clearLeaves(px, z);
        }
        for (int z = 133; z <= 151; z += 6) {
            for (int sx = -5; sx <= 5; sx += 10) {
                rel(sx, 1, z, POST);
                rel(sx, 2, z, POST);
                rel(sx, 3, z, POST);
                rel(sx, 4, z, lantern);
            }
        }
        i = 0;
        for (int z = PathMath.FAR_Z0 + 8; z <= PathMath.FAR_Z1 - 4; z += 12) {
            int side = (i++ % 2 == 0) ? 3 : -3;
            int px = PathMath.farCenterXi(z) + side;
            int gy = PathMath.groundY(z);
            rel(px, gy + 1, z, POST);
            rel(px, gy + 2, z, lantern);
        }
    }

    private static BlockState ice(char c) {
        switch (c) {
            case '0': return BLUE;
            case '1': return PACKED;
            case '2': return Blocks.ICE.defaultBlockState();
            case '3': return SNOW_BLOCK;
            case '4': return Blocks.CALCITE.defaultBlockState();
            default: return Blocks.SEA_LANTERN.defaultBlockState();
        }
    }

    /** Ледяная статуя: настоящий командный блок 16x16x16, один пиксель текстуры равен одному блоку. */
    private void commandBlockStatue(int cx, int cz) {
        int x0 = cx - 8, z0 = cz - 8;
        for (int lx = 0; lx < 16; lx++)
            for (int ly = 0; ly < 16; ly++)
                for (int lz = 0; lz < 16; lz++) {
                    BlockState st;
                    if (lz == 0) st = ice(CommandBlockArt.FRONT[15 - ly].charAt(15 - lx));
                    else if (lz == 15) st = ice(CommandBlockArt.BACK[15 - ly].charAt(lx));
                    else if (lx == 15) st = ice(CommandBlockArt.SIDE[15 - ly].charAt(15 - lz));
                    else if (lx == 0) st = ice(CommandBlockArt.SIDE[15 - ly].charAt(lz));
                    else if (ly == 15) st = ice(CommandBlockArt.SIDE[lz].charAt(lx));
                    else st = PACKED;
                    rel(x0 + lx, 1 + ly, z0 + lz, st);
                }
    }

    private void statues() {
        int[][] pos = {{-16, 140}, {16, 140}, {-34, 146}, {34, 146}};
        for (int[] p : pos) commandBlockStatue(p[0], p[1]);
    }

    private BlockState pick(int y) {
        double d = pal.nextDouble();
        double m = y <= 8 ? 0.38 : 0.20;
        if (d < m) return MOSSY;
        d -= m;
        if (d < 0.14) return CRACKED;
        d -= 0.14;
        if (d < 0.07) return ANDESITE;
        return BRICK;
    }

    private void wallsPal(int x1, int y1, int z1, int x2, int y2, int z2) {
        for (int x = x1; x <= x2; x++)
            for (int y = y1; y <= y2; y++)
                for (int z = z1; z <= z2; z++)
                    if (x == x1 || x == x2 || z == z1 || z == z2)
                        rel(x, y, z, pick(y));
    }

    private int pyramid(int cx, int cz, int hx, int hz, int y, BlockState s, int per) {
        while (hx >= 0 && hz >= 0) {
            for (int k = 0; k < per; k++) {
                fill(cx - hx, y, cz - hz, cx + hx, y, cz + hz, s);
                y++;
            }
            hx--;
            hz--;
        }
        return y;
    }

    private void spire(int cx, int y, int cz) {
        rel(cx, y, cz, TRIM);
        for (int i = 1; i <= 4; i++) rel(cx, y + i, cz, Blocks.END_ROD.defaultBlockState());
    }

    /** Окно 3x6 со стеклянными панелями, переплётом и тёплым светом изнутри. */
    private void window(int x, int y, int z) {
        fill(x - 1, y - 1, z, x + 3, y + 6, z, FRAME);
        for (int dx = 0; dx <= 2; dx++) {
            for (int dy = 0; dy <= 5; dy++) {
                boolean bar = dx == 1 || dy == 3;
                if (!bar) {
                    rel(x + dx, y + dy, z, PANE);
                    rel(x + dx, y + dy, z + 1, LIGHT);
                }
            }
        }
        fill(x, y, z + 2, x + 2, y + 5, z + 2, PLANK);
    }

    private void castle() {
        int f = PathMath.DOOR_Z;

        // главный зал: смесь камня, мха и трещин
        wallsPal(-30, 1, f, 30, 30, f + 42);
        pyramid(0, f + 21, 31, 22, 31, ROOF, 1);
        fill(-30, 15, f, 30, 16, f, TRIM);
        for (int x = -30; x <= 30; x++)
            for (int y = 1; y <= 3; y++) {
                double d = pal.nextDouble();
                rel(x, y, f, d < 0.45 ? MOSSY_COBBLE : (d < 0.8 ? COBBLE : FRAME));
            }
        for (int px : new int[]{-18, -12, 13, 19}) {
            fill(px, 1, f - 1, px, 30, f - 1, TRIM);
            fill(px, 1, f - 1, px, 2, f - 1, FRAME);
        }

        // угловые башни: пояса, угловые колонны, мох внизу
        int[][] towers = {{-30, f}, {30, f}, {-30, f + 42}, {30, f + 42}};
        for (int[] t : towers) {
            wallsPal(t[0] - 5, 1, t[1] - 5, t[0] + 5, 56, t[1] + 5);
            for (int y : new int[]{18, 30, 42, 54}) walls(t[0] - 5, y, t[1] - 5, t[0] + 5, y, t[1] + 5, TRIM);
            for (int dx = -5; dx <= 5; dx += 10)
                for (int dz = -5; dz <= 5; dz += 10)
                    fill(t[0] + dx, 1, t[1] + dz, t[0] + dx, 56, t[1] + dz, FRAME);
            int top = pyramid(t[0], t[1], 6, 6, 57, ROOF, 2);
            spire(t[0], top, t[1]);
        }

        // центральная башня
        wallsPal(-10, 1, f + 17, 10, 72, f + 37);
        for (int y : new int[]{44, 50, 71}) walls(-10, y, f + 17, 10, y, f + 37, TRIM);
        for (int dx = -10; dx <= 10; dx += 20)
            for (int dz = 17; dz <= 37; dz += 20)
                fill(dx, 1, f + dz, dx, 72, f + dz, FRAME);
        int ktop = pyramid(0, f + 27, 11, 11, 73, ROOF, 2);
        spire(0, ktop, f + 27);

        // окна
        int[] leftX = {-22, -16, -10};
        int[] rightX = {9, 15, 21};
        for (int y : new int[]{8, 18}) {
            for (int x : leftX) window(x, y, f);
            for (int x : rightX) window(x, y, f);
        }
        for (int[] t : new int[][]{{-30, f}, {30, f}}) {
            for (int y : new int[]{10, 22, 34, 46}) window(t[0] - 1, y, t[1] - 5);
        }
        for (int y : new int[]{56, 64}) {
            for (int x : new int[]{-8, -2, 4}) window(x, y, f + 17);
        }

        // большая дверь
        fill(-6, 1, f, -5, 13, f, TRIM);
        fill(4, 1, f, 5, 13, f, TRIM);
        fill(-6, 12, f, 5, 13, f, TRIM);
        fill(-4, 1, f, 3, 11, f, Blocks.DARK_OAK_PLANKS.defaultBlockState());
        fill(0, 1, f, 0, 11, f, Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState());
        rel(-7, 2, f - 1, Blocks.LANTERN.defaultBlockState());
        rel(6, 2, f - 1, Blocks.LANTERN.defaultBlockState());
        rel(-7, 1, f - 1, POST);
        rel(6, 1, f - 1, POST);
    }
}
