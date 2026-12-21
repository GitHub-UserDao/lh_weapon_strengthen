package dev.lhkongyu.lhweaponstrengthen.entity.hammer;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

public final class HammerSlamPattern {
    public static final int DEBRIS_TICKS = 6;
    public static final int FIRE_TICKS = 160;
    private static final int[] WIDTH_BY_PAIR = {3, 5, 7, 9, 11};
    private static final double GRID_EPSILON = 1.0E-6;
    private static final float MIN_PEAK_LIFT = 0.4F;
    private static final float MAX_PEAK_LIFT = 1.4F;

    private HammerSlamPattern() {}

    public enum Profile {
        IRON(6, 80, false),
        NETHERITE(8, 100, false),
        ANCIENT(10, 120, true);

        private final int range;
        private final int cooldown;
        private final boolean soulFire;

        Profile(int range, int cooldown, boolean soulFire) {
            this.range = range;
            this.cooldown = cooldown;
            this.soulFire = soulFire;
        }

        public int range() { return range; }
        public int cooldown() { return cooldown; }
        public boolean soulFire() { return soulFire; }

        private double maxHorizontalDistance() {
            return Math.hypot(range + 0.5, halfWidth(range));
        }
    }

    static List<Cell> cells(Vec3 origin, float yaw, Profile profile) {
        Vec3 forward = Vec3.directionFromRotation(0.0F, yaw);
        double extent = profile.maxHorizontalDistance();
        var cells = new ArrayList<Cell>();
        for (int x = Mth.floor(origin.x - extent); x <= Mth.floor(origin.x + extent); x++) {
            for (int z = Mth.floor(origin.z - extent); z <= Mth.floor(origin.z + extent); z++) {
                double dx = x + 0.5 - origin.x;
                double dz = z + 0.5 - origin.z;
                int depth = Mth.floor(dx * forward.x + dz * forward.z + 0.5 + GRID_EPSILON);
                if (depth < 1 || depth > profile.range()) continue;

                double halfWidth = halfWidth(depth);
                double sideways = dx * forward.z - dz * forward.x + GRID_EPSILON;
                if (sideways < -halfWidth || sideways >= halfWidth) continue;
                cells.add(new Cell(x, z, depth * 2));
            }
        }
        cells.sort(Comparator.comparingInt(Cell::delay));
        return cells;
    }

    private static double halfWidth(int depth) {
        return WIDTH_BY_PAIR[(depth - 1) / 2] * 0.5;
    }

    static float randomPeakLift(RandomSource random) {
        return Mth.lerp(random.nextFloat(), MIN_PEAK_LIFT, MAX_PEAK_LIFT);
    }

    static boolean rollSoulFire(Profile profile, RandomSource random) {
        return profile.soulFire() && random.nextFloat() < 0.75F;
    }

    static float lift(float age, float peakLift) {
        if (age <= 0.0F || age >= DEBRIS_TICKS) return 0.0F;
        float t = age / DEBRIS_TICKS;
        return 4.0F * peakLift * t * (1.0F - t);
    }

    record Cell(int x, int z, int delay) {}
}
