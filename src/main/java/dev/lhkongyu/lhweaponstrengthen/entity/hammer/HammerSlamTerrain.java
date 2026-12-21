package dev.lhkongyu.lhweaponstrengthen.entity.hammer;

import dev.lhkongyu.lhweaponstrengthen.entity.hammer.HammerSlamEntity.Tile;
import dev.lhkongyu.lhweaponstrengthen.entity.hammer.HammerSlamPattern.Cell;
import dev.lhkongyu.lhweaponstrengthen.entity.hammer.HammerSlamPattern.Profile;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.PriorityQueue;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.CollisionGetter;
import net.minecraft.world.level.block.CarpetBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

final class HammerSlamTerrain {
    private static final double MAX_STEP = 1.0;
    private static final double EPSILON = 1.0E-6;

    private HammerSlamTerrain() {}

    static List<Tile> trace(CollisionGetter level, Vec3 origin, List<Cell> cells, Profile profile, RandomSource random) {
        var footprint = new HashMap<Long, Cell>();
        for (Cell cell : cells) footprint.put(ChunkPos.asLong(cell.x(), cell.z()), cell);

        var visited = new HashSet<Long>();
        var frontier = new PriorityQueue<Step>(Comparator.comparingInt(Step::delay));
        frontier.add(new Step(new Surface(BlockPos.containing(origin), null, groundOrigin(level, origin), origin.y), 0));
        var tiles = new ArrayList<Tile>();
        while (!frontier.isEmpty()) {
            Step step = frontier.remove();
            Surface current = step.surface;
            int x = current.pos.getX();
            int z = current.pos.getZ();
            if (!visited.add(ChunkPos.asLong(x, z))) continue;
            if (step.delay > 0) {
                // 路径确定后再将速度提高至 1.5 倍，只对最终到达时间按游戏刻取整。
                int arrivalTick = (step.delay * 2 + 1) / 3;
                tiles.add(new Tile(current.pos, current.state, (float) (current.surfaceY - current.pos.getY()),
                        arrivalTick, HammerSlamPattern.randomPeakLift(random), HammerSlamPattern.rollSoulFire(profile, random)));
            }

            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    long column = ChunkPos.asLong(x + dx, z + dz);
                    Cell cell = footprint.get(column);
                    if (cell == null || visited.contains(column)) continue;
                    Surface next = findSurface(level, current, cell.x(), cell.z());
                    if (next == null) continue;
                    // 斜向传播时，拐角两侧至少有一条路径需要地面支撑。
                    if (dx != 0 && dz != 0 && !canTurn(level, current, next, x + dx, z)
                            && !canTurn(level, current, next, x, z + dz)) continue;
                    frontier.add(new Step(next, Math.max(cell.delay(), step.delay + 1)));
                }
            }
        }
        return tiles;
    }

    private static Vec3 groundOrigin(BlockGetter level, Vec3 origin) {
        var cover = BlockPos.containing(origin.add(0, -EPSILON, 0));
        if (!isGroundCover(level.getBlockState(cover))) return origin;
        var ground = cover.below();
        double height = groundHeight(level, ground, level.getBlockState(ground));
        return height > 0 && height <= 1 ? new Vec3(origin.x, ground.getY() + height, origin.z) : origin;
    }

    private static Surface findSurface(CollisionGetter level, Surface from, int x, int z) {
        if (level.getChunkForCollisions(SectionPos.blockToSectionCoord(x), SectionPos.blockToSectionCoord(z)) == null) {
            return null;
        }
        double minY = from.feet.y - MAX_STEP - EPSILON;
        double maxY = from.feet.y + MAX_STEP + EPSILON;
        for (int y = Mth.floor(maxY); y >= Mth.floor(minY) - 1; y--) {
            BlockPos pos = new BlockPos(x, y, z);
            if (level.isOutsideBuildHeight(pos)) continue;
            BlockState state = level.getBlockState(pos);
            if (state.getRenderShape() != RenderShape.MODEL || state.hasBlockEntity()
                    || !state.getFluidState().isEmpty() || isGroundCover(state)) {
                continue;
            }
            double height = groundHeight(level, pos, state);
            if (!(height > 0 && height <= 1) || y + height < minY || y + height > maxY) continue;

            var feet = new Vec3(x + 0.5, y + height, z + 0.5);
            // 覆盖物不影响传播路径或抬升模型，但接触位置仍取其顶面。
            BlockPos above = pos.above();
            BlockState cover = level.getBlockState(above);
            double surfaceY = isGroundCover(cover) ? above.getY() + cover.getShape(level, above).max(Direction.Axis.Y) : feet.y;
            var space = new AABB(feet.x - 0.18, surfaceY + 0.01, feet.z - 0.18,
                    feet.x + 0.18, surfaceY + 0.35, feet.z + 0.18);
            if (level.getBlockCollisions(null, space).iterator().hasNext()
                    || !level.getFluidState(BlockPos.containing(feet.x, surfaceY + 0.04, feet.z)).isEmpty()) continue;
            if (canCross(level, from.feet, feet)) return new Surface(pos, state, feet, surfaceY);
        }
        return null;
    }

    private static boolean canTurn(CollisionGetter level, Surface from, Surface to, int x, int z) {
        Surface bend = findSurface(level, from, x, z);
        return bend != null && Math.abs(bend.feet.y - to.feet.y) <= MAX_STEP + EPSILON
                && canCross(level, bend.feet, to.feet);
    }

    private static boolean canCross(BlockGetter level, Vec3 from, Vec3 to) {
        // 将这一段抬到较高的边缘上方，抬升过程不能穿过天花板。
        double y = Math.max(from.y, to.y) + 0.2;
        var start = new Vec3(from.x, y, from.z);
        var end = new Vec3(to.x, y, to.z);
        return clear(level, start, end)
                && (from.y >= to.y || clear(level, from.add(0, 0.01, 0), start))
                && (to.y >= from.y || clear(level, to.add(0, 0.01, 0), end));
    }

    private static boolean clear(BlockGetter level, Vec3 from, Vec3 to) {
        var context = new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, null) {
            @Override
            public VoxelShape getBlockShape(BlockState state, BlockGetter getter, BlockPos pos) {
                return isGroundCover(state) ? Shapes.empty() : super.getBlockShape(state, getter, pos);
            }
        };
        return level.clip(context).getType() == HitResult.Type.MISS;
    }

    static boolean intersectsSurface(BlockGetter level, Tile tile, AABB bounds, double reach) {
        BlockPos ground = tile.ground();
        double x = ground.getX();
        double y = ground.getY();
        double z = ground.getZ();
        if (bounds.minX >= x + 1 || bounds.maxX <= x || bounds.minZ >= z + 1 || bounds.maxZ <= z) return false;
        if (tile.height() > 1) return withinReach(bounds.minY - tile.surfaceY(), reach);
        if (bounds.minY < y - 0.125 - EPSILON || bounds.minY > y + 1 + reach) return false;

        for (AABB part : tile.state().getCollisionShape(level, ground).toAabbs()) {
            if (withinReach(bounds.minY - (y + part.maxY), reach) && bounds.minX < x + part.maxX
                    && bounds.maxX > x + part.minX && bounds.minZ < z + part.maxZ && bounds.maxZ > z + part.minZ) return true;
        }
        return false;
    }

    private static boolean withinReach(double above, double reach) {
        return above >= -0.125 - EPSILON && above <= reach;
    }

    private static double groundHeight(BlockGetter level, BlockPos pos, BlockState state) {
        VoxelShape shape = state.getCollisionShape(level, pos);
        return state.getBlock() instanceof StairBlock ? shape.max(Direction.Axis.Y) : shape.max(Direction.Axis.Y, 0.5, 0.5);
    }

    private static boolean isGroundCover(BlockState state) {
        return state.getBlock() instanceof SnowLayerBlock || state.getBlock() instanceof CarpetBlock;
    }

    private record Surface(BlockPos pos, BlockState state, Vec3 feet, double surfaceY) {}
    private record Step(Surface surface, int delay) {}
}
