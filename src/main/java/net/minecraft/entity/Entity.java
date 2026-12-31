package net.minecraft.entity;

import java.util.List;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.Callable;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.FenceBlock;
import net.minecraft.block.FenceGateBlock;
import net.minecraft.block.LiquidBlock;
import net.minecraft.block.WallBlock;
import net.minecraft.block.material.Material;
import net.minecraft.block.pattern.BlockPattern;
import net.minecraft.block.state.BlockState;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.ProtectionEnchantment;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.SyncedData;
import net.minecraft.entity.global.LightningBoltEntity;
import net.minecraft.entity.living.LivingEntity;
import net.minecraft.entity.living.player.PlayerEntity;
import net.minecraft.entity.particle.ParticleType;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.locale.I18n;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtDouble;
import net.minecraft.nbt.NbtFloat;
import net.minecraft.nbt.NbtList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.source.CommandResults;
import net.minecraft.server.command.source.CommandSource;
import net.minecraft.server.entity.living.player.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.HoverEvent;
import net.minecraft.text.LiteralText;
import net.minecraft.text.Text;
import net.minecraft.util.crash.CrashException;
import net.minecraft.util.crash.CrashReport;
import net.minecraft.util.crash.CrashReportCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.HitResult;
import net.minecraft.world.World;
import net.minecraft.world.explosion.Explosion;
import net.ornithemc.feather.constants.Dimensions;
import net.ornithemc.feather.constants.NbtTypes;

public abstract class Entity implements CommandSource {
    private static final Box INITIAL_SHAPE = new Box(0.0, 0.0, 0.0, 0.0, 0.0, 0.0);
    private static int nextNetworkId;
    private int networkId;
    public double viewDistanceScaling;
    public boolean blocksBuilding;
    public Entity rider;
    public Entity vehicle;
    public boolean teleporting;
    public World world;
    public double lastX;
    public double lastY;
    public double lastZ;
    public double x;
    public double y;
    public double z;
    public double velocityX;
    public double velocityY;
    public double velocityZ;
    public float yaw;
    public float pitch;
    public float lastYaw;
    public float lastPitch;
    private Box shape;
    public boolean onGround;
    public boolean collidingHorizontally;
    public boolean collidingVertically;
    public boolean colliding;
    public boolean damaged;
    protected boolean inCobweb;
    private boolean outsideWorldBorder;
    public boolean removed;
    public float width;
    public float height;
    public float lastWalkDistance;
    public float walkDistance;
    public float distanceMoved;
    public float fallDistance;
    private int blocksWalkedOn;
    public double prevX;
    public double prevY;
    public double prevZ;
    public float stepHeight;
    public boolean noClip;
    public float pushSpeedReduction;
    protected Random random;
    public int ticks;
    public int safeOnFireTime;
    private int onFireTimer;
    protected boolean inWater;
    public int invulnerableTimer;
    protected boolean firstTick;
    protected boolean immuneToFire;
    protected SyncedData syncedData;
    private double ridingEntityPitchDelta;
    private double ridingEntityYawDelta;
    public boolean inChunk;
    public int chunkX;
    public int chunkY;
    public int chunkZ;
    public int lastKnownX;
    public int lastKnownY;
    public int lastKnownZ;
    public boolean ignoreCameraFrustum;
    public boolean velocityDirty;
    public int portalCooldown;
    protected boolean inPortal;
    protected int portalTime;
    public int dimension;
    protected BlockPos lastPortalPos;
    protected Vec3d lastPortalOffset;
    protected Direction lastPortalFacing;
    private boolean invulnerable;
    protected UUID uuid;
    private final CommandResults commandResults;

    public int getNetworkId() {
        return this.networkId;
    }

    public void setNetworkId(int id) {
        this.networkId = id;
    }

    public void discard() {
        this.remove();
    }

    public Entity(World world) {
        this.networkId = nextNetworkId++;
        this.viewDistanceScaling = 1.0;
        this.shape = INITIAL_SHAPE;
        this.width = 0.6F;
        this.height = 1.8F;
        this.blocksWalkedOn = 1;
        this.random = new Random();
        this.safeOnFireTime = 1;
        this.firstTick = true;
        this.uuid = MathHelper.nextUuid(this.random);
        this.commandResults = new CommandResults();
        this.world = world;
        this.setPosition(0.0, 0.0, 0.0);
        if (world != null) {
            this.dimension = world.dimension.getId();
        }

        this.syncedData = new SyncedData(this);
        this.syncedData.register(0, (byte)0);
        this.syncedData.register(1, (short)300);
        this.syncedData.register(3, (byte)0);
        this.syncedData.register(2, "");
        this.syncedData.register(4, (byte)0);
        this.registerSyncedData();
    }

    protected abstract void registerSyncedData();

    public SyncedData getSyncedData() {
        return this.syncedData;
    }

    @Override
    public boolean equals(Object object) {
        return object instanceof Entity ? ((Entity)object).networkId == this.networkId : false;
    }

    @Override
    public int hashCode() {
        return this.networkId;
    }

    protected void resetPos() {
        if (this.world != null) {
            while (this.y > 0.0 && this.y < 256.0) {
                this.setPosition(this.x, this.y, this.z);
                if (this.world.getCollisions(this, this.getShape()).isEmpty()) {
                    break;
                }

                this.y++;
            }

            this.velocityX = this.velocityY = this.velocityZ = 0.0;
            this.pitch = 0.0F;
        }
    }

    public void remove() {
        this.removed = true;
    }

    protected void setSize(float width, float height) {
        if (width != this.width || height != this.height) {
            float f = this.width;
            this.width = width;
            this.height = height;
            this.setShape(
                new Box(
                    this.getShape().minX,
                    this.getShape().minY,
                    this.getShape().minZ,
                    this.getShape().minX + this.width,
                    this.getShape().minY + this.height,
                    this.getShape().minZ + this.width
                )
            );
            if (this.width > f && !this.firstTick && !this.world.isClient) {
                this.move(f - this.width, 0.0, f - this.width);
            }
        }
    }

    protected void setRotation(float yaw, float pitch) {
        this.yaw = yaw % 360.0F;
        this.pitch = pitch % 360.0F;
    }

    public void setPosition(double x, double y, double z) {
        this.x = x;
        this.y = y;
        this.z = z;
        float f = this.width / 2.0F;
        float g = this.height;
        this.setShape(new Box(x - f, y, z - f, x + f, y + g, z + f));
    }

    public void updateLocalPlayerCamera(float yaw, float pitch) {
        float f = this.pitch;
        float g = this.yaw;
        this.yaw = (float)(this.yaw + yaw * 0.15);
        this.pitch = (float)(this.pitch - pitch * 0.15);
        this.pitch = MathHelper.clamp(this.pitch, -90.0F, 90.0F);
        this.lastPitch = this.lastPitch + (this.pitch - f);
        this.lastYaw = this.lastYaw + (this.yaw - g);
    }

    public void tick() {
        this.baseTick();
    }

