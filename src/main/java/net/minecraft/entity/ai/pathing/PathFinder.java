package net.minecraft.entity.ai.pathing;

import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldView;

public class PathFinder {
    private BinaryHeap heap = new BinaryHeap();
    private PathNode[] neighbors = new PathNode[32];
    private NodeEvaluator nodeEvaluator;

    public PathFinder(NodeEvaluator nodeEvaluator) {
        this.nodeEvaluator = nodeEvaluator;
    }

    public Path findPath(WorldView world, Entity entity, Entity target, float range) {
        return this.findPath(world, entity, target.x, target.getShape().minY, target.z, range);
    }

    public Path findPath(WorldView world, Entity entity, BlockPos target, float range) {
        return this.findPath(world, entity, target.getX() + 0.5F, target.getY() + 0.5F, target.getZ() + 0.5F, range);
    }

    private Path findPath(WorldView world, Entity entity, double x, double y, double z, float range) {
        this.heap.clear();
        this.nodeEvaluator.prepare(world, entity);
        PathNode pathNode = this.nodeEvaluator.getStart(entity);
        PathNode pathNode2 = this.nodeEvaluator.getTarget(entity, x, y, z);
        Path path = this.buildPath(entity, pathNode, pathNode2, range);
        this.nodeEvaluator.done();
        return path;
    }

    private Path buildPath(Entity entity, PathNode start, PathNode target, float range) {
        start.distanceFromStart = 0.0F;
        start.distanceToTarget = start.squaredDistanceTo(target);
        start.weight = start.distanceToTarget;
        this.heap.clear();
        this.heap.insert(start);
        PathNode pathNode = start;

        while (!this.heap.isEmpty()) {
            PathNode pathNode2 = this.heap.pop();
            if (pathNode2.equals(target)) {
                return this.buildPath(start, target);
            }

            if (pathNode2.squaredDistanceTo(target) < pathNode.squaredDistanceTo(target)) {
                pathNode = pathNode2;
            }

            pathNode2.visited = true;
            int i = this.nodeEvaluator.getNeighbors(this.neighbors, entity, pathNode2, target, range);

            for (int j = 0; j < i; j++) {
                PathNode pathNode3 = this.neighbors[j];
                float f = pathNode2.distanceFromStart + pathNode2.squaredDistanceTo(pathNode3);
                if (f < range * 2.0F && (!pathNode3.isInHeap() || f < pathNode3.distanceFromStart)) {
                    pathNode3.prev = pathNode2;
                    pathNode3.distanceFromStart = f;
                    pathNode3.distanceToTarget = pathNode3.squaredDistanceTo(target);
                    if (pathNode3.isInHeap()) {
                        this.heap.setWeight(pathNode3, pathNode3.distanceFromStart + pathNode3.distanceToTarget);
                    } else {
                        pathNode3.weight = pathNode3.distanceFromStart + pathNode3.distanceToTarget;
                        this.heap.insert(pathNode3);
                    }
                }
            }
        }

        return pathNode == start ? null : this.buildPath(start, pathNode);
    }

    private Path buildPath(PathNode start, PathNode target) {
        int i = 1;

        for (PathNode pathNode = target; pathNode.prev != null; pathNode = pathNode.prev) {
            i++;
        }

        PathNode[] pathNodes = new PathNode[i];
        PathNode var7 = target;

        for (pathNodes[--i] = var7; var7.prev != null; pathNodes[--i] = var7) {
            var7 = var7.prev;
        }

        return new Path(pathNodes);
    }
}
