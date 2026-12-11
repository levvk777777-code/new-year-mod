package com.newyear;

public final class PathMath {
    public static final int HALF = 2;
    public static final int FOREST_END = 120;
    public static final int WALL_Z = 124;   // стена веток: z 124..128
    public static final int COURT_Z = 129;  // двор начинается здесь
    public static final int DOOR_Z = 158;   // фасад замка

    private PathMath() {}

    public static double centerX(double z) {
        double a = Math.max(0.0, Math.min(1.0, (FOREST_END - z) / 25.0));
        return 6.0 * Math.sin(z / 22.0) * a;
    }

    public static int centerXi(int z) {
        return (int) Math.round(centerX(z));
    }
}