    public void baseTick() {
        this.world.profiler.push("entityBaseTick");
        if (this.vehicle != null && this.vehicle.removed) {
            this.vehicle = null;
        }

        this.lastWalkDistance = this.walkDistance;
        this.lastX = this.x;
        this.lastY = this.y;
        this.lastZ = this.z;
        this.lastPitch = this.pitch;
        this.lastYaw = this.yaw;
        if (!this.world.isClient && this.world instanceof ServerWorld) {
            this.world.profiler.push("portal");
            MinecraftServer minecraftServer = ((ServerWorld)this.world).getServer();
            int i = this.getMaxNetherPortalTime();
            if (this.inPortal) {
                if (minecraftServer.isNetherAllowed()) {
                    if (this.vehicle == null && this.portalTime++ >= i) {
                        this.portalTime = i;
                        this.portalCooldown = this.getPortalCooldown();
                        int j;
                        if (this.world.dimension.getId() == Dimensions.NETHER) {
                            j = 0;
                        } else {
                            j = -1;
                        }

                        this.changeDimension(j);
                    }

                    this.inPortal = false;
                }
            } else {
                if (this.portalTime > 0) {
                    this.portalTime -= 4;
                }

                if (this.portalTime < 0) {
                    this.portalTime = 0;
                }
            }

            if (this.portalCooldown > 0) {
                this.portalCooldown--;
            }

            this.world.profiler.pop();
        }

        this.tickSprintingEffect();
        this.checkWaterCollisions();
        if (this.world.isClient) {
            this.onFireTimer = 0;
        } else if (this.onFireTimer > 0) {
            if (this.immuneToFire) {
                this.onFireTimer -= 4;
                if (this.onFireTimer < 0) {
                    this.onFireTimer = 0;
                }
            } else {
                if (this.onFireTimer % 20 == 0) {
                    this.takeDamage(DamageSource.ON_FIRE, 1.0F);
                }

                this.onFireTimer--;
            }
        }

        if (this.isInLava()) {
            this.takeLavaDamage();
            this.fallDistance *= 0.5F;
        }

        if (this.y < -64.0) {
            this.voidTick();
        }

        if (!this.world.isClient) {
            this.setFlag(0, this.onFireTimer > 0);
        }

        this.firstTick = false;
        this.world.profiler.pop();
    }

    public int getMaxNetherPortalTime() {
        return 0;
    }

    protected void takeLavaDamage() {
        if (!this.immuneToFire) {
            this.takeDamage(DamageSource.LAVA, 4.0F);
            this.setOnFireFor(15);
        }
    }

    public void setOnFireFor(int seconds) {
        int i = seconds * 20;
        i = ProtectionEnchantment.modifyOnFireTimer(this, i);
        if (this.onFireTimer < i) {
            this.onFireTimer = i;
        }
    }

    public void extinguish() {
        this.onFireTimer = 0;
    }

    protected void voidTick() {
        this.remove();
    }

    public boolean canMove(double dx, double dy, double dz) {
        Box box = this.getShape().moved(dx, dy, dz);
        return this.doesNotCollide(box);
    }

    private boolean doesNotCollide(Box box) {
        return this.world.getCollisions(this, box).isEmpty() && !this.world.containsLiquid(box);
    }

    public void move(double dx, double dy, double dz) {
        if (this.noClip) {
            this.setShape(this.getShape().moved(dx, dy, dz));
            this.setPositionFromShape();
        } else {
            this.world.profiler.push("move");
            double d = this.x;
            double e = this.y;
            double f = this.z;
            if (this.inCobweb) {
                this.inCobweb = false;
                dx *= 0.25;
                dy *= 0.05F;
                dz *= 0.25;
                this.velocityX = 0.0;
                this.velocityY = 0.0;
                this.velocityZ = 0.0;
            }

            double g = dx;
            double h = dy;
            double i = dz;
            boolean bl = this.onGround && this.isSneaking() && this instanceof PlayerEntity;
            if (bl) {
                double j = 0.05;

                while (dx != 0.0 && this.world.getCollisions(this, this.getShape().moved(dx, -1.0, 0.0)).isEmpty()) {
                    if (dx < j && dx >= -j) {
                        dx = 0.0;
                    } else if (dx > 0.0) {
                        dx -= j;
                    } else {
                        dx += j;
                    }

                    g = dx;
                }

                for (; dz != 0.0 && this.world.getCollisions(this, this.getShape().moved(0.0, -1.0, dz)).isEmpty(); i = dz) {
                    if (dz < j && dz >= -j) {
                        dz = 0.0;
                    } else if (dz > 0.0) {
                        dz -= j;
                    } else {
                        dz += j;
                    }
                }

                for (; dx != 0.0 && dz != 0.0 && this.world.getCollisions(this, this.getShape().moved(dx, -1.0, dz)).isEmpty(); i = dz) {
                    if (dx < j && dx >= -j) {
                        dx = 0.0;
                    } else if (dx > 0.0) {
                        dx -= j;
                    } else {
                        dx += j;
                    }

                    g = dx;
                    if (dz < j && dz >= -j) {
                        dz = 0.0;
                    } else if (dz > 0.0) {
                        dz -= j;
                    } else {
                        dz += j;
                    }
                }
            }

            List<Box> list = this.world.getCollisions(this, this.getShape().expanded(dx, dy, dz));
            Box box = this.getShape();

            for (Box box2 : list) {
                dy = box2.intersectY(this.getShape(), dy);
            }

            this.setShape(this.getShape().moved(0.0, dy, 0.0));
            boolean bl2 = this.onGround || h != dy && h < 0.0;

            for (Box box3 : list) {
                dx = box3.intersectX(this.getShape(), dx);
            }

            this.setShape(this.getShape().moved(dx, 0.0, 0.0));

            for (Box box4 : list) {
                dz = box4.intersectZ(this.getShape(), dz);
            }

            this.setShape(this.getShape().moved(0.0, 0.0, dz));
            if (this.stepHeight > 0.0F && bl2 && (g != dx || i != dz)) {
                double k = dx;
                double l = dy;
                double m = dz;
                Box box5 = this.getShape();
                this.setShape(box);
                dx = g;
                dy = this.stepHeight;
                dz = i;
                List<Box> list2 = this.world.getCollisions(this, this.getShape().expanded(dx, dy, dz));
                Box box6 = this.getShape();
                Box box7 = box6.expanded(dx, 0.0, dz);
                double n = dy;

                for (Box box8 : list2) {
                    n = box8.intersectY(box7, n);
                }

                box6 = box6.moved(0.0, n, 0.0);
                double o = dx;

                for (Box box9 : list2) {
                    o = box9.intersectX(box6, o);
                }

                box6 = box6.moved(o, 0.0, 0.0);
                double p = dz;

                for (Box box10 : list2) {
                    p = box10.intersectZ(box6, p);
                }

                box6 = box6.moved(0.0, 0.0, p);
                Box box11 = this.getShape();
                double q = dy;

                for (Box box12 : list2) {
                    q = box12.intersectY(box11, q);
                }

                box11 = box11.moved(0.0, q, 0.0);
                double r = dx;

                for (Box box13 : list2) {
                    r = box13.intersectX(box11, r);
                }

                box11 = box11.moved(r, 0.0, 0.0);
                double s = dz;

                for (Box box14 : list2) {
                    s = box14.intersectZ(box11, s);
                }

                box11 = box11.moved(0.0, 0.0, s);
                double t = o * o + p * p;
                double u = r * r + s * s;
                if (t > u) {
                    dx = o;
                    dz = p;
                    dy = -n;
                    this.setShape(box6);
                } else {
                    dx = r;
                    dz = s;
                    dy = -q;
                    this.setShape(box11);
                }

                for (Box box15 : list2) {
                    dy = box15.intersectY(this.getShape(), dy);
                }

                this.setShape(this.getShape().moved(0.0, dy, 0.0));
                if (k * k + m * m >= dx * dx + dz * dz) {
                    dx = k;
                    dy = l;
                    dz = m;
                    this.setShape(box5);
                }
            }

            this.world.profiler.pop();
            this.world.profiler.push("rest");
            this.setPositionFromShape();
            this.collidingHorizontally = g != dx || i != dz;
            this.collidingVertically = h != dy;
            this.onGround = this.collidingVertically && h < 0.0;
            this.colliding = this.collidingHorizontally || this.collidingVertically;
            int v = MathHelper.floor(this.x);
            int w = MathHelper.floor(this.y - 0.2F);
            int x = MathHelper.floor(this.z);
            BlockPos blockPos = new BlockPos(v, w, x);
            Block block = this.world.getBlockState(blockPos).getBlock();
            if (block.getMaterial() == Material.AIR) {
                Block block2 = this.world.getBlockState(blockPos.down()).getBlock();
                if (block2 instanceof FenceBlock || block2 instanceof WallBlock || block2 instanceof FenceGateBlock) {
                    block = block2;
                    blockPos = blockPos.down();
                }
            }

            this.checkFallDamage(dy, this.onGround, block, blockPos);
            if (g != dx) {
                this.velocityX = 0.0;
            }

            if (i != dz) {
                this.velocityZ = 0.0;
            }

            if (h != dy) {
                block.beforeCollision(this.world, this);
            }

            if (this.makesSteps() && !bl && this.vehicle == null) {
                double y = this.x - d;
                double z = this.y - e;
                double aa = this.z - f;
                if (block != Blocks.LADDER) {
                    z = 0.0;
                }

                if (block != null && this.onGround) {
                    block.onSteppedOn(this.world, blockPos, this);
                }

                this.walkDistance = (float)(this.walkDistance + MathHelper.sqrt(y * y + aa * aa) * 0.6);
                this.distanceMoved = (float)(this.distanceMoved + MathHelper.sqrt(y * y + z * z + aa * aa) * 0.6);
                if (this.distanceMoved > this.blocksWalkedOn && block.getMaterial() != Material.AIR) {
                    this.blocksWalkedOn = (int)this.distanceMoved + 1;
                    if (this.isInWater()) {
                        float ab = MathHelper.sqrt(
                                this.velocityX * this.velocityX * 0.2F + this.velocityY * this.velocityY + this.velocityZ * this.velocityZ * 0.2F
                            )
                            * 0.35F;
                        if (ab > 1.0F) {
                            ab = 1.0F;
                        }

                        this.playSound(this.getSwimSound(), ab, 1.0F + (this.random.nextFloat() - this.random.nextFloat()) * 0.4F);
                    }

                    this.playStepSound(blockPos, block);
                }
            }

            try {
                this.checkBlockCollisions();
            } catch (Throwable throwable) {
                CrashReport crashReport = CrashReport.of(throwable, "Checking entity block collision");
                CrashReportCategory crashReportCategory = crashReport.addCategory("Entity being checked for collision");
                this.populateCrashReport(crashReportCategory);
                throw new CrashException(crashReport);
            }

            boolean bl3 = this.isInWaterOrRain();
            if (this.world.containsFireSource(this.getShape().contract(0.001, 0.001, 0.001))) {
                this.takeFireDamage(1);
                if (!bl3) {
                    this.onFireTimer++;
                    if (this.onFireTimer == 0) {
                        this.setOnFireFor(8);
                    }
                }
            } else if (this.onFireTimer <= 0) {
                this.onFireTimer = -this.safeOnFireTime;
            }

            if (bl3 && this.onFireTimer > 0) {
                this.playSound("random.fizz", 0.7F, 1.6F + (this.random.nextFloat() - this.random.nextFloat()) * 0.4F);
                this.onFireTimer = -this.safeOnFireTime;
            }

            this.world.profiler.pop();
        }
    }

