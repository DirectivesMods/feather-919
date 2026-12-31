package net.minecraft.util.math;

import net.minecraft.world.HitResult;

public class Box {
    public final double minX;
    public final double minY;
    public final double minZ;
    public final double maxX;
    public final double maxY;
    public final double maxZ;

    public Box(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
        this.minX = Math.min(minX, maxX);
        this.minY = Math.min(minY, maxY);
        this.minZ = Math.min(minZ, maxZ);
        this.maxX = Math.max(minX, maxX);
        this.maxY = Math.max(minY, maxY);
        this.maxZ = Math.max(minZ, maxZ);
    }

    public Box(BlockPos min, BlockPos max) {
        this.minX = min.getX();
        this.minY = min.getY();
        this.minZ = min.getZ();
        this.maxX = max.getX();
        this.maxY = max.getY();
        this.maxZ = max.getZ();
    }

    public Box expanded(double dx, double dy, double dz) {
        double d = this.minX;
        double e = this.minY;
        double f = this.minZ;
        double g = this.maxX;
        double h = this.maxY;
        double i = this.maxZ;
        if (dx < 0.0) {
            d += dx;
        } else if (dx > 0.0) {
            g += dx;
        }

        if (dy < 0.0) {
            e += dy;
        } else if (dy > 0.0) {
            h += dy;
        }

        if (dz < 0.0) {
            f += dz;
        } else if (dz > 0.0) {
            i += dz;
        }

        return new Box(d, e, f, g, h, i);
    }

    public Box grown(double dx, double dy, double dz) {
        double d = this.minX - dx;
        double e = this.minY - dy;
        double f = this.minZ - dz;
        double g = this.maxX + dx;
        double h = this.maxY + dy;
        double i = this.maxZ + dz;
        return new Box(d, e, f, g, h, i);
    }

    public Box union(Box box) {
        double d = Math.min(this.minX, box.minX);
        double e = Math.min(this.minY, box.minY);
        double f = Math.min(this.minZ, box.minZ);
        double g = Math.max(this.maxX, box.maxX);
        double h = Math.max(this.maxY, box.maxY);
        double i = Math.max(this.maxZ, box.maxZ);
        return new Box(d, e, f, g, h, i);
    }

    public static Box of(double x1, double y1, double z1, double x2, double y2, double z2) {
        double d = Math.min(x1, x2);
        double e = Math.min(y1, y2);
        double f = Math.min(z1, z2);
        double g = Math.max(x1, x2);
        double h = Math.max(y1, y2);
        double i = Math.max(z1, z2);
        return new Box(d, e, f, g, h, i);
    }

    public Box moved(double dx, double dy, double dz) {
        return new Box(this.minX + dx, this.minY + dy, this.minZ + dz, this.maxX + dx, this.maxY + dy, this.maxZ + dz);
    }

    public double intersectX(Box box, double limit) {
        if (!(box.maxY <= this.minY) && !(box.minY >= this.maxY) && !(box.maxZ <= this.minZ) && !(box.minZ >= this.maxZ)) {
            if (limit > 0.0 && box.maxX <= this.minX) {
                double d = this.minX - box.maxX;
                if (d < limit) {
                    limit = d;
                }
            } else if (limit < 0.0 && box.minX >= this.maxX) {
                double e = this.maxX - box.minX;
                if (e > limit) {
                    limit = e;
                }
            }

            return limit;
        } else {
            return limit;
        }
    }

    public double intersectY(Box box, double limit) {
        if (!(box.maxX <= this.minX) && !(box.minX >= this.maxX) && !(box.maxZ <= this.minZ) && !(box.minZ >= this.maxZ)) {
            if (limit > 0.0 && box.maxY <= this.minY) {
                double d = this.minY - box.maxY;
                if (d < limit) {
                    limit = d;
                }
            } else if (limit < 0.0 && box.minY >= this.maxY) {
                double e = this.maxY - box.minY;
                if (e > limit) {
                    limit = e;
                }
            }

            return limit;
        } else {
            return limit;
        }
    }

    public double intersectZ(Box box, double limit) {
        if (!(box.maxX <= this.minX) && !(box.minX >= this.maxX) && !(box.maxY <= this.minY) && !(box.minY >= this.maxY)) {
            if (limit > 0.0 && box.maxZ <= this.minZ) {
                double d = this.minZ - box.maxZ;
                if (d < limit) {
                    limit = d;
                }
            } else if (limit < 0.0 && box.minZ >= this.maxZ) {
                double e = this.maxZ - box.minZ;
                if (e > limit) {
                    limit = e;
                }
            }

            return limit;
        } else {
            return limit;
        }
    }

    public boolean intersects(Box box) {
        if (box.maxX <= this.minX || box.minX >= this.maxX) {
            return false;
        } else {
            return box.maxY <= this.minY || box.minY >= this.maxY ? false : !(box.maxZ <= this.minZ) && !(box.minZ >= this.maxZ);
        }
    }

