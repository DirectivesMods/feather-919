package net.minecraft.entity.ai;

import java.util.Random;
import net.minecraft.entity.living.mob.PathFinderMobEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public class TargetFinder {
    private static Vec3d startOffset = new Vec3d(0.0, 0.0, 0.0);

    public static Vec3d getTarget(PathFinderMobEntity mob, int horizontalRange, int verticalRange) {
        return getTarget(mob, horizontalRange, verticalRange, null);
    }

    public static Vec3d getTargetAwayFromPosition(PathFinderMobEntity mob, int horizontalRange, int verticalRange, Vec3d start) {
        startOffset = start.subtract(mob.x, mob.y, mob.z);
        return getTarget(mob, horizontalRange, verticalRange, startOffset);
    }

    public static Vec3d getTargetAwayFromEntity(PathFinderMobEntity mob, int horizontalRange, int verticalRange, Vec3d start) {
        startOffset = new Vec3d(mob.x, mob.y, mob.z).subtract(start);
        return getTarget(mob, horizontalRange, verticalRange, startOffset);
    }

    private static Vec3d getTarget(PathFinderMobEntity mob, int horizontalRange, int verticalRange, Vec3d startOffset) {
        Random random = mob.getRandom();
        boolean bl = false;
        int i = 0;
        int j = 0;
        int k = 0;
        float f = -99999.0F;
        boolean bl2;
        if (mob.inVillage()) {
            double d = mob.getPos().squaredDistanceTo(MathHelper.floor(mob.x), MathHelper.floor(mob.y), MathHelper.floor(mob.z)) + 4.0;
            double e = mob.getVillageRadius() + horizontalRange;
            bl2 = d < e * e;
        } else {
            bl2 = false;
        }

        for (int l = 0; l < 10; l++) {
            int m = random.nextInt(2 * horizontalRange + 1) - horizontalRange;
            int n = random.nextInt(2 * verticalRange + 1) - verticalRange;
            int o = random.nextInt(2 * horizontalRange + 1) - horizontalRange;
            if (startOffset == null || !(m * startOffset.x + o * startOffset.z < 0.0)) {
                if (mob.inVillage() && horizontalRange > 1) {
                    BlockPos blockPos = mob.getPos();
                    if (mob.x > blockPos.getX()) {
                        m -= random.nextInt(horizontalRange / 2);
                    } else {
                        m += random.nextInt(horizontalRange / 2);
                    }

                    if (mob.z > blockPos.getZ()) {
                        o -= random.nextInt(horizontalRange / 2);
                    } else {
                        o += random.nextInt(horizontalRange / 2);
                    }
                }

                m += MathHelper.floor(mob.x);
                n += MathHelper.floor(mob.y);
                o += MathHelper.floor(mob.z);
                BlockPos blockPos2 = new BlockPos(m, n, o);
                if (!bl2 || mob.isValidGoalTarget(blockPos2)) {
                    float g = mob.getPathfindingFavor(blockPos2);
                    if (g > f) {
                        f = g;
                        i = m;
                        j = n;
                        k = o;
                        bl = true;
                    }
                }
            }
        }

        return bl ? new Vec3d(i, j, k) : null;
    }
}
