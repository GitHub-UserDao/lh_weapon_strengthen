package dev.lhkongyu.lhweaponstrengthen.client.render;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.phys.Vec3;

final class ProjectileTrailHistory {
    private static final int FADE_TICKS = 7;
    private static final double MAX_LENGTH = 9.0;
    private static final double MAX_STEP_SQUARED = 12.0 * 12.0;
    private final ArrayDeque<Sample> samples = new ArrayDeque<>(FADE_TICKS + 2);

    void record(Vec3 position, long tick) {
        Sample last = samples.peekLast();
        if (last != null) {
            if (last.position.distanceToSqr(position) > MAX_STEP_SQUARED) samples.clear();
            else if (last.tick == tick) samples.removeLast();
        }
        samples.addLast(new Sample(position, tick));
        expire(tick);
    }

    void expire(long tick) {
        // 多保留一个采样点，用于刻间插值和裁剪。
        while (!samples.isEmpty() && samples.getFirst().tick < tick - FADE_TICKS - 1) {
            samples.removeFirst();
        }
    }

    boolean isEmpty() {
        return samples.isEmpty();
    }

    void clear() {
        samples.clear();
    }

    static boolean isFlightStep(double distanceSquared) {
        return distanceSquared >= 0.0016 && distanceSquared <= MAX_STEP_SQUARED;
    }

    List<Point> path(Vec3 interpolatedHead, double now) {
        if (samples.isEmpty()) return List.of();
        var points = new ArrayList<Point>(samples.size() + 1);
        Vec3 previous = interpolatedHead;
        double distance = 0.0;
        double age = 0.0;
        if (previous != null) points.add(new Point(previous, 1.0F));
        for (var iterator = samples.descendingIterator(); iterator.hasNext();) {
            Sample sample = iterator.next();
            if (sample.tick > now) continue;
            double sampleAge = now - sample.tick;
            if (previous == null) {
                if (sampleAge >= FADE_TICKS) break;
                points.add(new Point(sample.position, strength(sampleAge, distance)));
                previous = sample.position;
                age = sampleAge;
                continue;
            }

            double step = previous.distanceTo(sample.position);
            if (step < 1.0E-5) continue;
            if (step * step > MAX_STEP_SQUARED) break;
            if (distance + step >= MAX_LENGTH || sampleAge >= FADE_TICKS) {
                double cut = (MAX_LENGTH - distance) / step;
                if (sampleAge >= FADE_TICKS) cut = Math.min(cut, (FADE_TICKS - age) / (sampleAge - age));
                if (cut > 0.0) points.add(new Point(previous.lerp(sample.position, cut), 0.0F));
                break;
            }
            distance += step;
            age = sampleAge;
            previous = sample.position;
            points.add(new Point(previous, strength(age, distance)));
        }
        return points;
    }

    private static float strength(double age, double distance) {
        return (float) Math.max(0.0, 1.0 - Math.max(age / FADE_TICKS, distance / MAX_LENGTH));
    }

    private record Sample(Vec3 position, long tick) {}

    record Point(Vec3 position, float strength) {}
}
