package net.minecraft.entity.living.mob.monster;

import com.google.common.base.Predicate;
import com.google.common.collect.Sets;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.entity.ai.goal.RevengeGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.WanderAroundGoal;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.EntityDamageSource;
import net.minecraft.entity.damage.ProjectileDamageSource;
import net.minecraft.entity.living.attribute.AttributeModifier;
import net.minecraft.entity.living.attribute.EntityAttributeInstance;
import net.minecraft.entity.living.attribute.EntityAttributes;
import net.minecraft.entity.living.player.PlayerEntity;
import net.minecraft.entity.particle.ParticleType;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.entity.living.player.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.ornithemc.feather.constants.NbtTypes;
import net.ornithemc.feather.constants.SetBlockFlags;

public class EndermanEntity extends MonsterEntity {
    private static final UUID ATTACK_SPEED_BOOST_UUID = UUID.fromString("020E0DFB-87AE-4653-9556-831010E291A0");
    private static final AttributeModifier ATTACK_SPEED_BOOST = new AttributeModifier(ATTACK_SPEED_BOOST_UUID, "Attacking speed boost", 0.15F, 0)
        .setSerialized(false);
    private static final Set<Block> HOLDABLE_BLOCKS = Sets.newIdentityHashSet();
    private boolean attackedByPlayer;

