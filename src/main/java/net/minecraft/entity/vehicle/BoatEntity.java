package net.minecraft.entity.vehicle;

import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.ProjectileDamageSource;
import net.minecraft.entity.living.LivingEntity;
import net.minecraft.entity.living.player.PlayerEntity;
import net.minecraft.entity.particle.ParticleType;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

public class BoatEntity extends Entity {
    private boolean empty = true;
    private double speedBoost = 0.07;
    private int lerpSteps;
    private double lerpX;
    private double lerpY;
    private double lerpZ;
    private double lerpYaw;
    private double lerpPitch;
    private double lerpVelocityX;
    private double lerpVelocityY;
    private double lerpVelocityZ;

    public BoatEntity(World world) {
        super(world);
        this.blocksBuilding = true;
        this.setSize(1.5F, 0.6F);
    }

    @Override
    protected boolean makesSteps() {
        return false;
    }

    @Override
    protected void registerSyncedData() {
        this.syncedData.register(17, new Integer(0));
        this.syncedData.register(18, new Integer(1));
        this.syncedData.register(19, new Float(0.0F));
    }

    @Override
    public Box getCollisionAgainstShape(Entity other) {
        return other.getShape();
    }

    @Override
    public Box getCollisionShape() {
        return this.getShape();
    }

    @Override
    public boolean isPushable() {
        return true;
    }

    public BoatEntity(World world, double x, double y, double z) {
        this(world);
        this.setPosition(x, y, z);
        this.velocityX = 0.0;
        this.velocityY = 0.0;
        this.velocityZ = 0.0;
        this.lastX = x;
        this.lastY = y;
        this.lastZ = z;
    }

    @Override
    public double getMountHeight() {
        return -0.3;
    }

    @Override
    public boolean takeDamage(DamageSource source, float amount) {
        if (this.isInvulnerable(source)) {
            return false;
        }

        if (!this.world.isClient && !this.removed) {
            if (this.rider != null && this.rider == source.getAttacker() && source instanceof ProjectileDamageSource) {
                return false;
            }

            this.setDamagedSwingDirection(-this.getDamagedSwingDirection());
            this.setDamagedTimer(10);
            this.setDamage(this.getDamage() + amount * 10.0F);
            this.markDamaged();
            boolean bl = source.getAttacker() instanceof PlayerEntity && ((PlayerEntity)source.getAttacker()).abilities.creativeMode;
            if (bl || this.getDamage() > 40.0F) {
                if (this.rider != null) {
                    this.rider.startRiding(this);
                }

                if (!bl && this.world.getGameRules().getBoolean("doEntityDrops")) {
                    this.dropItem(Items.BOAT, 1, 0.0F);
                }

                this.remove();
            }

            return true;
        } else {
            return true;
        }
    }

    @Override
    public void animateDamage() {
        this.setDamagedSwingDirection(-this.getDamagedSwingDirection());
        this.setDamagedTimer(10);
        this.setDamage(this.getDamage() * 11.0F);
    }

    @Override
    public boolean hasCollision() {
        return !this.removed;
    }

    @Override
    public void lerpPositionAndAngles(double x, double y, double z, float yaw, float pitch, int steps, boolean teleport) {
        if (teleport && this.rider != null) {
            this.lastX = this.x = x;
            this.lastY = this.y = y;
            this.lastZ = this.z = z;
            this.yaw = yaw;
            this.pitch = pitch;
            this.lerpSteps = 0;
            this.setPosition(x, y, z);
            this.velocityX = this.lerpVelocityX = 0.0;
            this.velocityY = this.lerpVelocityY = 0.0;
            this.velocityZ = this.lerpVelocityZ = 0.0;
        } else {
            if (this.empty) {
                this.lerpSteps = steps + 5;
            } else {
                double d = x - this.x;
                double e = y - this.y;
                double f = z - this.z;
                double g = d * d + e * e + f * f;
                if (!(g > 1.0)) {
                    return;
                }

                this.lerpSteps = 3;
            }

            this.lerpX = x;
            this.lerpY = y;
            this.lerpZ = z;
            this.lerpYaw = yaw;
            this.lerpPitch = pitch;
            this.velocityX = this.lerpVelocityX;
            this.velocityY = this.lerpVelocityY;
            this.velocityZ = this.lerpVelocityZ;
        }
    }

    @Override
    public void lerpVelocity(double velocityX, double velocityY, double velocityZ) {
        this.lerpVelocityX = this.velocityX = velocityX;
        this.lerpVelocityY = this.velocityY = velocityY;
        this.lerpVelocityZ = this.velocityZ = velocityZ;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.getDamagedTimer() > 0) {
            this.setDamagedTimer(this.getDamagedTimer() - 1);
        }

        if (this.getDamage() > 0.0F) {
            this.setDamage(this.getDamage() - 1.0F);
        }