    private void setPositionFromShape() {
        this.x = (this.getShape().minX + this.getShape().maxX) / 2.0;
        this.y = this.getShape().minY;
        this.z = (this.getShape().minZ + this.getShape().maxZ) / 2.0;
    }

    protected String getSwimSound() {
        return "game.neutral.swim";
    }

    protected void checkBlockCollisions() {
        BlockPos blockPos = new BlockPos(this.getShape().minX + 0.001, this.getShape().minY + 0.001, this.getShape().minZ + 0.001);
        BlockPos blockPos2 = new BlockPos(this.getShape().maxX - 0.001, this.getShape().maxY - 0.001, this.getShape().maxZ - 0.001);
        if (this.world.isAreaLoaded(blockPos, blockPos2)) {
            for (int i = blockPos.getX(); i <= blockPos2.getX(); i++) {
                for (int j = blockPos.getY(); j <= blockPos2.getY(); j++) {
                    for (int k = blockPos.getZ(); k <= blockPos2.getZ(); k++) {
                        BlockPos blockPos3 = new BlockPos(i, j, k);
                        BlockState blockState = this.world.getBlockState(blockPos3);

                        try {
                            blockState.getBlock().onEntityCollision(this.world, blockPos3, blockState, this);
                        } catch (Throwable throwable) {
                            CrashReport crashReport = CrashReport.of(throwable, "Colliding entity with block");
                            CrashReportCategory crashReportCategory = crashReport.addCategory("Block being collided with");
                            CrashReportCategory.addBlockDetails(crashReportCategory, blockPos3, blockState);
                            throw new CrashException(crashReport);
                        }
                    }
                }
            }
        }
    }

    protected void playStepSound(BlockPos pos, Block block) {
        Block.Sounds sounds = block.sounds;
        if (this.world.getBlockState(pos.up()).getBlock() == Blocks.SNOW_LAYER) {
            sounds = Blocks.SNOW_LAYER.sounds;
            this.playSound(sounds.getStepSound(), sounds.getVolume() * 0.15F, sounds.getPitch());
        } else if (!block.getMaterial().isLiquid()) {
            this.playSound(sounds.getStepSound(), sounds.getVolume() * 0.15F, sounds.getPitch());
        }
    }

    public void playSound(String id, float volume, float pitch) {
        if (!this.isSilent()) {
            this.world.playSound(this, id, volume, pitch);
        }
    }

    public boolean isSilent() {
        return this.syncedData.getByte(4) == 1;
    }

    public void setSilent(boolean silent) {
        this.syncedData.update(4, Byte.valueOf((byte)(silent ? 1 : 0)));
    }

    protected boolean makesSteps() {
        return true;
    }

    protected void checkFallDamage(double dy, boolean landed, Block block, BlockPos pos) {
        if (landed) {
            if (this.fallDistance > 0.0F) {
                if (block != null) {
                    block.onFallenOn(this.world, pos, this, this.fallDistance);
                } else {
                    this.takeFallDamage(this.fallDistance, 1.0F);
                }

                this.fallDistance = 0.0F;
            }
        } else if (dy < 0.0) {
            this.fallDistance = (float)(this.fallDistance - dy);
        }
    }

    public Box getCollisionShape() {
        return null;
    }

    protected void takeFireDamage(int amount) {
        if (!this.immuneToFire) {
            this.takeDamage(DamageSource.FIRE, amount);
        }
    }

    public final boolean isImmuneToFire() {
        return this.immuneToFire;
    }

    public void takeFallDamage(float distance, float damageMultiplier) {
        if (this.rider != null) {
            this.rider.takeFallDamage(distance, damageMultiplier);
        }
    }