    public EndermanEntity(World world) {
        super(world);
        this.setSize(0.6F, 2.9F);
        this.stepHeight = 1.0F;
        this.goalSelector.addGoal(0, new SwimGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, false));
        this.goalSelector.addGoal(7, new WanderAroundGoal(this, 1.0));
        this.goalSelector.addGoal(8, new LookAtEntityGoal(this, PlayerEntity.class, 8.0F));
        this.goalSelector.addGoal(8, new LookAroundGoal(this));
        this.goalSelector.addGoal(10, new EndermanEntity.PlaceBlockGoal(this));
        this.goalSelector.addGoal(11, new EndermanEntity.PickUpBlockGoal(this));
        this.targetSelector.addGoal(1, new RevengeGoal(this, false));
        this.targetSelector.addGoal(2, new EndermanEntity.LookAtPlayerGoal(this));
        this.targetSelector.addGoal(3, new ActiveTargetGoal<>(this, EndermiteEntity.class, 10, true, false, new Predicate<EndermiteEntity>() {
            public boolean apply(EndermiteEntity entity) {
                return entity.isPlayerSpawned();
            }
        }));
    }

    @Override
    protected void initAttributes() {
        super.initAttributes();
        this.getAttribute(EntityAttributes.MAX_HEALTH).setBase(40.0);
        this.getAttribute(EntityAttributes.MOVEMENT_SPEED).setBase(0.3F);
        this.getAttribute(EntityAttributes.ATTACK_DAMAGE).setBase(7.0);
        this.getAttribute(EntityAttributes.FOLLOW_RANGE).setBase(64.0);
    }

    @Override
    protected void registerSyncedData() {
        super.registerSyncedData();
        this.syncedData.register(16, new Short((short)0));
        this.syncedData.register(17, new Byte((byte)0));
        this.syncedData.register(18, new Byte((byte)0));
    }

    @Override
    public void writeCustomNbt(NbtCompound nbt) {
        super.writeCustomNbt(nbt);
        BlockState blockState = this.getCarriedBlock();
        nbt.putShort("carried", (short)Block.getId(blockState.getBlock()));
        nbt.putShort("carriedData", (short)blockState.getBlock().getMetadataFromState(blockState));
    }

    @Override
    public void readCustomNbt(NbtCompound nbt) {
        super.readCustomNbt(nbt);
        BlockState blockState;
        if (nbt.contains("carried", NbtTypes.STRING)) {
            blockState = Block.byKey(nbt.getString("carried")).getStateFromMetadata(nbt.getShort("carriedData") & 65535);
        } else {
            blockState = Block.byId(nbt.getShort("carried")).getStateFromMetadata(nbt.getShort("carriedData") & 65535);
        }

        this.setCarriedBlock(blockState);
    }

    private boolean isLookedAtBy(PlayerEntity player) {
        ItemStack itemStack = player.inventory.armor[3];
        if (itemStack != null && itemStack.getItem() == Item.byBlock(Blocks.PUMPKIN)) {
            return false;
        }

        Vec3d vec3d = player.getRotationVector(1.0F).normalize();
        Vec3d vec3d2 = new Vec3d(this.x - player.x, this.getShape().minY + this.height / 2.0F - (player.y + player.getEyeHeight()), this.z - player.z);
        double d = vec3d2.length();
        vec3d2 = vec3d2.normalize();
        double e = vec3d.dot(vec3d2);
        return e > 1.0 - 0.025 / d ? player.canSee(this) : false;
    }

    @Override
    public float getEyeHeight() {
        return 2.55F;
    }

    @Override
    public void mobTick() {
        if (this.world.isClient) {
            for (int i = 0; i < 2; i++) {
                this.world
                    .addParticle(
                        ParticleType.PORTAL,
                        this.x + (this.random.nextDouble() - 0.5) * this.width,
                        this.y + this.random.nextDouble() * this.height - 0.25,
                        this.z + (this.random.nextDouble() - 0.5) * this.width,
                        (this.random.nextDouble() - 0.5) * 2.0,
                        -this.random.nextDouble(),
                        (this.random.nextDouble() - 0.5) * 2.0
                    );
            }
        }

        this.jumping = false;
        super.mobTick();
    }

    @Override
    protected void mobAiTick() {
        if (this.isInWaterOrRain()) {
            this.takeDamage(DamageSource.DROWN, 1.0F);
        }

        if (this.isAngry() && !this.attackedByPlayer && this.random.nextInt(100) == 0) {
            this.setAngry(false);
        }

        if (this.world.isSunny()) {
            float f = this.getBrightness(1.0F);
            if (f > 0.5F && this.world.hasSkyAccess(new BlockPos(this)) && this.random.nextFloat() * 30.0F < (f - 0.4F) * 2.0F) {
                this.setAttackTarget(null);
                this.setAngry(false);
                this.attackedByPlayer = false;
                this.teleport();
            }
        }

        super.mobAiTick();
    }

    protected boolean teleport() {
        double d = this.x + (this.random.nextDouble() - 0.5) * 64.0;
        double e = this.y + (this.random.nextInt(64) - 32);
        double f = this.z + (this.random.nextDouble() - 0.5) * 64.0;
        return this.teleportTo(d, e, f);
    }

    protected boolean teleportTo(Entity target) {
        Vec3d vec3d = new Vec3d(this.x - target.x, this.getShape().minY + this.height / 2.0F - target.y + target.getEyeHeight(), this.z - target.z);
        vec3d = vec3d.normalize();
        double d = 16.0;
        double e = this.x + (this.random.nextDouble() - 0.5) * 8.0 - vec3d.x * d;
        double f = this.y + (this.random.nextInt(16) - 8) - vec3d.y * d;
        double g = this.z + (this.random.nextDouble() - 0.5) * 8.0 - vec3d.z * d;
        return this.teleportTo(e, f, g);
    }

    protected boolean teleportTo(double x, double y, double z) {
        double d = this.x;
        double e = this.y;
        double f = this.z;
        this.x = x;
        this.y = y;
        this.z = z;
        boolean bl = false;
        BlockPos blockPos = new BlockPos(this.x, this.y, this.z);
        if (this.world.isChunkLoaded(blockPos)) {
            boolean bl2 = false;

            while (!bl2 && blockPos.getY() > 0) {
                BlockPos blockPos2 = blockPos.down();
                Block block = this.world.getBlockState(blockPos2).getBlock();
                if (block.getMaterial().blocksMovement()) {
                    bl2 = true;
                } else {
                    this.y--;
                    blockPos = blockPos2;
                }
            }

            if (bl2) {
                super.teleport(this.x, this.y, this.z);
                if (this.world.getCollisions(this, this.getShape()).isEmpty() && !this.world.containsLiquid(this.getShape())) {
                    bl = true;
                }
            }
        }

        if (!bl) {
            this.setPosition(d, e, f);
            return false;
        }

        int i = 128;

        for (int j = 0; j < i; j++) {
            double g = j / (i - 1.0);
            float h = (this.random.nextFloat() - 0.5F) * 0.2F;
            float k = (this.random.nextFloat() - 0.5F) * 0.2F;
            float l = (this.random.nextFloat() - 0.5F) * 0.2F;
            double m = d + (this.x - d) * g + (this.random.nextDouble() - 0.5) * this.width * 2.0;
            double n = e + (this.y - e) * g + this.random.nextDouble() * this.height;
            double o = f + (this.z - f) * g + (this.random.nextDouble() - 0.5) * this.width * 2.0;
            this.world.addParticle(ParticleType.PORTAL, m, n, o, h, k, l);
        }

        this.world.playSound(d, e, f, "mob.endermen.portal", 1.0F, 1.0F);
        this.playSound("mob.endermen.portal", 1.0F, 1.0F);
        return true;
    }

    @Override
    protected String getAmbientSound() {
        return this.isAngry() ? "mob.endermen.scream" : "mob.endermen.idle";
    }

    @Override
    protected String getHurtSound() {
        return "mob.endermen.hit";
    }

    @Override
    protected String getDeathSound() {
        return "mob.endermen.death";
    }

    @Override
    protected Item getDropItem() {
        return Items.ENDER_PEARL;
    }

    @Override
    protected void dropItems(boolean loot, int lootingMultiplier) {
        Item item = this.getDropItem();
        if (item != null) {
            int i = this.random.nextInt(2 + lootingMultiplier);

            for (int j = 0; j < i; j++) {
                this.dropItem(item, 1);
            }
        }
    }

    public void setCarriedBlock(BlockState state) {
        this.syncedData.update(16, (short)(Block.serialize(state) & 65535));
    }

    public BlockState getCarriedBlock() {
        return Block.deserialize(this.syncedData.getShort(16) & 65535);
    }

    @Override
    public boolean takeDamage(DamageSource source, float amount) {
        if (this.isInvulnerable(source)) {
            return false;
        }

        if (source.getAttacker() == null || !(source.getAttacker() instanceof EndermiteEntity)) {
            if (!this.world.isClient) {
                this.setAngry(true);
            }

            if (source instanceof EntityDamageSource && source.getAttacker() instanceof PlayerEntity) {
                if (source.getAttacker() instanceof ServerPlayerEntity && ((ServerPlayerEntity)source.getAttacker()).interactionManager.isCreative()) {
                    this.setAngry(false);
                } else {
                    this.attackedByPlayer = true;
                }
            }

            if (source instanceof ProjectileDamageSource) {
                this.attackedByPlayer = false;

                for (int i = 0; i < 64; i++) {
                    if (this.teleport()) {
                        return true;
                    }
                }

                return false;
            }
        }

        boolean bl = super.takeDamage(source, amount);
        if (source.bypassesArmor() && this.random.nextInt(10) != 0) {
            this.teleport();
        }

        return bl;
    }

    public boolean isAngry() {
        return this.syncedData.getByte(18) > 0;
    }

    public void setAngry(boolean angry) {
        this.syncedData.update(18, (byte)(angry ? 1 : 0));
    }

    static {
        HOLDABLE_BLOCKS.add(Blocks.GRASS);
        HOLDABLE_BLOCKS.add(Blocks.DIRT);
        HOLDABLE_BLOCKS.add(Blocks.SAND);
        HOLDABLE_BLOCKS.add(Blocks.GRAVEL);
        HOLDABLE_BLOCKS.add(Blocks.YELLOW_FLOWER);
        HOLDABLE_BLOCKS.add(Blocks.RED_FLOWER);
        HOLDABLE_BLOCKS.add(Blocks.BROWN_MUSHROOM);
        HOLDABLE_BLOCKS.add(Blocks.RED_MUSHROOM);
        HOLDABLE_BLOCKS.add(Blocks.TNT);
        HOLDABLE_BLOCKS.add(Blocks.CACTUS);
        HOLDABLE_BLOCKS.add(Blocks.CLAY);
        HOLDABLE_BLOCKS.add(Blocks.PUMPKIN);
        HOLDABLE_BLOCKS.add(Blocks.MELON_BLOCK);
        HOLDABLE_BLOCKS.add(Blocks.MYCELIUM);
    }

    static class LookAtPlayerGoal extends ActiveTargetGoal {
        private PlayerEntity pendingTarget;
        private int creepySoundTimer;
        private int targetFarAwayTicks;
        private EndermanEntity enderman;

        public LookAtPlayerGoal(EndermanEntity enderman) {
            super(enderman, PlayerEntity.class, true);
            this.enderman = enderman;
        }

        @Override
        public boolean canStart() {
            double d = this.getFollowRange();
            List<PlayerEntity> list = this.mob.world.getEntitiesOfType(PlayerEntity.class, this.mob.getShape().grown(d, 4.0, d), this.targetFilter);
            Collections.sort(list, this.comparator);
            if (list.isEmpty()) {
                return false;
            }

            this.pendingTarget = list.get(0);
            return true;
        }

        @Override
        public void start() {
            this.creepySoundTimer = 5;
            this.targetFarAwayTicks = 0;
        }

        @Override
        public void stop() {
            this.pendingTarget = null;
            this.enderman.setAngry(false);
            EntityAttributeInstance entityAttributeInstance = this.enderman.getAttribute(EntityAttributes.MOVEMENT_SPEED);
            entityAttributeInstance.removeModifier(EndermanEntity.ATTACK_SPEED_BOOST);
            super.stop();
        }

        @Override
        public boolean shouldContinue() {
            if (this.pendingTarget != null) {
                if (!this.enderman.isLookedAtBy(this.pendingTarget)) {
                    return false;
                }

                this.enderman.attackedByPlayer = true;
                this.enderman.lookAt(this.pendingTarget, 10.0F, 10.0F);
                return true;
            } else {
                return super.shouldContinue();
            }
        }

        @Override
        public void tick() {
            if (this.pendingTarget != null) {
                if (--this.creepySoundTimer <= 0) {
                    this.target = this.pendingTarget;
                    this.pendingTarget = null;
                    super.start();
                    this.enderman.playSound("mob.endermen.stare", 1.0F, 1.0F);
                    this.enderman.setAngry(true);
                    EntityAttributeInstance entityAttributeInstance = this.enderman.getAttribute(EntityAttributes.MOVEMENT_SPEED);
                    entityAttributeInstance.addModifier(EndermanEntity.ATTACK_SPEED_BOOST);
                }
            } else {
                if (this.target != null) {
                    if (this.target instanceof PlayerEntity && this.enderman.isLookedAtBy((PlayerEntity)this.target)) {
                        if (this.target.squaredDistanceTo(this.enderman) < 16.0) {
                            this.enderman.teleport();
                        }

                        this.targetFarAwayTicks = 0;
                    } else if (this.target.squaredDistanceTo(this.enderman) > 256.0 && this.targetFarAwayTicks++ >= 30 && this.enderman.teleportTo(this.target)
                        )
                     {
                        this.targetFarAwayTicks = 0;
                    }
                }

                super.tick();
            }
        }
    }

    static class PickUpBlockGoal extends Goal {
        private EndermanEntity enderman;

        public PickUpBlockGoal(EndermanEntity enderman) {
            this.enderman = enderman;
        }

        @Override
        public boolean canStart() {
            if (!this.enderman.world.getGameRules().getBoolean("mobGriefing")) {
                return false;
            } else {
                return this.enderman.getCarriedBlock().getBlock().getMaterial() != Material.AIR ? false : this.enderman.getRandom().nextInt(20) == 0;
            }
        }

        @Override
        public void tick() {
            Random random = this.enderman.getRandom();
            World world = this.enderman.world;
            int i = MathHelper.floor(this.enderman.x - 2.0 + random.nextDouble() * 4.0);
            int j = MathHelper.floor(this.enderman.y + random.nextDouble() * 3.0);
            int k = MathHelper.floor(this.enderman.z - 2.0 + random.nextDouble() * 4.0);
            BlockPos blockPos = new BlockPos(i, j, k);
            BlockState blockState = world.getBlockState(blockPos);
            Block block = blockState.getBlock();
            if (EndermanEntity.HOLDABLE_BLOCKS.contains(block)) {
                this.enderman.setCarriedBlock(blockState);
                world.setBlockState(blockPos, Blocks.AIR.defaultState());
            }
        }
    }

    static class PlaceBlockGoal extends Goal {
        private EndermanEntity enderman;

        public PlaceBlockGoal(EndermanEntity enderman) {
            this.enderman = enderman;
        }

        @Override
        public boolean canStart() {
            if (!this.enderman.world.getGameRules().getBoolean("mobGriefing")) {
                return false;
            } else {
                return this.enderman.getCarriedBlock().getBlock().getMaterial() == Material.AIR ? false : this.enderman.getRandom().nextInt(2000) == 0;
            }
        }

        @Override
        public void tick() {
            Random random = this.enderman.getRandom();
            World world = this.enderman.world;
            int i = MathHelper.floor(this.enderman.x - 1.0 + random.nextDouble() * 2.0);
            int j = MathHelper.floor(this.enderman.y + random.nextDouble() * 2.0);
            int k = MathHelper.floor(this.enderman.z - 1.0 + random.nextDouble() * 2.0);
            BlockPos blockPos = new BlockPos(i, j, k);
            Block block = world.getBlockState(blockPos).getBlock();
            Block block2 = world.getBlockState(blockPos.down()).getBlock();
            if (this.canPlaceBlock(world, blockPos, this.enderman.getCarriedBlock().getBlock(), block, block2)) {
                world.setBlockState(blockPos, this.enderman.getCarriedBlock(), SetBlockFlags.NOTIFY_NEIGHBORS | SetBlockFlags.NOTIFY_LISTENERS);
                this.enderman.setCarriedBlock(Blocks.AIR.defaultState());
            }
        }

        private boolean canPlaceBlock(World world, BlockPos pos, Block carriedBlock, Block blockInWorld, Block blockBelowInWorld) {
            if (!carriedBlock.canBePlaced(world, pos)) {
                return false;
            } else if (blockInWorld.getMaterial() != Material.AIR) {
                return false;
            } else {
                return blockBelowInWorld.getMaterial() == Material.AIR ? false : blockBelowInWorld.isCube();
            }
        }
    }
}
