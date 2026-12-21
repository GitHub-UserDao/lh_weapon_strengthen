package dev.lhkongyu.lhweaponstrengthen.client.render;

import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

final class ProjectileTrailRibbon {
    private static final Vec3 UP = new Vec3(0, 1, 0);
    private static final Vec3 RIGHT = new Vec3(1, 0, 0);

    private ProjectileTrailRibbon() {}

    static void draw(VertexConsumer sink, Matrix4f pose, List<ProjectileTrailHistory.Point> path,
                     Vec3 camera, int color) {
        Edge previous = null;
        for (int i = 0; i < path.size(); i++) {
            var point = path.get(i);
            Vec3 center = point.position().subtract(camera);
            Vec3 along = path.get(Math.min(i + 1, path.size() - 1)).position()
                    .subtract(path.get(Math.max(i - 1, 0)).position());
            Vec3 side = along.cross(center);
            if (side.lengthSqr() < 1.0E-8) side = along.cross(UP);
            if (side.lengthSqr() < 1.0E-8) side = along.cross(RIGHT);
            side = side.normalize().scale(0.058 * (0.2 + 0.8 * point.strength()));
            if (previous != null && side.dot(previous.side) < 0) side = side.reverse();

            var edge = new Edge(center, side, Math.round(226.0F * point.strength() * point.strength()));
            if (previous != null) {
                previous.vertex(sink, pose, color, 1);
                previous.vertex(sink, pose, color, -1);
                edge.vertex(sink, pose, color, -1);
                edge.vertex(sink, pose, color, 1);
            }
            previous = edge;
        }
    }

    private record Edge(Vec3 center, Vec3 side, int alpha) {
        void vertex(VertexConsumer sink, Matrix4f pose, int color, int sign) {
            sink.vertex(pose, (float) (center.x + side.x * sign), (float) (center.y + side.y * sign),
                            (float) (center.z + side.z * sign))
                    .color(color >> 16 & 255, color >> 8 & 255, color & 255, alpha)
                    .endVertex();
        }
    }
}