    public boolean isInWaterOrRain() {
        return this.inWater
            || this.world.isRaining(new BlockPos(this.x, this.y, this.z))
            || this.world.isRaining(new BlockPos(this.x, this.y + this.height, this.z));
    }

    public boolean isInWater() {
        return this.inWater;
    }

    public boolean checkWaterCollisions() {
        if (this.world.applyLiquidDrag(this.getShape().grown(0.0, -0.4F, 0.0).contract(0.001, 0.001, 0.001), Material.WATER, this)) {
            if (!this.inWater && !this.firstTick) {
                this.doSplashEffect();
            }

            this.fallDistance = 0.0F;
            this.inWater = true;
            this.onFireTimer = 0;
        } else {
            this.inWater = false;
        }

        return this.inWater;
    }

    protected void doSplashEffect() {
        float f = MathHelper.sqrt(this.velocityX * this.velocityX * 0.2F + this.velocityY * this.velocityY + this.velocityZ * this.velocityZ * 0.2F) * 0.2F;
        if (f > 1.0F) {
            f = 1.0F;
        }

        this.playSound(this.getSplashSound(), f, 1.0F + (this.random.nextFloat() - this.random.nextFloat()) * 0.4F);
        float g = MathHelper.floor(this.getShape().minY);

        for (int i = 0; i < 1.0F + this.width * 20.0F; i++) {
            float h = (this.random.nextFloat() * 2.0F - 1.0F) * this.width;
            float j = (this.random.nextFloat() * 2.0F - 1.0F) * this.width;
            this.world
                .addParticle(
                    ParticleType.WATER_BUBBLE,
                    this.x + h,
                    g + 1.0F,
                    this.z + j,
                    this.velocityX,
                    this.velocityY - this.random.nextFloat() * 0.2F,
                    this.velocityZ
                );
        }

        for (int k = 0; k < 1.0F + this.width * 20.0F; k++) {
            float l = (this.random.nextFloat() * 2.0F - 1.0F) * this.width;
            float m = (this.random.nextFloat() * 2.0F - 1.0F) * this.width;
            this.world.addParticle(ParticleType.WATER_SPLASH, this.x + l, g + 1.0F, this.z + m, this.velocityX, this.velocityY, this.velocityZ);
        }
    }

    public void tickSprintingEffect() {
        if (this.isSprinting() && !this.isInWater()) {
            this.doSprintingEffect();
        }
    }

    protected void doSprintingEffect() {
        int i = MathHelper.floor(this.x);
        int j = MathHelper.floor(this.y - 0.2F);
        int k = MathHelper.floor(this.z);
        BlockPos blockPos = new BlockPos(i, j, k);
        BlockState blockState = this.world.getBlockState(blockPos);
        Block block = blockState.getBlock();
        if (block.getRenderType() != -1) {
            this.world
                .addParticle(
                    ParticleType.BLOCK_CRACK,
                    this.x + (this.random.nextFloat() - 0.5) * this.width,
                    this.getShape().minY + 0.1,
                    this.z + (this.random.nextFloat() - 0.5) * this.width,
                    -this.velocityX * 4.0,
                    1.5,
                    -this.velocityZ * 4.0,
                    Block.serialize(blockState)
                );
        }
    }

    protected String getSplashSound() {
        return "game.neutral.swim.splash";
    }

    public boolean isSubmergedIn(Material liquid) {
        double d = this.y + this.getEyeHeight();
        BlockPos blockPos = new BlockPos(this.x, d, this.z);
        BlockState blockState = this.world.getBlockState(blockPos);
        Block block = blockState.getBlock();
        if (block.getMaterial() == liquid) {
            float f = LiquidBlock.getHeightLoss(blockState.getBlock().getMetadataFromState(blockState)) - 0.11111111F;
            float g = blockPos.getY() + 1 - f;
            boolean bl = d < g;
            return !bl && this instanceof PlayerEntity ? false : bl;
        } else {
            return false;
        }
    }

    public boolean isInLava() {
        return this.world.containsMaterial(this.getShape().grown(-0.1F, -0.4F, -0.1F), Material.LAVA);
    }

    public void updateVelocity(float sideways, float forwards, float scale) {
        float f = sideways * sideways + forwards * forwards;
        if (!(f < 1.0E-4F)) {
            f = MathHelper.sqrt(f);
            if (f < 1.0F) {
                f = 1.0F;
            }

            f = scale / f;
            sideways *= f;
            forwards *= f;
            float g = MathHelper.sin(this.yaw * (float) Math.PI / 180.0F);
            float h = MathHelper.cos(this.yaw * (float) Math.PI / 180.0F);
            this.velocityX += sideways * h - forwards * g;
            this.velocityZ += forwards * h + sideways * g;
        }
    }

    public int getLightLevel(float tickDelta) {
        BlockPos blockPos = new BlockPos(this.x, this.y + this.getEyeHeight(), this.z);
        return this.world.isChunkLoaded(blockPos) ? this.world.getLightColor(blockPos, 0) : 0;
    }

    public float getBrightness(float tickDelta) {
        BlockPos blockPos = new BlockPos(this.x, this.y + this.getEyeHeight(), this.z);
        return this.world.isChunkLoaded(blockPos) ? this.world.getBrightness(blockPos) : 0.0F;
    }

    public void setWorld(World world) {
        this.world = world;
    }

    public void updatePositionAndAngles(double x, double y, double z, float yaw, float pitch) {
        this.lastX = this.x = x;
        this.lastY = this.y = y;
        this.lastZ = this.z = z;
        this.lastYaw = this.yaw = yaw;
        this.lastPitch = this.pitch = pitch;
        double d = this.lastYaw - yaw;
        if (d < -180.0) {
            this.lastYaw += 360.0F;
        }

        if (d >= 180.0) {
            this.lastYaw -= 360.0F;
        }

        this.setPosition(this.x, this.y, this.z);
        this.setRotation(yaw, pitch);
    }

    public void refreshPositionAndAngles(BlockPos pos, float yaw, float pitch) {
        this.setPositionAndAngles(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, yaw, pitch);
    }

    public void setPositionAndAngles(double x, double y, double z, float yaw, float pitch) {
        this.prevX = this.lastX = this.x = x;
        this.prevY = this.lastY = this.y = y;
        this.prevZ = this.lastZ = this.z = z;
        this.yaw = yaw;
        this.pitch = pitch;
        this.setPosition(this.x, this.y, this.z);
    }

    public float distanceTo(Entity entity) {
        float f = (float)(this.x - entity.x);
        float g = (float)(this.y - entity.y);
        float h = (float)(this.z - entity.z);
        return MathHelper.sqrt(f * f + g * g + h * h);
    }

    public double squaredDistanceTo(double x, double y, double z) {
        double d = this.x - x;
        double e = this.y - y;
        double f = this.z - z;
        return d * d + e * e + f * f;
    }

    public double getSquaredDistanceTo(BlockPos pos) {
        return pos.squaredDistanceTo(this.x, this.y, this.z);
    }

    public double getSquaredDistanceToCenter(BlockPos pos) {
        return pos.squaredDistanceToCenter(this.x, this.y, this.z);
    }

    public double distanceTo(double x, double y, double z) {
        double d = this.x - x;
        double e = this.y - y;
        double f = this.z - z;
        return MathHelper.sqrt(d * d + e * e + f * f);
    }

