package net.minecraft.entity.decoration;

import net.minecraft.block.Block;
import net.minecraft.block.DiodeBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.living.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import org.apache.commons.lang3.Validate;

public abstract class DecorationEntity extends Entity {
    private int ticksSinceValidation;
    protected BlockPos pos;
    public Direction dir;

    public DecorationEntity(World world) {
        super(world);
        this.setSize(0.5F, 0.5F);
    }

    public DecorationEntity(World world, BlockPos pos) {
        this(world);
        this.pos = pos;
    }

    @Override
    protected void registerSyncedData() {
    }

    protected void setDirection(Direction dir) {
        Validate.notNull(dir);
        Validate.isTrue(dir.getAxis().isHorizontal());
        this.dir = dir;
        this.lastYaw = this.yaw = this.dir.getIdHorizontal() * 90;
        this.updateShape();
    }

    private void updateShape() {
        if (this.dir != null) {
            double d = this.pos.getX() + 0.5;
            double e = this.pos.getY() + 0.5;
            double f = this.pos.getZ() + 0.5;
            double g = 0.46875;
            double h = this.getPositionOffset(this.getWidth());
            double i = this.getPositionOffset(this.getHeight());
            d -= this.dir.getOffsetX() * 0.46875;
            f -= this.dir.getOffsetZ() * 0.46875;
            e += i;
            Direction direction = this.dir.counterClockwiseY();
            d += h * direction.getOffsetX();
            f += h * direction.getOffsetZ();
            this.x = d;
            this.y = e;
            this.z = f;
            double j = this.getWidth();
            double k = this.getHeight();
            double l = this.getWidth();
            if (this.dir.getAxis() == Direction.Axis.Z) {
                l = 1.0;
            } else {
                j = 1.0;
            }

            j /= 32.0;
            k /= 32.0;
            l /= 32.0;
            this.setShape(new Box(d - j, e - k, f - l, d + j, e + k, f + l));
        }
    }

    private double getPositionOffset(int length) {
        return length % 32 == 0 ? 0.5 : 0.0;
    }

    @Override
    public void tick() {
        this.lastX = this.x;
        this.lastY = this.y;
        this.lastZ = this.z;
        if (this.ticksSinceValidation++ == 100 && !this.world.isClient) {
            this.ticksSinceValidation = 0;
            if (!this.removed && !this.canSurvive()) {
                this.remove();
                this.onAttack(null);
            }
        }
    }

    public boolean canSurvive() {
        if (!this.world.getCollisions(this, this.getShape()).isEmpty()) {
            return false;
        }

        int i = Math.max(1, this.getWidth() / 16);
        int j = Math.max(1, this.getHeight() / 16);
        BlockPos blockPos = this.pos.offset(this.dir.getOpposite());
        Direction direction = this.dir.counterClockwiseY();

        for (int k = 0; k < i; k++) {
            for (int l = 0; l < j; l++) {
                BlockPos blockPos2 = blockPos.offset(direction, k).up(l);
                Block block = this.world.getBlockState(blockPos2).getBlock();
                if (!block.getMaterial().isSolid() && !DiodeBlock.isDiode(block)) {
                    return false;
                }
            }
        }

        for (Entity entity : this.world.getEntities(this, this.getShape())) {
            if (entity instanceof DecorationEntity) {
                return false;
            }
        }

        return true;
    }

    @Override
    public boolean hasCollision() {
        return true;
    }

    @Override
    public boolean onPunched(Entity attacker) {
        return attacker instanceof PlayerEntity ? this.takeDamage(DamageSource.player((PlayerEntity)attacker), 0.0F) : false;
    }

    @Override
    public Direction getHorizontalFacing() {
        return this.dir;
    }

    @Override
    public boolean takeDamage(DamageSource source, float amount) {
        if (this.isInvulnerable(source)) {
            return false;
        }

        if (!this.removed && !this.world.isClient) {
            this.remove();
            this.markDamaged();
            this.onAttack(source.getAttacker());
        }

        return true;
    }

    @Override
    public void move(double dx, double dy, double dz) {
        if (!this.world.isClient && !this.removed && dx * dx + dy * dy + dz * dz > 0.0) {
            this.remove();
            this.onAttack(null);
        }
    }

    @Override
    public void addVelocity(double dx, double dy, double dz) {
        if (!this.world.isClient && !this.removed && dx * dx + dy * dy + dz * dz > 0.0) {
            this.remove();
            this.onAttack(null);
        }
    }

    @Override
    public void writeCustomNbt(NbtCompound nbt) {
        nbt.putByte("Facing", (byte)this.dir.getIdHorizontal());
        nbt.putInt("TileX", this.getBlockPos().getX());
        nbt.putInt("TileY", this.getBlockPos().getY());
        nbt.putInt("TileZ", this.getBlockPos().getZ());
    }

    @Override
    public void readCustomNbt(NbtCompound nbt) {
        this.pos = new BlockPos(nbt.getInt("TileX"), nbt.getInt("TileY"), nbt.getInt("TileZ"));
        Direction direction;
        if (nbt.contains("Direction", 99)) {
            direction = Direction.byIdHorizontal(nbt.getByte("Direction"));
            this.pos = this.pos.offset(direction);
        } else if (nbt.contains("Facing", 99)) {
            direction = Direction.byIdHorizontal(nbt.getByte("Facing"));
        } else {
            direction = Direction.byIdHorizontal(nbt.getByte("Dir"));
        }

        this.setDirection(direction);
    }

    public abstract int getWidth();

    public abstract int getHeight();

    public abstract void onAttack(Entity entity);

    @Override
    protected boolean shouldSetPositionOnLoad() {
        return false;
    }

    @Override
    public void setPosition(double x, double y, double z) {
        this.x = x;
        this.y = y;
        this.z = z;
        BlockPos blockPos = this.pos;
        this.pos = new BlockPos(x, y, z);
        if (!this.pos.equals(blockPos)) {
            this.updateShape();
            this.velocityDirty = true;
        }
    }

    public BlockPos getBlockPos() {
        return this.pos;
    }
}
