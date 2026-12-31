package net.minecraft.entity.ai.control;

import net.minecraft.entity.living.attribute.EntityAttributes;
import net.minecraft.entity.living.mob.MobEntity;
import net.minecraft.util.math.MathHelper;

public class MovementControl {
    protected MobEntity mob;
    protected double x;
    protected double y;
    protected double z;
    protected double speed;
    protected boolean moving;

    public MovementControl(MobEntity mob) {
        this.mob = mob;
        this.x = mob.x;
        this.y = mob.y;
        this.z = mob.z;
    }

    public boolean isMoving() {
        return this.moving;
    }

    public double getSpeed() {
        return this.speed;
    }

    public void update(double x, double y, double z, double speed) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.speed = speed;
        this.moving = true;
    }

    public void tick() {
        this.mob.setForwardsSpeed(0.0F);
        if (this.moving) {
            this.moving = false;
            int i = MathHelper.floor(this.mob.getShape().minY + 0.5);
            double d = this.x - this.mob.x;
            double e = this.z - this.mob.z;
            double f = this.y - i;
            double g = d * d + f * f + e * e;
            if (!(g < 2.5000003E-7F)) {
                float h = (float)(MathHelper.fastAtan2(e, d) * 180.0 / (float) Math.PI) - 90.0F;
                this.mob.yaw = this.clampAndWrapAngle(this.mob.yaw, h, 30.0F);
                this.mob.setSpeed((float)(this.speed * this.mob.getAttribute(EntityAttributes.MOVEMENT_SPEED).get()));
                if (f > 0.0 && d * d + e * e < 1.0) {
                    this.mob.getJumpControl().setActive();
                }
            }
        }
    }

    protected float clampAndWrapAngle(float yaw1, float yaw2, float maxOffset) {
        float f = MathHelper.wrapDegrees(yaw2 - yaw1);
        if (f > maxOffset) {
            f = maxOffset;
        }

        if (f < -maxOffset) {
            f = -maxOffset;
        }

        float g = yaw1 + f;
        if (g < 0.0F) {
            g += 360.0F;
        } else if (g > 360.0F) {
            g -= 360.0F;
        }

        return g;
    }

    public double getX() {
        return this.x;
    }

    public double getY() {
        return this.y;
    }

    public double getZ() {
        return this.z;
    }
}