    public double squaredDistanceTo(Entity entity) {
        double d = this.x - entity.x;
        double e = this.y - entity.y;
        double f = this.z - entity.z;
        return d * d + e * e + f * f;
    }

    public void onPlayerCollision(PlayerEntity player) {
    }

    public void push(Entity entity) {
        if (entity.rider != this && entity.vehicle != this) {
            if (!entity.noClip && !this.noClip) {
                double d = entity.x - this.x;
                double e = entity.z - this.z;
                double f = MathHelper.absMax(d, e);
                if (f >= 0.01F) {
                    f = MathHelper.sqrt(f);
                    d /= f;
                    e /= f;
                    double g = 1.0 / f;
                    if (g > 1.0) {
                        g = 1.0;
                    }

                    d *= g;
                    e *= g;
                    d *= 0.05F;
                    e *= 0.05F;
                    d *= 1.0F - this.pushSpeedReduction;
                    e *= 1.0F - this.pushSpeedReduction;
                    if (this.rider == null) {
                        this.addVelocity(-d, 0.0, -e);
                    }

                    if (entity.rider == null) {
                        entity.addVelocity(d, 0.0, e);
                    }
                }
            }
        }
    }

    public void addVelocity(double dx, double dy, double dz) {
        this.velocityX += dx;
        this.velocityY += dy;
        this.velocityZ += dz;
        this.velocityDirty = true;
    }

    protected void markDamaged() {
        this.damaged = true;
    }

    public boolean takeDamage(DamageSource source, float amount) {
        if (this.isInvulnerable(source)) {
            return false;
        }

        this.markDamaged();
        return false;
    }

    public Vec3d getRotationVector(float tickDelta) {
        if (tickDelta == 1.0F) {
            return this.getRotationVector(this.pitch, this.yaw);
        }

        float f = this.lastPitch + (this.pitch - this.lastPitch) * tickDelta;
        float g = this.lastYaw + (this.yaw - this.lastYaw) * tickDelta;
        return this.getRotationVector(f, g);
    }

    protected final Vec3d getRotationVector(float pitch, float yaw) {
        float f = MathHelper.cos(-yaw * (float) (Math.PI / 180.0) - (float) Math.PI);
        float g = MathHelper.sin(-yaw * (float) (Math.PI / 180.0) - (float) Math.PI);
        float h = -MathHelper.cos(-pitch * (float) (Math.PI / 180.0));
        float i = MathHelper.sin(-pitch * (float) (Math.PI / 180.0));
        return new Vec3d(g * h, i, f * h);
    }

    public Vec3d getEyePosition(float tickDelta) {
        if (tickDelta == 1.0F) {
            return new Vec3d(this.x, this.y + this.getEyeHeight(), this.z);
        }

        double d = this.lastX + (this.x - this.lastX) * tickDelta;
        double e = this.lastY + (this.y - this.lastY) * tickDelta + this.getEyeHeight();
        double f = this.lastZ + (this.z - this.lastZ) * tickDelta;
        return new Vec3d(d, e, f);
    }

    public HitResult rayTrace(double range, float tickDelta) {
        Vec3d vec3d = this.getEyePosition(tickDelta);
        Vec3d vec3d2 = this.getRotationVector(tickDelta);
        Vec3d vec3d3 = vec3d.add(vec3d2.x * range, vec3d2.y * range, vec3d2.z * range);
        return this.world.rayTrace(vec3d, vec3d3, false, false, true);
    }

    public boolean hasCollision() {
        return false;
    }

    public boolean isPushable() {
        return false;
    }

    public void takeKillScore(Entity victim, int score) {
    }

    public boolean shouldRender(double cameraX, double cameraY, double cameraZ) {
        double d = this.x - cameraX;
        double e = this.y - cameraY;
        double f = this.z - cameraZ;
        double g = d * d + e * e + f * f;
        return this.shouldRender(g);
    }

    public boolean shouldRender(double squaredDistanceToCamera) {
        double d = this.getShape().getAverageSideLength();
        if (Double.isNaN(d)) {
            d = 1.0;
        }

        d *= 64.0 * this.viewDistanceScaling;
        return squaredDistanceToCamera < d * d;
    }

    public boolean writeNbt(NbtCompound nbt) {
        String string = this.getTypeId();
        if (!this.removed && string != null) {
            nbt.putString("id", string);
            this.writeNbtWithoutId(nbt);
            return true;
        } else {
            return false;
        }
    }

    public boolean writeNbtIfNotMount(NbtCompound nbt) {
        String string = this.getTypeId();
        if (!this.removed && string != null && this.rider == null) {
            nbt.putString("id", string);
            this.writeNbtWithoutId(nbt);
            return true;
        } else {
            return false;
        }
    }

    public void writeNbtWithoutId(NbtCompound nbt) {
        try {
            nbt.put("Pos", this.toNbtList(this.x, this.y, this.z));
            nbt.put("Motion", this.toNbtList(this.velocityX, this.velocityY, this.velocityZ));
            nbt.put("Rotation", this.toNbtList(this.yaw, this.pitch));
            nbt.putFloat("FallDistance", this.fallDistance);
            nbt.putShort("Fire", (short)this.onFireTimer);
            nbt.putShort("Air", (short)this.getBreath());
            nbt.putBoolean("OnGround", this.onGround);
            nbt.putInt("Dimension", this.dimension);
            nbt.putBoolean("Invulnerable", this.invulnerable);
            nbt.putInt("PortalCooldown", this.portalCooldown);
            nbt.putLong("UUIDMost", this.getUuid().getMostSignificantBits());
            nbt.putLong("UUIDLeast", this.getUuid().getLeastSignificantBits());
            if (this.getCustomName() != null && this.getCustomName().length() > 0) {
                nbt.putString("CustomName", this.getCustomName());
                nbt.putBoolean("CustomNameVisible", this.isCustomNameVisible());
            }

            this.commandResults.writeNbt(nbt);
            if (this.isSilent()) {
                nbt.putBoolean("Silent", this.isSilent());
            }

            this.writeCustomNbt(nbt);
            if (this.vehicle != null) {
                NbtCompound nbtCompound = new NbtCompound();
                if (this.vehicle.writeNbt(nbtCompound)) {
                    nbt.put("Riding", nbtCompound);
                }
            }
        } catch (Throwable throwable) {
            CrashReport crashReport = CrashReport.of(throwable, "Saving entity NBT");
            CrashReportCategory crashReportCategory = crashReport.addCategory("Entity being saved");
            this.populateCrashReport(crashReportCategory);
            throw new CrashException(crashReport);
        }
    }