    public boolean contains(Vec3d vec) {
        if (vec.x <= this.minX || vec.x >= this.maxX) {
            return false;
        } else {
            return vec.y <= this.minY || vec.y >= this.maxY ? false : !(vec.z <= this.minZ) && !(vec.z >= this.maxZ);
        }
    }

    public double getAverageSideLength() {
        double d = this.maxX - this.minX;
        double e = this.maxY - this.minY;
        double f = this.maxZ - this.minZ;
        return (d + e + f) / 3.0;
    }

    public Box contract(double dx, double dy, double dz) {
        double d = this.minX + dx;
        double e = this.minY + dy;
        double f = this.minZ + dz;
        double g = this.maxX - dx;
        double h = this.maxY - dy;
        double i = this.maxZ - dz;
        return new Box(d, e, f, g, h, i);
    }

    public HitResult clip(Vec3d from, Vec3d to) {
        Vec3d vec3d = from.intermediateWithX(to, this.minX);
        Vec3d vec3d2 = from.intermediateWithX(to, this.maxX);
        Vec3d vec3d3 = from.intermediateWithY(to, this.minY);
        Vec3d vec3d4 = from.intermediateWithY(to, this.maxY);
        Vec3d vec3d5 = from.intermediateWithZ(to, this.minZ);
        Vec3d vec3d6 = from.intermediateWithZ(to, this.maxZ);
        if (!this.containsYZ(vec3d)) {
            vec3d = null;
        }

        if (!this.containsYZ(vec3d2)) {
            vec3d2 = null;
        }

        if (!this.containsXZ(vec3d3)) {
            vec3d3 = null;
        }

        if (!this.containsXZ(vec3d4)) {
            vec3d4 = null;
        }

        if (!this.containsXY(vec3d5)) {
            vec3d5 = null;
        }

        if (!this.containsXY(vec3d6)) {
            vec3d6 = null;
        }

        Vec3d vec3d7 = null;
        if (vec3d != null) {
            vec3d7 = vec3d;
        }

        if (vec3d2 != null && (vec3d7 == null || from.squaredDistanceTo(vec3d2) < from.squaredDistanceTo(vec3d7))) {
            vec3d7 = vec3d2;
        }

        if (vec3d3 != null && (vec3d7 == null || from.squaredDistanceTo(vec3d3) < from.squaredDistanceTo(vec3d7))) {
            vec3d7 = vec3d3;
        }

        if (vec3d4 != null && (vec3d7 == null || from.squaredDistanceTo(vec3d4) < from.squaredDistanceTo(vec3d7))) {
            vec3d7 = vec3d4;
        }

        if (vec3d5 != null && (vec3d7 == null || from.squaredDistanceTo(vec3d5) < from.squaredDistanceTo(vec3d7))) {
            vec3d7 = vec3d5;
        }

        if (vec3d6 != null && (vec3d7 == null || from.squaredDistanceTo(vec3d6) < from.squaredDistanceTo(vec3d7))) {
            vec3d7 = vec3d6;
        }

        if (vec3d7 == null) {
            return null;
        }

        Direction direction = null;
        if (vec3d7 == vec3d) {
            direction = Direction.WEST;
        } else if (vec3d7 == vec3d2) {
            direction = Direction.EAST;
        } else if (vec3d7 == vec3d3) {
            direction = Direction.DOWN;
        } else if (vec3d7 == vec3d4) {
            direction = Direction.UP;
        } else if (vec3d7 == vec3d5) {
            direction = Direction.NORTH;
        } else {
            direction = Direction.SOUTH;
        }

        return new HitResult(vec3d7, direction);
    }

    private boolean containsYZ(Vec3d vec) {
        return vec == null ? false : vec.y >= this.minY && vec.y <= this.maxY && vec.z >= this.minZ && vec.z <= this.maxZ;
    }

    private boolean containsXZ(Vec3d vec) {
        return vec == null ? false : vec.x >= this.minX && vec.x <= this.maxX && vec.z >= this.minZ && vec.z <= this.maxZ;
    }

    private boolean containsXY(Vec3d vec) {
        return vec == null ? false : vec.x >= this.minX && vec.x <= this.maxX && vec.y >= this.minY && vec.y <= this.maxY;
    }

    @Override
    public String toString() {
        return "box[" + this.minX + ", " + this.minY + ", " + this.minZ + " -> " + this.maxX + ", " + this.maxY + ", " + this.maxZ + "]";
    }

    public boolean isInvalid() {
        return Double.isNaN(this.minX)
            || Double.isNaN(this.minY)
            || Double.isNaN(this.minZ)
            || Double.isNaN(this.maxX)
            || Double.isNaN(this.maxY)
            || Double.isNaN(this.maxZ);
    }
}
