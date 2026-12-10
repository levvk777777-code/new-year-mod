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

/** Строит заснеженный лес, тропинку и замок кусками (по одному чанку за шаг). */
public class SceneBuilder {
    public static final int X_MIN = -45, X_MAX = 45, Z_MIN = -12, Z_MAX = 215;

    private static final BlockState LOG = Blocks.SPRUCE_LOG.defaultBlockState();
    private static final BlockState LOG_X = LOG.setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
    private static final BlockState LEAF = Blocks.SPRUCE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
    private static final BlockState DIRT = Blocks.DIRT.defaultBlockState();
    private static final BlockState SNOW_BLOCK = Blocks.SNOW_BLOCK.defaultBlockState();
    private static final BlockState GRASS = Blocks.GRASS_BLOCK.defaultBlockState().setValue(BlockStateProperties.SNOWY, true);
    private static final BlockState BRICK = Blocks.STONE_BRICKS.defaultBlockState();
    private static final BlockState ROOF = Blocks.RED_NETHER_BRICKS.defaultBlockState();
    private static final BlockState GLOW = Blocks.OCHRE_FROGLIGHT.defaultBlockState();
    private static final BlockState FRAME = Blocks.DARK_OAK_PLANKS.defaultBlockState();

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

    /** @return true когда всё построено */
    public boolean step() {
        if (cz > czMax) {
            if (!finished) {
                buildStructures();
                finished = true;
            }
            return true;
        }
        buildChunk(cx, cz);
        done++;
        cx++;
        if (cx > cxMax) {
            cx = cxMin;
            cz++;
        }
        return false;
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

    private void buildChunk(int ccx, int ccz) {
        int x0 = Math.max(ccx * 16, ox + X_MIN), x1 = Math.min(ccx * 16 + 15, ox + X_MAX);
        int z0 = Math.max(ccz * 16, oz + Z_MIN), z1 = Math.min(ccz * 16 + 15, oz + Z_MAX);
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                int rx = x - ox, rz = z - oz;
                boolean forestZone = rz < 127;
                int px = PathMath.centerXi(rz);
                boolean onPath = forestZone && Math.abs(rx - px) <= PathMath.HALF;
                boolean court = !forestZone && Math.abs(rx) <= 28;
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
                boolean treeZone = forestZone ? rz <= 121 : !court;
                if (treeZone && !nearPath && r.nextDouble() < 0.06) {
                    tree(x, z, 7 + r.nextInt(7));
                }
            }
        }
    }

    private void buildStructures() {
        branches();
        wall();
        lamps();
        castle();
    }

    private void branches() {
        Random r = new Random(777);
        int z = 8;
        while (z <= 112) {
            int side = r.nextBoolean() ? 1 : -1;
            int px = PathMath.centerXi(z);
            int tx = px + side * 4;
            tree(ox + tx, oz + z, 9);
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
        for (int rz = PathMath.WALL_Z; rz <= PathMath.WALL_Z + 2; rz++)
            for (int rx = -8; rx <= 8; rx++)
                for (int ry = 1; ry <= 8; ry++) {
                    if (ry >= 7 && Math.abs(rx) > 5) continue;
                    boolean gap = Math.abs(rx) <= 2 && ry <= 4;
                    if (!gap && r.nextInt(12) == 0) continue;
                    rel(rx, ry, rz, LEAF);
                }
    }

    private void lamps() {
        for (int z = 135; z <= 165; z += 10) {
            for (int sx = -4; sx <= 4; sx += 8) {
                rel(sx, 1, z, Blocks.SPRUCE_FENCE.defaultBlockState());
                rel(sx, 2, z, Blocks.SPRUCE_FENCE.defaultBlockState());
                rel(sx, 3, z, Blocks.LANTERN.defaultBlockState());
            }
        }
        fill(-1, 1, 160, 0, 1, 174, Blocks.RED_CARPET.defaultBlockState());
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
        rel(cx, y, cz, Blocks.GOLD_BLOCK.defaultBlockState());
        for (int i = 1; i <= 3; i++) rel(cx, y + i, cz, Blocks.END_ROD.defaultBlockState());
    }

    private void windowFrame(int x, int y, int z) {
        fill(x - 1, y - 1, z, x + 2, y + 3, z, FRAME);
    }

    private void windowGlow(int x, int y, int z) {
        fill(x, y, z, x + 1, y + 2, z, GLOW);
    }

    private void castle() {
        // главный зал
        walls(-16, 1, 175, 16, 16, 196, BRICK);
        pyramid(0, 185, 17, 11, 17, ROOF, 1);

        // угловые башни
        int[][] towers = {{-16, 175}, {16, 175}, {-16, 196}, {16, 196}};
        for (int[] t : towers) {
            walls(t[0] - 3, 1, t[1] - 3, t[0] + 3, 28, t[1] + 3, BRICK);
            int top = pyramid(t[0], t[1], 4, 4, 29, ROOF, 2);
            spire(t[0], top, t[1]);
        }

        // центральная башня
        walls(-5, 1, 185, 5, 34, 195, BRICK);
        int ktop = pyramid(0, 190, 6, 6, 35, ROOF, 2);
        spire(0, ktop, 190);

        // окна: сначала рамы, потом свет
        int[] hallX = {-13, -9, 8, 12};
        int[] hallY = {7, 12};
        for (int x : hallX) for (int y : hallY) windowFrame(x, y, 175);
        for (int[] t : towers) {
            int z = t[1] == 175 ? 172 : 193;
            int[] ys = t[1] == 175 ? new int[]{9, 16, 23} : new int[]{23};
            for (int y : ys) windowFrame(t[0] - 1, y, z);
        }
        windowFrame(-3, 30, 185);
        windowFrame(1, 30, 185);

        for (int x : hallX) for (int y : hallY) windowGlow(x, y, 175);
        for (int[] t : towers) {
            int z = t[1] == 175 ? 172 : 193;
            int[] ys = t[1] == 175 ? new int[]{9, 16, 23} : new int[]{23};
            for (int y : ys) windowGlow(t[0] - 1, y, z);
        }
        windowGlow(-3, 30, 185);
        windowGlow(1, 30, 185);

        // двери
        fill(-2, 1, 175, 1, 6, 175, FRAME);
        BlockState dlog = Blocks.DARK_OAK_LOG.defaultBlockState();
        fill(-3, 1, 175, -3, 7, 175, dlog);
        fill(2, 1, 175, 2, 7, 175, dlog);
        fill(-3, 7, 175, 2, 7, 175, dlog);
    }
}
