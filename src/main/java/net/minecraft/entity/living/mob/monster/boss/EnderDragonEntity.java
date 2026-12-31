package net.minecraft.entity.living.mob.monster.boss;

import com.google.common.collect.Lists;
import java.util.Iterator;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.TorchBlock;
import net.minecraft.block.material.Material;
import net.minecraft.entity.EnderCrystalEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ExperienceOrbEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.EntityDamageSource;
import net.minecraft.entity.living.LivingEntity;
import net.minecraft.entity.living.attribute.EntityAttributes;
import net.minecraft.entity.living.mob.MobEntity;
import net.minecraft.entity.living.mob.monster.Monster;
import net.minecraft.entity.living.player.PlayerEntity;
import net.minecraft.entity.particle.ParticleType;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public class EnderDragonEntity extends MobEntity implements Boss, EnderDragon, Monster {
    public double targetX;
    public double targetY;
    public double targetZ;
    public double[][] circularSegmentBuffer = new double[64][3];
    public int latestSegment = -1;
    public EnderDragonPart[] parts;
    public EnderDragonPart head;
    public EnderDragonPart body;
    public EnderDragonPart tailBase;
    public EnderDragonPart tailMiddle;
    public EnderDragonPart tailEnd;
    public EnderDragonPart rightWing;
    public EnderDragonPart leftWing;
    public float lastWingPosition;
    public float wingPosition;
    public boolean needsNewTarget;
    public boolean restrictMovement;
    private Entity target;
    public int ticksSinceDeath;
    public EnderCrystalEntity connectedCrystal;

    public EnderDragonEntity(World world) {
        super(world);
        this.parts = new EnderDragonPart[]{
            this.head = new EnderDragonPart(this, "head", 6.0F, 6.0F),
            this.body = new EnderDragonPart(this, "body", 8.0F, 8.0F),
            this.tailBase = new EnderDragonPart(this, "tail", 4.0F, 4.0F),
            this.tailMiddle = new EnderDragonPart(this, "tail", 4.0F, 4.0F),
            this.tailEnd = new EnderDragonPart(this, "tail", 4.0F, 4.0F),
            this.rightWing = new EnderDragonPart(this, "wing", 4.0F, 4.0F),
            this.leftWing = new EnderDragonPart(this, "wing", 4.0F, 4.0F)
        };
        this.setHealth(this.getMaxHealth());
        this.setSize(16.0F, 8.0F);
        this.noClip = true;
        this.immuneToFire = true;
        this.targetY = 100.0;
        this.ignoreCameraFrustum = true;
    }

    @Override
    protected void initAttributes() {
        super.initAttributes();
        this.getAttribute(EntityAttributes.MAX_HEALTH).setBase(200.0);
    }

    @Override
    protected void registerSyncedData() {
        super.registerSyncedData();
    }

    public double[] getSegmentProperties(int segment, float tickDelta) {
        if (this.getHealth() <= 0.0F) {
            tickDelta = 0.0F;
        }

        tickDelta = 1.0F - tickDelta;
        int i = this.latestSegment - segment * 1 & 63;
        int j = this.latestSegment - segment * 1 - 1 & 63;
        double[] ds = new double[3];
        double d = this.circularSegmentBuffer[i][0];
        double e = MathHelper.wrapDegrees(this.circularSegmentBuffer[j][0] - d);
        ds[0] = d + e * tickDelta;
        d = this.circularSegmentBuffer[i][1];
        e = this.circularSegmentBuffer[j][1] - d;
        ds[1] = d + e * tickDelta;
        ds[2] = this.circularSegmentBuffer[i][2] + (this.circularSegmentBuffer[j][2] - this.circularSegmentBuffer[i][2]) * tickDelta;
        return ds;
    }

    @Override
    public void mobTick() {
        if (this.world.isClient) {
            float f = MathHelper.cos(this.wingPosition * (float) Math.PI * 2.0F);
            float g = MathHelper.cos(this.lastWingPosition * (float) Math.PI * 2.0F);
            if (g <= -0.3F && f >= -0.3F && !this.isSilent()) {
                this.world.playSound(this.x, this.y, this.z, "mob.enderdragon.wings", 5.0F, 0.8F + this.random.nextFloat() * 0.3F, false);
            }
        }

        this.lastWingPosition = this.wingPosition;
        if (this.getHealth() <= 0.0F) {
            float h = (this.random.nextFloat() - 0.5F) * 8.0F;
            float i = (this.random.nextFloat() - 0.5F) * 4.0F;
            float j = (this.random.nextFloat() - 0.5F) * 8.0F;
            this.world.addParticle(ParticleType.EXPLOSION_LARGE, this.x + h, this.y + 2.0 + i, this.z + j, 0.0, 0.0, 0.0);
        } else {
            this.tickEndCrystalInteraction();
            float k = 0.2F / (MathHelper.sqrt(this.velocityX * this.velocityX + this.velocityZ * this.velocityZ) * 10.0F + 1.0F);
            k *= (float)Math.pow(2.0, this.velocityY);
            if (this.restrictMovement) {
                this.wingPosition += k * 0.5F;
            } else {
                this.wingPosition += k;
            }

            this.yaw = MathHelper.wrapDegrees(this.yaw);
            if (this.isNoAi()) {
                this.wingPosition = 0.5F;
            } else {
                if (this.latestSegment < 0) {
                    for (int l = 0; l < this.circularSegmentBuffer.length; l++) {
                        this.circularSegmentBuffer[l][0] = this.yaw;
                        this.circularSegmentBuffer[l][1] = this.y;
                    }
                }

                if (++this.latestSegment == this.circularSegmentBuffer.length) {
                    this.latestSegment = 0;
                }

                this.circularSegmentBuffer[this.latestSegment][0] = this.yaw;
                this.circularSegmentBuffer[this.latestSegment][1] = this.y;
                if (this.world.isClient) {
                    if (this.lerpSteps > 0) {
                        double d = this.x + (this.lerpX - this.x) / this.lerpSteps;
                        double e = this.y + (this.lerpY - this.y) / this.lerpSteps;
                        double m = this.z + (this.lerpZ - this.z) / this.lerpSteps;
                        double n = MathHelper.wrapDegrees(this.lerpYaw - this.yaw);
                        this.yaw = (float)(this.yaw + n / this.lerpSteps);
                        this.pitch = (float)(this.pitch + (this.lerpPitch - this.pitch) / this.lerpSteps);
                        this.lerpSteps--;
                        this.setPosition(d, e, m);
                        this.setRotation(this.yaw, this.pitch);
                    }
                } else {
                    double o = this.targetX - this.x;
                    double p = this.targetY - this.y;
                    double q = this.targetZ - this.z;
                    double r = o * o + p * p + q * q;
                    if (this.target != null) {
                        this.targetX = this.target.x;
                        this.targetZ = this.target.z;
                        double s = this.targetX - this.x;
                        double t = this.targetZ - this.z;
                        double u = Math.sqrt(s * s + t * t);
                        double v = 0.4F + u / 80.0 - 1.0;
                        if (v > 10.0) {
                            v = 10.0;
                        }

                        this.targetY = this.target.getShape().minY + v;
                    } else {
                        this.targetX = this.targetX + this.random.nextGaussian() * 2.0;
                        this.targetZ = this.targetZ + this.random.nextGaussian() * 2.0;
                    }

                    if (this.needsNewTarget || r < 100.0 || r > 22500.0 || this.collidingHorizontally || this.collidingVertically) {
                        this.chooseTarget();
                    }

                    p /= MathHelper.sqrt(o * o + q * q);
                    float w = 0.6F;
                    p = MathHelper.clamp(p, -w, w);
                    this.velocityY += p * 0.1F;
                    this.yaw = MathHelper.wrapDegrees(this.yaw);
                    double x = 180.0 - MathHelper.fastAtan2(o, q) * 180.0 / (float) Math.PI;
                    double y = MathHelper.wrapDegrees(x - this.yaw);
                    if (y > 50.0) {
                        y = 50.0;
                    }

                    if (y < -50.0) {
                        y = -50.0;
                    }

                    Vec3d vec3d = new Vec3d(this.targetX - this.x, this.targetY - this.y, this.targetZ - this.z).normalize();
                    double z = -MathHelper.cos(this.yaw * (float) Math.PI / 180.0F);
                    Vec3d vec3d2 = new Vec3d(MathHelper.sin(this.yaw * (float) Math.PI / 180.0F), this.velocityY, z).normalize();
                    float aa = ((float)vec3d2.dot(vec3d) + 0.5F) / 1.5F;
                    if (aa < 0.0F) {
                        aa = 0.0F;
                    }

                    this.rotationSpeed *= 0.8F;
                    float ab = MathHelper.sqrt(this.velocityX * this.velocityX + this.velocityZ * this.velocityZ) * 1.0F + 1.0F;
                    double ac = Math.sqrt(this.velocityX * this.velocityX + this.velocityZ * this.velocityZ) * 1.0 + 1.0;
                    if (ac > 40.0) {
                        ac = 40.0;
                    }

                    this.rotationSpeed = (float)(this.rotationSpeed + y * (0.7F / ac / ab));
                    this.yaw = this.yaw + this.rotationSpeed * 0.1F;
                    float ad = (float)(2.0 / (ac + 1.0));
                    float ae = 0.06F;
                    this.updateVelocity(0.0F, -1.0F, ae * (aa * ad + (1.0F - ad)));
                    if (this.restrictMovement) {
                        this.move(this.velocityX * 0.8F, this.velocityY * 0.8F, this.velocityZ * 0.8F);
                    } else {
                        this.move(this.velocityX, this.velocityY, this.velocityZ);
                    }

                    Vec3d vec3d3 = new Vec3d(this.velocityX, this.velocityY, this.velocityZ).normalize();
                    float af = ((float)vec3d3.dot(vec3d2) + 1.0F) / 2.0F;
                    af = 0.8F + 0.15F * af;
                    this.velocityX *= af;
                    this.velocityZ *= af;
                    this.velocityY *= 0.91F;
                }

                this.bodyYaw = this.yaw;
                this.head.width = this.head.height = 3.0F;
                this.tailBase.width = this.tailBase.height = 2.0F;
                this.tailMiddle.width = this.tailMiddle.height = 2.0F;
                this.tailEnd.width = this.tailEnd.height = 2.0F;
                this.body.height = 3.0F;
                this.body.width = 5.0F;
                this.rightWing.height = 2.0F;
                this.rightWing.width = 4.0F;
                this.leftWing.height = 3.0F;
                this.leftWing.width = 4.0F;
                float ag = (float)(this.getSegmentProperties(5, 1.0F)[1] - this.getSegmentProperties(10, 1.0F)[1]) * 10.0F / 180.0F * (float) Math.PI;
                float ah = MathHelper.cos(ag);
                float ai = -MathHelper.sin(ag);
                float aj = this.yaw * (float) Math.PI / 180.0F;
                float ak = MathHelper.sin(aj);
                float al = MathHelper.cos(aj);
                this.body.tick();
                this.body.setPositionAndAngles(this.x + ak * 0.5F, this.y, this.z - al * 0.5F, 0.0F, 0.0F);
                this.rightWing.tick();
                this.rightWing.setPositionAndAngles(this.x + al * 4.5F, this.y + 2.0, this.z + ak * 4.5F, 0.0F, 0.0F);
                this.leftWing.tick();
                this.leftWing.setPositionAndAngles(this.x - al * 4.5F, this.y + 2.0, this.z - ak * 4.5F, 0.0F, 0.0F);
                if (!this.world.isClient && this.damagedTimer == 0) {
                    this.flingMobs(this.world.getEntities(this, this.rightWing.getShape().grown(4.0, 2.0, 4.0).moved(0.0, -2.0, 0.0)));
                    this.flingMobs(this.world.getEntities(this, this.leftWing.getShape().grown(4.0, 2.0, 4.0).moved(0.0, -2.0, 0.0)));
                    this.damageMobs(this.world.getEntities(this, this.head.getShape().grown(1.0, 1.0, 1.0)));
                }

                double[] ds = this.getSegmentProperties(5, 1.0F);
                double[] es = this.getSegmentProperties(0, 1.0F);
                float am = MathHelper.sin(this.yaw * (float) Math.PI / 180.0F - this.rotationSpeed * 0.01F);
                float an = MathHelper.cos(this.yaw * (float) Math.PI / 180.0F - this.rotationSpeed * 0.01F);
                this.head.tick();
                this.head.setPositionAndAngles(this.x + am * 5.5F * ah, this.y + (es[1] - ds[1]) * 1.0 + ai * 5.5F, this.z - an * 5.5F * ah, 0.0F, 0.0F);

                for (int ao = 0; ao < 3; ao++) {
                    EnderDragonPart enderDragonPart = null;
                    if (ao == 0) {
                        enderDragonPart = this.tailBase;
                    }

                    if (ao == 1) {
                        enderDragonPart = this.tailMiddle;
                    }

                    if (ao == 2) {
                        enderDragonPart = this.tailEnd;
                    }

                    double[] fs = this.getSegmentProperties(12 + ao * 2, 1.0F);
                    float ap = this.yaw * (float) Math.PI / 180.0F + this.wrapAngle(fs[0] - ds[0]) * (float) Math.PI / 180.0F * 1.0F;
                    float aq = MathHelper.sin(ap);
                    float ar = MathHelper.cos(ap);
                    float as = 1.5F;
                    float at = (ao + 1) * 2.0F;
                    enderDragonPart.tick();
                    enderDragonPart.setPositionAndAngles(
                        this.x - (ak * as + aq * at) * ah, this.y + (fs[1] - ds[1]) * 1.0 - (at + as) * ai + 1.5, this.z + (al * as + ar * at) * ah, 0.0F, 0.0F
                    );
                }

                if (!this.world.isClient) {
                    this.restrictMovement = this.destroyBlocks(this.head.getShape()) | this.destroyBlocks(this.body.getShape());
                }
            }
        }
    }

    private void tickEndCrystalInteraction() {
        if (this.connectedCrystal != null) {
            if (this.connectedCrystal.removed) {
                if (!this.world.isClient) {
                    this.takeDamage(this.head, DamageSource.explosion(null), 10.0F);
                }

                this.connectedCrystal = null;
            } else if (this.ticks % 10 == 0 && this.getHealth() < this.getMaxHealth()) {
                this.setHealth(this.getHealth() + 1.0F);
            }
        }

        if (this.random.nextInt(10) == 0) {
            float f = 32.0F;
            List<EnderCrystalEntity> list = this.world.getEntitiesOfType(EnderCrystalEntity.class, this.getShape().grown(f, f, f));
            EnderCrystalEntity enderCrystalEntity = null;
            double d = Double.MAX_VALUE;

            for (EnderCrystalEntity enderCrystalEntity2 : list) {
                double e = enderCrystalEntity2.squaredDistanceTo(this);
                if (e < d) {
                    d = e;
                    enderCrystalEntity = enderCrystalEntity2;
                }
            }

            this.connectedCrystal = enderCrystalEntity;
        }
    }

    private void flingMobs(List<Entity> entities) {
        double d = (this.body.getShape().minX + this.body.getShape().maxX) / 2.0;
        double e = (this.body.getShape().minZ + this.body.getShape().maxZ) / 2.0;

        for (Entity entity : entities) {
            if (entity instanceof LivingEntity) {
                double f = entity.x - d;
                double g = entity.z - e;
                double h = f * f + g * g;
                entity.addVelocity(f / h * 4.0, 0.2F, g / h * 4.0);
            }
        }
    }

    private void damageMobs(List<Entity> entities) {
        for (int i = 0; i < entities.size(); i++) {
            Entity entity = entities.get(i);
            if (entity instanceof LivingEntity) {
                entity.takeDamage(DamageSource.mob(this), 10.0F);
                this.damageEntity(this, entity);
            }
        }
    }

    private void chooseTarget() {
        this.needsNewTarget = false;
        List<PlayerEntity> list = Lists.newArrayList(this.world.players);
        Iterator<PlayerEntity> iterator = list.iterator();

        while (iterator.hasNext()) {
            if (iterator.next().isSpectator()) {
                iterator.remove();
            }
        }

        if (this.random.nextInt(2) == 0 && !list.isEmpty()) {
            this.target = list.get(this.random.nextInt(list.size()));
        } else {
            boolean bl;
            do {
                this.targetX = 0.0;
                this.targetY = 70.0F + this.random.nextFloat() * 50.0F;
                this.targetZ = 0.0;
                this.targetX = this.targetX + (this.random.nextFloat() * 120.0F - 60.0F);
                this.targetZ = this.targetZ + (this.random.nextFloat() * 120.0F - 60.0F);
                double d = this.x - this.targetX;
                double e = this.y - this.targetY;
                double f = this.z - this.targetZ;
                bl = d * d + e * e + f * f > 100.0;
            } while (!bl);

            this.target = null;
        }
    }

    private float wrapAngle(double angle) {
        return (float)MathHelper.wrapDegrees(angle);
    }

    private boolean destroyBlocks(Box bounds) {
        int i = MathHelper.floor(bounds.minX);
        int j = MathHelper.floor(bounds.minY);
        int k = MathHelper.floor(bounds.minZ);
        int l = MathHelper.floor(bounds.maxX);
        int m = MathHelper.floor(bounds.maxY);
        int n = MathHelper.floor(bounds.maxZ);
        boolean bl = false;
        boolean bl2 = false;

        for (int o = i; o <= l; o++) {
            for (int p = j; p <= m; p++) {
                for (int q = k; q <= n; q++) {
                    BlockPos blockPos = new BlockPos(o, p, q);
                    Block block = this.world.getBlockState(blockPos).getBlock();
                    if (block.getMaterial() != Material.AIR) {
                        if (block != Blocks.BARRIER
                            && block != Blocks.OBSIDIAN
                            && block != Blocks.END_STONE
                            && block != Blocks.BEDROCK
                            && block != Blocks.COMMAND_BLOCK
                            && this.world.getGameRules().getBoolean("mobGriefing")) {
                            bl2 = this.world.removeBlock(blockPos) || bl2;
                        } else {
                            bl = true;
                        }
                    }
                }
            }
        }

        if (bl2) {
            double d = bounds.minX + (bounds.maxX - bounds.minX) * this.random.nextFloat();
            double e = bounds.minY + (bounds.maxY - bounds.minY) * this.random.nextFloat();
            double f = bounds.minZ + (bounds.maxZ - bounds.minZ) * this.random.nextFloat();
            this.world.addParticle(ParticleType.EXPLOSION_LARGE, d, e, f, 0.0, 0.0, 0.0);
        }

        return bl;
    }

    @Override
    public boolean takeDamage(EnderDragonPart part, DamageSource source, float amount) {
        if (part != this.head) {
            amount = amount / 4.0F + 1.0F;
        }

        float f = this.yaw * (float) Math.PI / 180.0F;
        float g = MathHelper.sin(f);
        float h = MathHelper.cos(f);
        this.targetX = this.x + g * 5.0F + (this.random.nextFloat() - 0.5F) * 2.0F;
        this.targetY = this.y + this.random.nextFloat() * 3.0F + 1.0;
        this.targetZ = this.z - h * 5.0F + (this.random.nextFloat() - 0.5F) * 2.0F;
        this.target = null;
        if (source.getAttacker() instanceof PlayerEntity || source.isExplosive()) {
            this.damageDragon(source, amount);
        }

        return true;
    }

    @Override
    public boolean takeDamage(DamageSource source, float amount) {
        if (source instanceof EntityDamageSource && ((EntityDamageSource)source).hasThorns()) {
            this.damageDragon(source, amount);
        }

        return false;
    }

    protected boolean damageDragon(DamageSource soure, float amount) {
        return super.takeDamage(soure, amount);
    }

    @Override
    public void discard() {
        this.remove();
    }

    @Override
    protected void tickPostDeath() {
        this.ticksSinceDeath++;
        if (this.ticksSinceDeath >= 180 && this.ticksSinceDeath <= 200) {
            float f = (this.random.nextFloat() - 0.5F) * 8.0F;
            float g = (this.random.nextFloat() - 0.5F) * 4.0F;
            float h = (this.random.nextFloat() - 0.5F) * 8.0F;
            this.world.addParticle(ParticleType.EXPLOSION_HUGE, this.x + f, this.y + 2.0 + g, this.z + h, 0.0, 0.0, 0.0);
        }

        boolean bl = this.world.getGameRules().getBoolean("doMobLoot");
        if (!this.world.isClient) {
            if (this.ticksSinceDeath > 150 && this.ticksSinceDeath % 5 == 0 && bl) {
                int i = 1000;

                while (i > 0) {
                    int j = ExperienceOrbEntity.roundSize(i);
                    i -= j;
                    this.world.addEntity(new ExperienceOrbEntity(this.world, this.x, this.y, this.z, j));
                }
            }

            if (this.ticksSinceDeath == 1) {
                this.world.doGlobalEvent(1018, new BlockPos(this), 0);
            }
        }

        this.move(0.0, 0.1F, 0.0);
        this.bodyYaw = this.yaw += 20.0F;
        if (this.ticksSinceDeath == 200 && !this.world.isClient) {
            if (bl) {
                int k = 2000;

                while (k > 0) {
                    int l = ExperienceOrbEntity.roundSize(k);
                    k -= l;
                    this.world.addEntity(new ExperienceOrbEntity(this.world, this.x, this.y, this.z, l));
                }
            }

            this.createPortal(new BlockPos(this.x, 64.0, this.z));
            this.remove();
        }
    }

    private void createPortal(BlockPos pos) {
        int i = 4;
        double d = 12.25;
        double e = 6.25;

        for (int j = -1; j <= 32; j++) {
            for (int k = -4; k <= 4; k++) {
                for (int l = -4; l <= 4; l++) {
                    double f = k * k + l * l;
                    if (!(f > 12.25)) {
                        BlockPos blockPos = pos.add(k, j, l);
                        if (j < 0) {
                            if (f <= 6.25) {
                                this.world.setBlockState(blockPos, Blocks.BEDROCK.defaultState());
                            }
                        } else if (j > 0) {
                            this.world.setBlockState(blockPos, Blocks.AIR.defaultState());
                        } else if (f > 6.25) {
                            this.world.setBlockState(blockPos, Blocks.BEDROCK.defaultState());
                        } else {
                            this.world.setBlockState(blockPos, Blocks.END_PORTAL.defaultState());
                        }
                    }
                }
            }
        }

        this.world.setBlockState(pos, Blocks.BEDROCK.defaultState());
        this.world.setBlockState(pos.up(), Blocks.BEDROCK.defaultState());
        BlockPos blockPos2 = pos.up(2);
        this.world.setBlockState(blockPos2, Blocks.BEDROCK.defaultState());
        this.world.setBlockState(blockPos2.west(), Blocks.TORCH.defaultState().set(TorchBlock.FACING, Direction.EAST));
        this.world.setBlockState(blockPos2.east(), Blocks.TORCH.defaultState().set(TorchBlock.FACING, Direction.WEST));
        this.world.setBlockState(blockPos2.north(), Blocks.TORCH.defaultState().set(TorchBlock.FACING, Direction.SOUTH));
        this.world.setBlockState(blockPos2.south(), Blocks.TORCH.defaultState().set(TorchBlock.FACING, Direction.NORTH));
        this.world.setBlockState(pos.up(3), Blocks.BEDROCK.defaultState());
        this.world.setBlockState(pos.up(4), Blocks.DRAGON_EGG.defaultState());
    }

    @Override
    protected void checkDespawn() {
    }

    @Override
    public Entity[] getParts() {
        return this.parts;
    }

    @Override
    public boolean hasCollision() {
        return false;
    }

    @Override
    public World getWorld() {
        return this.world;
    }

    @Override
    protected String getAmbientSound() {
        return "mob.enderdragon.growl";
    }

    @Override
    protected String getHurtSound() {
        return "mob.enderdragon.hit";
    }

    @Override
    protected float getSoundVolume() {
        return 5.0F;
    }
}