    public void readNbt(NbtCompound nbt) {
        try {
            NbtList nbtList = nbt.getList("Pos", NbtTypes.DOUBLE);
            NbtList nbtList2 = nbt.getList("Motion", NbtTypes.DOUBLE);
            NbtList nbtList3 = nbt.getList("Rotation", NbtTypes.FLOAT);
            this.velocityX = nbtList2.getDouble(0);
            this.velocityY = nbtList2.getDouble(1);
            this.velocityZ = nbtList2.getDouble(2);
            if (Math.abs(this.velocityX) > 10.0) {
                this.velocityX = 0.0;
            }

            if (Math.abs(this.velocityY) > 10.0) {
                this.velocityY = 0.0;
            }

            if (Math.abs(this.velocityZ) > 10.0) {
                this.velocityZ = 0.0;
            }

            this.lastX = this.prevX = this.x = nbtList.getDouble(0);
            this.lastY = this.prevY = this.y = nbtList.getDouble(1);
            this.lastZ = this.prevZ = this.z = nbtList.getDouble(2);
            this.lastYaw = this.yaw = nbtList3.getFloat(0);
            this.lastPitch = this.pitch = nbtList3.getFloat(1);
            this.setHeadYaw(this.yaw);
            this.setBodyYaw(this.yaw);
            this.fallDistance = nbt.getFloat("FallDistance");
            this.onFireTimer = nbt.getShort("Fire");
            this.setBreath(nbt.getShort("Air"));
            this.onGround = nbt.getBoolean("OnGround");
            this.dimension = nbt.getInt("Dimension");
            this.invulnerable = nbt.getBoolean("Invulnerable");
            this.portalCooldown = nbt.getInt("PortalCooldown");
            if (nbt.contains("UUIDMost", NbtTypes.LONG) && nbt.contains("UUIDLeast", NbtTypes.LONG)) {
                this.uuid = new UUID(nbt.getLong("UUIDMost"), nbt.getLong("UUIDLeast"));
            } else if (nbt.contains("UUID", NbtTypes.STRING)) {
                this.uuid = UUID.fromString(nbt.getString("UUID"));
            }

            this.setPosition(this.x, this.y, this.z);
            this.setRotation(this.yaw, this.pitch);
            if (nbt.contains("CustomName", NbtTypes.STRING) && nbt.getString("CustomName").length() > 0) {
                this.setCustomName(nbt.getString("CustomName"));
            }

            this.setCustomNameVisible(nbt.getBoolean("CustomNameVisible"));
            this.commandResults.readNbt(nbt);
            this.setSilent(nbt.getBoolean("Silent"));
            this.readCustomNbt(nbt);
            if (this.shouldSetPositionOnLoad()) {
                this.setPosition(this.x, this.y, this.z);
            }
        } catch (Throwable throwable) {
            CrashReport crashReport = CrashReport.of(throwable, "Loading entity NBT");
            CrashReportCategory crashReportCategory = crashReport.addCategory("Entity being loaded");
            this.populateCrashReport(crashReportCategory);
            throw new CrashException(crashReport);
        }
    }

    protected boolean shouldSetPositionOnLoad() {
        return true;
    }

    protected final String getTypeId() {
        return Entities.getKey(this);
    }

    protected abstract void readCustomNbt(NbtCompound nbt);

    protected abstract void writeCustomNbt(NbtCompound nbt);

    public void load() {
    }

    protected NbtList toNbtList(double... values) {
        NbtList nbtList = new NbtList();

        for (double d : values) {
            nbtList.addElement(new NbtDouble(d));
        }

        return nbtList;
    }

    protected NbtList toNbtList(float... values) {
        NbtList nbtList = new NbtList();

        for (float f : values) {
            nbtList.addElement(new NbtFloat(f));
        }

        return nbtList;
    }

    public ItemEntity dropItem(Item item, int count) {
        return this.dropItem(item, count, 0.0F);
    }

    public ItemEntity dropItem(Item item, int count, float offsetY) {
        return this.dropItem(new ItemStack(item, count, 0), offsetY);
    }

    public ItemEntity dropItem(ItemStack item, float offsetY) {
        if (item.size != 0 && item.getItem() != null) {
            ItemEntity itemEntity = new ItemEntity(this.world, this.x, this.y + offsetY, this.z, item);
            itemEntity.setDefaultPickUpDelay();
            this.world.addEntity(itemEntity);
            return itemEntity;
        } else {
            return null;
        }
    }

    public boolean isAlive() {
        return !this.removed;
    }

    public boolean isInWall() {
        if (this.noClip) {
            return false;
        }

        BlockPos.Mutable mutable = new BlockPos.Mutable(Integer.MIN_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE);

        for (int i = 0; i < 8; i++) {
            int j = MathHelper.floor(this.y + ((i >> 0) % 2 - 0.5F) * 0.1F + this.getEyeHeight());
            int k = MathHelper.floor(this.x + ((i >> 1) % 2 - 0.5F) * this.width * 0.8F);
            int l = MathHelper.floor(this.z + ((i >> 2) % 2 - 0.5F) * this.width * 0.8F);
            if (mutable.getX() != k || mutable.getY() != j || mutable.getZ() != l) {
                mutable.set(k, j, l);
                if (this.world.getBlockState(mutable).getBlock().isViewBlocking()) {
                    return true;
                }
            }
        }

        return false;
    }

    public boolean interact(PlayerEntity player) {
        return false;
    }

    public Box getCollisionAgainstShape(Entity other) {
        return null;
    }

    public void rideTick() {
        if (this.vehicle.removed) {
            this.vehicle = null;
        } else {
            this.velocityX = 0.0;
            this.velocityY = 0.0;
            this.velocityZ = 0.0;
            this.tick();
            if (this.vehicle != null) {
                this.vehicle.updateRiderPositon();
                this.ridingEntityYawDelta = this.ridingEntityYawDelta + (this.vehicle.yaw - this.vehicle.lastYaw);
                this.ridingEntityPitchDelta = this.ridingEntityPitchDelta + (this.vehicle.pitch - this.vehicle.lastPitch);

                while (this.ridingEntityYawDelta >= 180.0) {
                    this.ridingEntityYawDelta -= 360.0;
                }

                while (this.ridingEntityYawDelta < -180.0) {
                    this.ridingEntityYawDelta += 360.0;
                }

                while (this.ridingEntityPitchDelta >= 180.0) {
                    this.ridingEntityPitchDelta -= 360.0;
                }

                while (this.ridingEntityPitchDelta < -180.0) {
                    this.ridingEntityPitchDelta += 360.0;
                }

                double d = this.ridingEntityYawDelta * 0.5;
                double e = this.ridingEntityPitchDelta * 0.5;
                float f = 10.0F;
                if (d > f) {
                    d = f;
                }

                if (d < -f) {
                    d = -f;
                }

                if (e > f) {
                    e = f;
                }

                if (e < -f) {
                    e = -f;
                }

                this.ridingEntityYawDelta -= d;
                this.ridingEntityPitchDelta -= e;
            }
        }
    }

    public void updateRiderPositon() {
        if (this.rider != null) {
            this.rider.setPosition(this.x, this.y + this.getMountHeight() + this.rider.getRideHeight(), this.z);
        }
    }

    public double getRideHeight() {
        return 0.0;
    }

    public double getMountHeight() {
        return this.height * 0.75;
    }

    public void startRiding(Entity entity) {
        this.ridingEntityPitchDelta = 0.0;
        this.ridingEntityYawDelta = 0.0;
        if (entity == null) {
            if (this.vehicle != null) {
                this.setPositionAndAngles(this.vehicle.x, this.vehicle.getShape().minY + this.vehicle.height, this.vehicle.z, this.yaw, this.pitch);
                this.vehicle.rider = null;
            }

            this.vehicle = null;
        } else {
            if (this.vehicle != null) {
                this.vehicle.rider = null;
            }

            if (entity != null) {
                for (Entity entity2 = entity.vehicle; entity2 != null; entity2 = entity2.vehicle) {
                    if (entity2 == this) {
                        return;
                    }
                }
            }

            this.vehicle = entity;
            entity.rider = this;
        }
    }

