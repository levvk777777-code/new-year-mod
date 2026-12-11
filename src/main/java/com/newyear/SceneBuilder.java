package com.newyear;

import java.util.Random;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Строит тёмный заснеженный лес, тропинку и серый замок со статуями. Координаты rel: x от центра, y от земли, z вдоль тропы. */
public class SceneBuilder {
    public static final int X_MIN = -55, X_MAX = 55, Z_MIN = -30, Z_MAX = 215;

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
    private static final BlockState PACKED = Blocks.PACKED_ICE.defaultBlockState();
    private static final BlockState BLUE = Blocks.BLUE_ICE.defaultBlockState();

    private final ServerLevel level;
    private final int ox, oy, oz;
    private final int cxMin, cxMax, czMin, czMax;
    private int cx, cz;
    private boolean finished;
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
        total = (cxMax - cxMin + 1) * (czMax - czMin + 1);
    }

    public boolean step() {
        if (cz > czMax) {
            if (!finished) {
                buildStructures();
                finished = true;
            }
            return true;
        }
        level.setChunkForced(cx, cz, true);
        buildChunk(cx, cz);
        done++;
        cx++;
        if (cx > cxMax) {
            cx = cxMin;
            cz++;
        }
        return false;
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
        for (int i = 1; i <= h; i++) level.setBlock(new BlockPos(x, oy + i, z), LOG, 2);
        int top = oy + h + 1;
        for (int y = top; y >= oy + 3; y--) {
            int t = top - y;
            int rad = Math.min(3, (t + 1) / 2);
            for (int dx = -rad; dx <= rad; dx++)
                for (int dz = -rad; dz <= rad; dz++) {
                    if (dx * dx + dz * dz > rad * rad + 1) continue;
                    if (dx == 0 && dz == 0 && y <= oy + h) continue;
                    leaf(x + dx, y, z + dz);
                }
        }
    }

    private void bush(int x, int z) {
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++)
                for (int y = 1; y <= 2; y++)
                    if (Math.abs(dx) + Math.abs(dz) < 3) leaf(x + dx, oy + y, z + dz);
    }

    private void buildChunk(int ccx, int ccz) {
        int x0 = Math.max(ccx * 16, ox + X_MIN), x1 = Math.min(ccx * 16 + 15, ox + X_MAX);
        int z0 = Math.max(ccz * 16, oz + Z_MIN), z1 = Math.min(ccz * 16 + 15, oz + Z_MAX);
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                int rx = x - ox, rz = z - oz;
                boolean forestZone = rz < PathMath.COURT_Z;
                int px = PathMath.centerXi(rz);
                boolean onPath = forestZone && Math.abs(rx - px) <= PathMath.HALF;
                boolean court = !forestZone && Math.abs(rx) <= 44;
                Random r = new Random(x * 341873128712L + z * 132897987541L);
                rel(rx, -2, rz, DIRT);
                rel(rx, -1, rz, DIRT);
                if (onPath || court) {
                    rel(rx, 0, rz, SNOW_BLOCK);
                } else {
                    rel(rx, 0, rz, GRASS);
                    rel(rx, 1, rz, Blocks.SNOW.defaultBlockState().setValue(BlockStateProperties.LAYERS, 1 + r.nextInt(3)));
                }
                boolean nearPath = forestZone && Math.abs(rx - px) <= 3;
                boolean treeZone = forestZone ? (rz <= 121 || Math.abs(rx) > 9) : !court;
                if (treeZone && !nearPath) {
                    double d = r.nextDouble();
                    if (d < 0.085) tree(x, z, 16 + r.nextInt(11));
                    else if (d < 0.115) bush(x, z);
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
    }

    private void branches() {
        Random r = new Random(777);
        int z = 8;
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
                    boolean gap = Math.abs(rx) <= 2 && ry <= 4;
                    if (!gap && r.nextInt(14) == 0) continue;
                    rel(rx, ry, rz, LEAF);
                }
    }

    private void lamps() {
        BlockState fence = Blocks.SPRUCE_FENCE.defaultBlockState();
        BlockState lantern = Blocks.LANTERN.defaultBlockState();
        int i = 0;
        for (int z = 6; z <= 118; z += 12) {
            int side = (i++ % 2 == 0) ? 3 : -3;
            int px = PathMath.centerXi(z);
            rel(px + side, 1, z, fence);
            rel(px + side, 2, z, fence);
            rel(px + side, 3, z, lantern);
        }
        for (int z = 133; z <= 151; z += 6) {
            for (int sx = -5; sx <= 5; sx += 10) {
                rel(sx, 1, z, fence);
                rel(sx, 2, z, fence);
                rel(sx, 3, z, fence);
                rel(sx, 4, z, lantern);
            }
        }
    }

    private void statue(int x, int z) {
        fill(x - 2, 1, z - 2, x + 2, 2, z + 2, BRICK);
        fill(x - 1, 3, z, x - 1, 7, z, PACKED);
        fill(x + 1, 3, z, x + 1, 7, z, PACKED);
        fill(x - 1, 8, z - 1, x + 1, 13, z + 1, BLUE);
        fill(x - 2, 12, z, x + 2, 13, z, PACKED);
        fill(x - 2, 8, z, x - 2, 11, z, PACKED);
        fill(x + 2, 8, z, x + 2, 11, z, PACKED);
        fill(x - 1, 14, z - 1, x + 1, 16, z + 1, PACKED);
        fill(x - 1, 17, z - 1, x + 1, 17, z + 1, BLUE);
        rel(x, 18, z, BLUE);
        rel(x, 19, z, BLUE);
        fill(x + 3, 3, z, x + 3, 19, z, BLUE);
        rel(x + 3, 20, z, Blocks.SEA_LANTERN.defaultBlockState());
    }

    private void statues() {
        int[][] pos = {{-9, 134}, {9, 134}, {-9, 146}, {9, 146}, {-20, 140}, {20, 140}, {-15, 153}, {15, 153}};
        for (int[] p : pos) statue(p[0], p[1]);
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

        // главный зал
        walls(-30, 1, f, 30, 30, f + 42, BRICK);
        pyramid(0, f + 21, 31, 22, 31, ROOF, 1);
        fill(-30, 15, f, 30, 16, f, TRIM);
        fill(-30, 1, f, 30, 2, f, FRAME);

        // угловые башни
        int[][] towers = {{-30, f}, {30, f}, {-30, f + 42}, {30, f + 42}};
        for (int[] t : towers) {
            walls(t[0] - 5, 1, t[1] - 5, t[0] + 5, 56, t[1] + 5, BRICK);
            fill(t[0] - 5, 1, t[1] - 5, t[0] + 5, 2, t[1] - 5, FRAME);
            int top = pyramid(t[0], t[1], 6, 6, 57, ROOF, 2);
            spire(t[0], top, t[1]);
        }

        // центральная башня
        walls(-10, 1, f + 17, 10, 72, f + 37, BRICK);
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
        rel(-7, 3, f - 1, Blocks.LANTERN.defaultBlockState());
        rel(6, 3, f - 1, Blocks.LANTERN.defaultBlockState());
        rel(-7, 1, f - 1, Blocks.SPRUCE_FENCE.defaultBlockState());
        rel(-7, 2, f - 1, Blocks.SPRUCE_FENCE.defaultBlockState());
        rel(6, 1, f - 1, Blocks.SPRUCE_FENCE.defaultBlockState());
        rel(6, 2, f - 1, Blocks.SPRUCE_FENCE.defaultBlockState());
    }
}
