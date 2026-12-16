package com.newyear;

public final class PathMath {
    public static final int HALF = 2;
    public static final int FOREST_END = 120;
    public static final int WALL_Z = 124;   // стена веток: z 124..128
    public static final int COURT_Z = 129;  // двор начинается здесь
    public static final int DOOR_Z = 158;   // фасад замка
    public static final int START_Z = 46;   // отсюда игроки начинают идти по лесу
    public static final int FAR_Z0 = 311, FAR_Z1 = 431;   // тропа от террасы до горы

    private PathMath() {}

    public static double centerX(double z) {
        double a = Math.max(0.0, Math.min(1.0, (FOREST_END - z) / 25.0));
        return 6.0 * Math.sin(z / 22.0) * a;
    }

    /** Склон за террасой: замок стоит на холме, лес внизу. */
    public static int groundY(int rz) {
        if (rz <= 310) return 0;
        return -Math.min(14, (rz - 310) / 2);
    }

    public static double farCenterX(double z) {
        double ramp = Math.min(1.0, Math.max(0.0, (z - FAR_Z0) / 10.0));
        double fade = Math.min(1.0, Math.max(0.0, (FAR_Z1 - z) / 25.0));
        return 9.0 * Math.sin((z - FAR_Z0) / 26.0) * ramp * fade;
    }

    public static int farCenterXi(int z) {
        return (int) Math.round(farCenterX(z));
    }

    public static int centerXi(int z) {
        return (int) Math.round(centerX(z));
    }
}