    public void lerpPositionAndAngles(double x, double y, double z, float yaw, float pitch, int steps, boolean teleport) {
        this.setPosition(x, y, z);
        this.setRotation(yaw, pitch);
        List<Box> list = this.world.getCollisions(this, this.getShape().contract(0.03125, 0.0, 0.03125));
        if (!list.isEmpty()) {
            double d = 0.0;

            for (Box box : list) {
                if (box.maxY > d) {
                    d = box.maxY;
                }
            }

            y += d - this.getShape().minY;
            this.setPosition(x, y, z);
        }
    }

    public float getPickRadius() {
        return 0.1F;
    }

    public Vec3d getLookVector() {
        return null;
    }

    public void onPortalCollision(BlockPos pos) {
        if (this.portalCooldown > 0) {
            this.portalCooldown = this.getPortalCooldown();
        } else {
            if (!this.world.isClient && !pos.equals(this.lastPortalPos)) {
                this.lastPortalPos = pos;
                BlockPattern.Match match = Blocks.NETHER_PORTAL.findPortalShape(this.world, pos);
                double d = match.getForward().getAxis() == Direction.Axis.X ? match.getTopLeftFront().getZ() : match.getTopLeftFront().getX();
                double e = match.getForward().getAxis() == Direction.Axis.X ? this.z : this.x;
                e = Math.abs(
                    MathHelper.inverseLerp(
                        e - (match.getForward().clockwiseY().getAxisDirection() == Direction.AxisDirection.NEGATIVE ? 1 : 0), d, d - match.getWidth()
                    )
                );
                double f = MathHelper.inverseLerp(this.y - 1.0, match.getTopLeftFront().getY(), match.getTopLeftFront().getY() - match.getHeight());
                this.lastPortalOffset = new Vec3d(e, f, 0.0);
                this.lastPortalFacing = match.getForward();
            }

            this.inPortal = true;
        }
    }

    public int getPortalCooldown() {
        return 300;
    }

    public void lerpVelocity(double velocityX, double velocityY, double velocityZ) {
        this.velocityX = velocityX;
        this.velocityY = velocityY;
        this.velocityZ = velocityZ;
    }

    public void doEvent(byte event) {
    }

    public void animateDamage() {
    }

    public ItemStack[] getEquipment() {
        return null;
    }

    public void setEquipment(int slot, ItemStack item) {
    }

    public boolean isOnFire() {
        boolean bl = this.world != null && this.world.isClient;
        return !this.immuneToFire && (this.onFireTimer > 0 || bl && this.getFlag(0));
    }

    public boolean isRiding() {
        return this.vehicle != null;
    }

    public boolean isSneaking() {
        return this.getFlag(1);
    }

    public void setSneaking(boolean sneaking) {
        this.setFlag(1, sneaking);
    }

    public boolean isSprinting() {
        return this.getFlag(3);
    }

    public void setSprinting(boolean sprinting) {
        this.setFlag(3, sprinting);
    }

    public boolean isInvisible() {
        return this.getFlag(5);
    }

    public boolean isInvisibleTo(PlayerEntity player) {
        return player.isSpectator() ? false : this.isInvisible();
    }

    public void setInvisible(boolean invisible) {
        this.setFlag(5, invisible);
    }

    public boolean isUsingItem() {
        return this.getFlag(4);
    }

    public void setUsingItem(boolean usingItem) {
        this.setFlag(4, usingItem);
    }

    protected boolean getFlag(int index) {
        return (this.syncedData.getByte(0) & 1 << index) != 0;
    }

    protected void setFlag(int index, boolean value) {
        byte b = this.syncedData.getByte(0);
        if (value) {
            this.syncedData.update(0, (byte)(b | 1 << index));
        } else {
            this.syncedData.update(0, (byte)(b & ~(1 << index)));
        }
    }

    public int getBreath() {
        return this.syncedData.getShort(1);
    }

    public void setBreath(int breath) {
        this.syncedData.update(1, (short)breath);
    }

    public void struckByLightning(LightningBoltEntity lightning) {
        this.takeDamage(DamageSource.LIGHTNING_BOLT, 5.0F);
        this.onFireTimer++;
        if (this.onFireTimer == 0) {
            this.setOnFireFor(8);
        }
    }

    public void onKill(LivingEntity victim) {
    }

    protected boolean pushAwayFrom(double x, double y, double z) {
        BlockPos blockPos = new BlockPos(x, y, z);
        double d = x - blockPos.getX();
        double e = y - blockPos.getY();
        double f = z - blockPos.getZ();
        List<Box> list = this.world.getBlockCollisions(this.getShape());
        if (list.isEmpty() && !this.world.isFullCube(blockPos)) {
            return false;
        }

        int i = 3;
        double g = 9999.0;
        if (!this.world.isFullCube(blockPos.west()) && d < g) {
            g = d;
            i = 0;
        }

        if (!this.world.isFullCube(blockPos.east()) && 1.0 - d < g) {
            g = 1.0 - d;
            i = 1;
        }

        if (!this.world.isFullCube(blockPos.up()) && 1.0 - e < g) {
            g = 1.0 - e;
            i = 3;
        }

        if (!this.world.isFullCube(blockPos.north()) && f < g) {
            g = f;
            i = 4;
        }

        if (!this.world.isFullCube(blockPos.south()) && 1.0 - f < g) {
            g = 1.0 - f;
            i = 5;
        }

        float h = this.random.nextFloat() * 0.2F + 0.1F;
        if (i == 0) {
            this.velocityX = -h;
        }

        if (i == 1) {
            this.velocityX = h;
        }

        if (i == 3) {
            this.velocityY = h;
        }

        if (i == 4) {
            this.velocityZ = -h;
        }

        if (i == 5) {
            this.velocityZ = h;
        }

        return true;
    }

    public void onCobwebCollision() {
        this.inCobweb = true;
        this.fallDistance = 0.0F;
    }

    @Override
    public String getName() {
        if (this.hasCustomName()) {
            return this.getCustomName();
        }

        String string = Entities.getKey(this);
        if (string == null) {
            string = "generic";
        }

        return I18n.translate("entity." + string + ".name");
    }

    public Entity[] getParts() {
        return null;
    }

    public boolean is(Entity entity) {
        return this == entity;
    }

    public float getHeadYaw() {
        return 0.0F;
    }

    public void setHeadYaw(float headYaw) {
    }

    public void setBodyYaw(float yaw) {
    }

    public boolean canBePunched() {
        return true;
    }

    public boolean onPunched(Entity attacker) {
        return false;
    }

    @Override
    public String toString() {
        return String.format(
            "%s['%s'/%d, l='%s', x=%.2f, y=%.2f, z=%.2f]",
            this.getClass().getSimpleName(),
            this.getName(),
            this.networkId,
            this.world == null ? "~NULL~" : this.world.getData().getName(),
            this.x,
            this.y,
            this.z
        );
    }

    public boolean isInvulnerable(DamageSource source) {
        return this.invulnerable && source != DamageSource.OUT_OF_WORLD && !source.isCreativePlayer();
    }

    public void copyPositionAndRotationFrom(Entity entity) {
        this.setPositionAndAngles(entity.x, entity.y, entity.z, entity.yaw, entity.pitch);
    }