        this.lastX = this.x;
        this.lastY = this.y;
        this.lastZ = this.z;
        int i = 5;
        double d = 0.0;

        for (int j = 0; j < i; j++) {
            double e = this.getShape().minY + (this.getShape().maxY - this.getShape().minY) * (j + 0) / i - 0.125;
            double f = this.getShape().minY + (this.getShape().maxY - this.getShape().minY) * (j + 1) / i - 0.125;
            Box box = new Box(this.getShape().minX, e, this.getShape().minZ, this.getShape().maxX, f, this.getShape().maxZ);
            if (this.world.containsLiquid(box, Material.WATER)) {
                d += 1.0 / i;
            }
        }

        double g = Math.sqrt(this.velocityX * this.velocityX + this.velocityZ * this.velocityZ);
        if (g > 0.2975) {
            double h = Math.cos(this.yaw * Math.PI / 180.0);
            double k = Math.sin(this.yaw * Math.PI / 180.0);

            for (int l = 0; l < 1.0 + g * 60.0; l++) {
                double m = this.random.nextFloat() * 2.0F - 1.0F;
                double n = (this.random.nextInt(2) * 2 - 1) * 0.7;
                if (this.random.nextBoolean()) {
                    double o = this.x - h * m * 0.8 + k * n;
                    double p = this.z - k * m * 0.8 - h * n;
                    this.world.addParticle(ParticleType.WATER_SPLASH, o, this.y - 0.125, p, this.velocityX, this.velocityY, this.velocityZ);
                } else {
                    double q = this.x + h + k * m * 0.7;
                    double r = this.z + k - h * m * 0.7;
                    this.world.addParticle(ParticleType.WATER_SPLASH, q, this.y - 0.125, r, this.velocityX, this.velocityY, this.velocityZ);
                }
            }
        }

