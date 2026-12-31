package net.minecraft.entity.ai.goal;

import com.google.common.collect.Lists;
import java.util.List;
import net.minecraft.entity.ai.TargetFinder;
import net.minecraft.entity.ai.pathing.GroundPathNavigation;
import net.minecraft.entity.ai.pathing.Path;
import net.minecraft.entity.living.mob.PathFinderMobEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.village.Village;
import net.minecraft.world.village.VillageDoor;

public class WanderThroughVillageAtNightGoal extends Goal {
    private PathFinderMobEntity entity;
    private double speed;
    private Path path;
    private VillageDoor nextDoor;
    private boolean friendly;
    private List<VillageDoor> visitedDoors = Lists.newArrayList();

    public WanderThroughVillageAtNightGoal(PathFinderMobEntity entity, double speed, boolean friendly) {
        this.entity = entity;
        this.speed = speed;
        this.friendly = friendly;
        this.setControls(1);
        if (!(entity.getNavigation() instanceof GroundPathNavigation)) {
            throw new IllegalArgumentException("Unsupported mob for MoveThroughVillageGoal");
        }
    }

    @Override
    public boolean canStart() {
        this.forgetOneVisitedDoor();
        if (this.friendly && this.entity.world.isSunny()) {
            return false;
        }

        Village village = this.entity.world.getVillages().getNearestVillage(new BlockPos(this.entity), 0);
        if (village == null) {
            return false;
        }

        this.nextDoor = this.findUnvisitedDoor(village);
        if (this.nextDoor == null) {
            return false;
        }

        GroundPathNavigation groundPathNavigation = (GroundPathNavigation)this.entity.getNavigation();
        boolean bl = groundPathNavigation.canPassThroughDoors();
        groundPathNavigation.setCanOpenDoors(false);
        this.path = groundPathNavigation.findPath(this.nextDoor.getPos());
        groundPathNavigation.setCanOpenDoors(bl);
        if (this.path != null) {
            return true;
        }

        Vec3d vec3d = TargetFinder.getTargetAwayFromPosition(
            this.entity, 10, 7, new Vec3d(this.nextDoor.getPos().getX(), this.nextDoor.getPos().getY(), this.nextDoor.getPos().getZ())
        );
        if (vec3d == null) {
            return false;
        }

        groundPathNavigation.setCanOpenDoors(false);
        this.path = this.entity.getNavigation().findPath(vec3d.x, vec3d.y, vec3d.z);
        groundPathNavigation.setCanOpenDoors(bl);
        return this.path != null;
    }

    @Override
    public boolean shouldContinue() {
        if (this.entity.getNavigation().isDone()) {
            return false;
        }

        float f = this.entity.width + 4.0F;
        return this.entity.getSquaredDistanceTo(this.nextDoor.getPos()) > f * f;
    }

    @Override
    public void start() {
        this.entity.getNavigation().moveAlong(this.path, this.speed);
    }

    @Override
    public void stop() {
        if (this.entity.getNavigation().isDone() || this.entity.getSquaredDistanceTo(this.nextDoor.getPos()) < 16.0) {
            this.visitedDoors.add(this.nextDoor);
        }
    }

    private VillageDoor findUnvisitedDoor(Village village) {
        VillageDoor villageDoor = null;
        int i = Integer.MAX_VALUE;

        for (VillageDoor villageDoor2 : village.getDoors()) {
            int j = villageDoor2.squaredDistanceTo(MathHelper.floor(this.entity.x), MathHelper.floor(this.entity.y), MathHelper.floor(this.entity.z));
            if (j < i && !this.hasVisitedDoor(villageDoor2)) {
                villageDoor = villageDoor2;
                i = j;
            }
        }

        return villageDoor;
    }

    private boolean hasVisitedDoor(VillageDoor door) {
        for (VillageDoor villageDoor : this.visitedDoors) {
            if (door.getPos().equals(villageDoor.getPos())) {
                return true;
            }
        }

        return false;
    }

    private void forgetOneVisitedDoor() {
        if (this.visitedDoors.size() > 15) {
            this.visitedDoors.remove(0);
        }
    }
}