    public void copyNbtFrom(Entity sourceEntity) {
        NbtCompound nbtCompound = new NbtCompound();
        sourceEntity.writeNbtWithoutId(nbtCompound);
        this.readNbt(nbtCompound);
        this.portalCooldown = sourceEntity.portalCooldown;
        this.lastPortalPos = sourceEntity.lastPortalPos;
        this.lastPortalOffset = sourceEntity.lastPortalOffset;
        this.lastPortalFacing = sourceEntity.lastPortalFacing;
    }

    public void changeDimension(int dimension) {
        if (!this.world.isClient && !this.removed) {
            this.world.profiler.push("changeDimension");
            MinecraftServer minecraftServer = MinecraftServer.getInstance();
            int i = this.dimension;
            ServerWorld serverWorld = minecraftServer.getWorld(i);
            ServerWorld serverWorld2 = minecraftServer.getWorld(dimension);
            this.dimension = dimension;
            if (i == 1 && dimension == 1) {
                serverWorld2 = minecraftServer.getWorld(0);
                this.dimension = 0;
            }

            this.world.removeEntity(this);
            this.removed = false;
            this.world.profiler.push("reposition");
            minecraftServer.getPlayerManager().changeDimension(this, i, serverWorld, serverWorld2);
            this.world.profiler.swap("reloading");
            Entity entity = Entities.createSilently(Entities.getKey(this), serverWorld2);
            if (entity != null) {
                entity.copyNbtFrom(this);
                if (i == 1 && dimension == 1) {
                    BlockPos blockPos = this.world.getSurfaceHeight(serverWorld2.getSpawnPoint());
                    entity.refreshPositionAndAngles(blockPos, entity.yaw, entity.pitch);
                }

                serverWorld2.addEntity(entity);
            }

            this.removed = true;
            this.world.profiler.pop();
            serverWorld.resetIdleTimeout();
            serverWorld2.resetIdleTimeout();
            this.world.profiler.pop();
        }
    }

    public float getBlastResistance(Explosion explosion, World world, BlockPos pos, BlockState state) {
        return state.getBlock().getBlastResistance(this);
    }

    public boolean canExplodeBlock(Explosion explosion, World world, BlockPos pos, BlockState state, float power) {
        return true;
    }

    public int getSafeFallDistance() {
        return 3;
    }

    public Vec3d getLastPortalOffset() {
        return this.lastPortalOffset;
    }

    public Direction getLastPortalFacing() {
        return this.lastPortalFacing;
    }

    public boolean canAvoidTraps() {
        return false;
    }

    public void populateCrashReport(CrashReportCategory section) {
        section.add("Entity Type", new Callable<String>() {
            public String call() throws Exception {
                return Entities.getKey(Entity.this) + " (" + Entity.this.getClass().getCanonicalName() + ")";
            }
        });
        section.add("Entity ID", this.networkId);
        section.add("Entity Name", new Callable<String>() {
            public String call() throws Exception {
                return Entity.this.getName();
            }
        });
        section.add("Entity's Exact location", String.format("%.2f, %.2f, %.2f", this.x, this.y, this.z));
        section.add("Entity's Block location", CrashReportCategory.formatPosition(MathHelper.floor(this.x), MathHelper.floor(this.y), MathHelper.floor(this.z)));
        section.add("Entity's Momentum", String.format("%.2f, %.2f, %.2f", this.velocityX, this.velocityY, this.velocityZ));
        section.add("Entity's Rider", new Callable<String>() {
            public String call() throws Exception {
                return Entity.this.rider.toString();
            }
        });
        section.add("Entity's Vehicle", new Callable<String>() {
            public String call() throws Exception {
                return Entity.this.vehicle.toString();
            }
        });
    }

    public boolean shouldRenderOnFire() {
        return this.isOnFire();
    }

    public UUID getUuid() {
        return this.uuid;
    }

    public boolean hasLiquidCollision() {
        return true;
    }

    @Override
    public Text getDisplayName() {
        LiteralText literalText = new LiteralText(this.getName());
        literalText.getStyle().setHoverEvent(this.getHoverEvent());
        literalText.getStyle().setInsertion(this.getUuid().toString());
        return literalText;
    }

    public void setCustomName(String name) {
        this.syncedData.update(2, name);
    }

    public String getCustomName() {
        return this.syncedData.getString(2);
    }

    public boolean hasCustomName() {
        return this.syncedData.getString(2).length() > 0;
    }

    public void setCustomNameVisible(boolean visible) {
        this.syncedData.update(3, Byte.valueOf((byte)(visible ? 1 : 0)));
    }

    public boolean isCustomNameVisible() {
        return this.syncedData.getByte(3) == 1;
    }

    public void teleport(double x, double y, double z) {
        this.setPositionAndAngles(x, y, z, this.yaw, this.pitch);
    }

    public boolean shouldShowNameTag() {
        return this.isCustomNameVisible();
    }

    public void onDataValueChanged(int id) {
    }

    public Direction getHorizontalFacing() {
        return Direction.byIdHorizontal(MathHelper.floor(this.yaw * 4.0F / 360.0F + 0.5) & 3);
    }

    protected HoverEvent getHoverEvent() {
        NbtCompound nbtCompound = new NbtCompound();
        String string = Entities.getKey(this);
        nbtCompound.putString("id", this.getUuid().toString());
        if (string != null) {
            nbtCompound.putString("type", string);
        }

        nbtCompound.putString("name", this.getName());
        return new HoverEvent(HoverEvent.Action.SHOW_ENTITY, new LiteralText(nbtCompound.toString()));
    }

    public boolean broadcastTo(ServerPlayerEntity player) {
        return true;
    }

    public Box getShape() {
        return this.shape;
    }

    public void setShape(Box shape) {
        this.shape = shape;
    }

    public float getEyeHeight() {
        return this.height * 0.85F;
    }

    public boolean isOutsideWorldBorder() {
        return this.outsideWorldBorder;
    }

    public void setOutsideWorldBorder(boolean outsideWorldBorder) {
        this.outsideWorldBorder = outsideWorldBorder;
    }

    public boolean replaceItem(int slot, ItemStack item) {
        return false;
    }

    @Override
    public void sendMessage(Text message) {
    }

    @Override
    public boolean canUseCommand(int permissionLevel, String command) {
        return true;
    }

    @Override
    public BlockPos getCommandSourceBlockPos() {
        return new BlockPos(this.x, this.y + 0.5, this.z);
    }

    @Override
    public Vec3d getCommandSourcePos() {
        return new Vec3d(this.x, this.y, this.z);
    }

    @Override
    public World getCommandSourceWorld() {
        return this.world;
    }

    @Override
    public Entity asEntity() {
        return this;
    }

    @Override
    public boolean sendCommandSuccessToOps() {
        return false;
    }

    @Override
    public void addResult(CommandResults.Type type, int result) {
        this.commandResults.add(this, type, result);
    }

    public CommandResults getCommandResults() {
        return this.commandResults;
    }

    public void copyCommandResults(Entity entity) {
        this.commandResults.copy(entity.getCommandResults());
    }

    public NbtCompound getSyncedNbt() {
        return null;
    }

    public void syncNbt(NbtCompound nbt) {
    }

    public boolean interactAt(PlayerEntity player, Vec3d offset) {
        return false;
    }

    public boolean isImmuneToExplosions() {
        return false;
    }

    protected void damageEntity(LivingEntity source, Entity entity) {
        if (entity instanceof LivingEntity) {
            EnchantmentHelper.applyProtectionWildcard((LivingEntity)entity, source);
        }

        EnchantmentHelper.applyDamageWildcard(source, entity);
    }
}
