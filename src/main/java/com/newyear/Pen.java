package com.newyear;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Кисть: ставит блоки относительно точки (ox, oy, oz). */
public final class Pen {
    public final ServerLevel level;
    public final int ox, oy, oz;
    public java.util.List<int[]> rec;

    public Pen(ServerLevel level, int ox, int oy, int oz) {
        this.level = level;
        this.ox = ox;
        this.oy = oy;
        this.oz = oz;
    }

    public BlockPos pos(int x, int y, int z) {
        return new BlockPos(ox + x, oy + y, oz + z);
    }

    public void set(int x, int y, int z, BlockState s) {
        if (rec != null) rec.add(new int[]{x, y, z});
        level.setBlock(pos(x, y, z), s, 2);
    }

    public BlockState get(int x, int y, int z) {
        return level.getBlockState(pos(x, y, z));
    }

    public void air(int x, int y, int z) {
        set(x, y, z, Blocks.AIR.defaultBlockState());
    }

    public void fill(int x1, int y1, int z1, int x2, int y2, int z2, BlockState s) {
        for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++)
            for (int y = Math.min(y1, y2); y <= Math.max(y1, y2); y++)
                for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++)
                    set(x, y, z, s);
    }

    public void walls(int x1, int y1, int z1, int x2, int y2, int z2, BlockState s) {
        for (int x = x1; x <= x2; x++)
            for (int y = y1; y <= y2; y++)
                for (int z = z1; z <= z2; z++)
                    if (x == x1 || x == x2 || z == z1 || z == z2) set(x, y, z, s);
    }
}