        if (this.world.isClient && this.empty) {
            if (this.lerpSteps > 0) {
                double s = this.x + (this.lerpX - this.x) / this.lerpSteps;
                double t = this.y + (this.lerpY - this.y) / this.lerpSteps;
                double u = this.z + (this.lerpZ - this.z) / this.lerpSteps;
                double v = MathHelper.wrapDegrees(this.lerpYaw - this.yaw);
                this.yaw = (float)(this.yaw + v / this.lerpSteps);
                this.pitch = (float)(this.pitch + (this.lerpPitch - this.pitch) / this.lerpSteps);
                this.lerpSteps--;
                this.setPosition(s, t, u);
                this.setRotation(this.yaw, this.pitch);
            } else {
                double w = this.x + this.velocityX;
                double x = this.y + this.velocityY;
                double y = this.z + this.velocityZ;
                this.setPosition(w, x, y);
                if (this.onGround) {
                    this.velocityX *= 0.5;
                    this.velocityY *= 0.5;
                    this.velocityZ *= 0.5;
                }

                this.velocityX *= 0.99F;
                this.velocityY *= 0.95F;
                this.velocityZ *= 0.99F;
            }
        } else {
            if (d < 1.0) {
                double z = d * 2.0 - 1.0;
                this.velocityY += 0.04F * z;
            } else {
                if (this.velocityY < 0.0) {
                    this.velocityY /= 2.0;
                }

                this.velocityY += 0.007F;
            }

            if (this.rider instanceof LivingEntity) {
                LivingEntity livingEntity = (LivingEntity)this.rider;
                float aa = this.rider.yaw + -livingEntity.sidewaysSpeed * 90.0F;
                this.velocityX = this.velocityX + -Math.sin(aa * (float) Math.PI / 180.0F) * this.speedBoost * livingEntity.forwardSpeed * 0.05F;
                this.velocityZ = this.velocityZ + Math.cos(aa * (float) Math.PI / 180.0F) * this.speedBoost * livingEntity.forwardSpeed * 0.05F;
            }

            double ab = Math.sqrt(this.velocityX * this.velocityX + this.velocityZ * this.velocityZ);
            if (ab > 0.35) {
                double ac = 0.35 / ab;
                this.velocityX *= ac;
                this.velocityZ *= ac;
                ab = 0.35;
            }

            if (ab > g && this.speedBoost < 0.35) {
                this.speedBoost = this.speedBoost + (0.35 - this.speedBoost) / 35.0;
                if (this.speedBoost > 0.35) {
                    this.speedBoost = 0.35;
                }
            } else {
                this.speedBoost = this.speedBoost - (this.speedBoost - 0.07) / 35.0;
                if (this.speedBoost < 0.07) {
                    this.speedBoost = 0.07;
                }
            }

            for (int ad = 0; ad < 4; ad++) {
                int ae = MathHelper.floor(this.x + (ad % 2 - 0.5) * 0.8);
                int af = MathHelper.floor(this.z + (ad / 2 - 0.5) * 0.8);

                for (int ag = 0; ag < 2; ag++) {
                    int ah = MathHelper.floor(this.y) + ag;
                    BlockPos blockPos = new BlockPos(ae, ah, af);
                    Block block = this.world.getBlockState(blockPos).getBlock();
                    if (block == Blocks.SNOW_LAYER) {
                        this.world.removeBlock(blockPos);
                        this.collidingHorizontally = false;
                    } else if (block == Blocks.LILY_PAD) {
                        this.world.breakBlock(blockPos, true);
                        this.collidingHorizontally = false;
                    }
                }
            }

            if (this.onGround) {
                this.velocityX *= 0.5;
                this.velocityY *= 0.5;
                this.velocityZ *= 0.5;
            }

            this.move(this.velocityX, this.velocityY, this.velocityZ);
            if (!this.collidingHorizontally || !(g > 0.2975)) {
                this.velocityX *= 0.99F;
                this.velocityY *= 0.95F;
                this.velocityZ *= 0.99F;
            } else if (!this.world.isClient && !this.removed) {
                this.remove();
                if (this.world.getGameRules().getBoolean("doEntityDrops")) {
                    for (int ai = 0; ai < 3; ai++) {
                        this.dropItem(Item.byBlock(Blocks.PLANKS), 1, 0.0F);
                    }

                    for (int aj = 0; aj < 2; aj++) {
                        this.dropItem(Items.STICK, 1, 0.0F);
                    }
                }
            }

            this.pitch = 0.0F;
            double ak = this.yaw;
            double al = this.lastX - this.x;
            double am = this.lastZ - this.z;
            if (al * al + am * am > 0.001) {
                ak = (float)(MathHelper.fastAtan2(am, al) * 180.0 / Math.PI);
            }

            double an = MathHelper.wrapDegrees(ak - this.yaw);
            if (an > 20.0) {
                an = 20.0;
            }

            if (an < -20.0) {
                an = -20.0;
            }

            this.yaw = (float)(this.yaw + an);
            this.setRotation(this.yaw, this.pitch);
            if (!this.world.isClient) {
                List<Entity> list = this.world.getEntities(this, this.getShape().grown(0.2F, 0.0, 0.2F));
                if (list != null && !list.isEmpty()) {
                    for (int ao = 0; ao < list.size(); ao++) {
                        Entity entity = list.get(ao);
                        if (entity != this.rider && entity.isPushable() && entity instanceof BoatEntity) {
                            entity.push(this);
                        }
                    }
                }

                if (this.rider != null && this.rider.removed) {
                    this.rider = null;
                }
            }
        }
    }

    @Override
    public void updateRiderPositon() {
        if (this.rider != null) {
            double d = Math.cos(this.yaw * Math.PI / 180.0) * 0.4;
            double e = Math.sin(this.yaw * Math.PI / 180.0) * 0.4;
            this.rider.setPosition(this.x + d, this.y + this.getMountHeight() + this.rider.getRideHeight(), this.z + e);
        }
    }

    @Override
    protected void writeCustomNbt(NbtCompound nbt) {
    }

    @Override
    protected void readCustomNbt(NbtCompound nbt) {
    }

    @Override
    public boolean interact(PlayerEntity player) {
        if (this.rider != null && this.rider instanceof PlayerEntity && this.rider != player) {
            return true;
        }

        if (!this.world.isClient) {
            player.startRiding(this);
        }

        return true;
    }

    @Override
    protected void checkFallDamage(double dy, boolean landed, Block block, BlockPos pos) {
        if (landed) {
            if (this.fallDistance > 3.0F) {
                this.takeFallDamage(this.fallDistance, 1.0F);
                if (!this.world.isClient && !this.removed) {
                    this.remove();
                    if (this.world.getGameRules().getBoolean("doEntityDrops")) {
                        for (int i = 0; i < 3; i++) {
                            this.dropItem(Item.byBlock(Blocks.PLANKS), 1, 0.0F);
                        }

                        for (int j = 0; j < 2; j++) {
                            this.dropItem(Items.STICK, 1, 0.0F);
                        }
                    }
                }

                this.fallDistance = 0.0F;
            }
        } else if (this.world.getBlockState(new BlockPos(this).down()).getBlock().getMaterial() != Material.WATER && dy < 0.0) {
            this.fallDistance = (float)(this.fallDistance - dy);
        }
    }

    public void setDamage(float damage) {
        this.syncedData.update(19, damage);
    }

    public float getDamage() {
        return this.syncedData.getFloat(19);
    }

    public void setDamagedTimer(int ticks) {
        this.syncedData.update(17, ticks);
    }

    public int getDamagedTimer() {
        return this.syncedData.getInt(17);
    }

    public void setDamagedSwingDirection(int dir) {
        this.syncedData.update(18, dir);
    }

    public int getDamagedSwingDirection() {
        return this.syncedData.getInt(18);
    }

    public void setEmpty(boolean empty) {
        this.empty = empty;
    }
}
