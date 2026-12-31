package net.minecraft.client.entity.living.player;

import net.minecraft.block.entity.SignBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.game.BookEditScreen;
import net.minecraft.client.gui.screen.game.CommandBlockScreen;
import net.minecraft.client.gui.screen.game.SignEditScreen;
import net.minecraft.client.gui.screen.game.inventory.AnvilScreen;
import net.minecraft.client.gui.screen.game.inventory.BeaconScreen;
import net.minecraft.client.gui.screen.game.inventory.BrewingStandScreen;
import net.minecraft.client.gui.screen.game.inventory.ChestScreen;
import net.minecraft.client.gui.screen.game.inventory.CraftingTableScreen;
import net.minecraft.client.gui.screen.game.inventory.DispenserScreen;
import net.minecraft.client.gui.screen.game.inventory.EnchantingTableScreen;
import net.minecraft.client.gui.screen.game.inventory.FurnaceScreen;
import net.minecraft.client.gui.screen.game.inventory.HopperScreen;
import net.minecraft.client.gui.screen.game.inventory.HorseScreen;
import net.minecraft.client.gui.screen.game.inventory.VillagerScreen;
import net.minecraft.client.network.handler.ClientPlayNetworkHandler;
import net.minecraft.client.sound.instance.MinecartWithPlayerSoundInstance;
import net.minecraft.client.sound.instance.SimpleSoundInstance;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.living.effect.StatusEffect;
import net.minecraft.entity.living.mob.passive.animal.HorseBaseEntity;
import net.minecraft.entity.particle.ParticleType;
import net.minecraft.entity.vehicle.MinecartEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.menu.MenuProvider;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.ArmSwingC2SPacket;
import net.minecraft.network.packet.c2s.play.ChatMessageC2SPacket;
import net.minecraft.network.packet.c2s.play.ClientStatusC2SPacket;
import net.minecraft.network.packet.c2s.play.CloseInventoryMenuC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerAbilitiesC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerHandActionC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerInputC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerMovementActionC2SPacket;
import net.minecraft.resource.Identifier;
import net.minecraft.server.command.source.CommandExecutor;
import net.minecraft.stat.PlayerStats;
import net.minecraft.stat.Stat;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import net.minecraft.world.village.trade.Trader;

public class LocalClientPlayerEntity extends ClientPlayerEntity {
    public final ClientPlayNetworkHandler networkHandler;
    private final PlayerStats stats;
    private double sentX;
    private double sentY;
    private double sentZ;
    private float sentYaw;
    private float sentPitch;
    private boolean sentSneaking;
    private boolean sentSprinting;
    private int ticksSinceSentPosition;
    private boolean healthInitialized;
    private String serverBrand;
    public Input input;
    protected Minecraft minecraft;
    protected int doubleTapSprintTime;
    public int sprintTimer;
    public float easedYaw;
    public float easedPitch;
    public float lastEasedYaw;
    public float lastEasedPitch;
    private int horseJumpTimer;
    private float horseJumpSize;
    public float portalTime;
    public float lastPortalTime;

    public LocalClientPlayerEntity(Minecraft minecraft, World world, ClientPlayNetworkHandler networkHandler, PlayerStats statHandler) {
        super(world, networkHandler.getProfile());
        this.networkHandler = networkHandler;
        this.stats = statHandler;
        this.minecraft = minecraft;
        this.dimension = 0;
    }

    @Override
    public boolean takeDamage(DamageSource source, float amount) {
        return false;
    }

    @Override
    public void heal(float amount) {
    }

    @Override
    public void startRiding(Entity entity) {
        super.startRiding(entity);
        if (entity instanceof MinecartEntity) {
            this.minecraft.getSoundManager().play(new MinecartWithPlayerSoundInstance(this, (MinecartEntity)entity));
        }
    }

    @Override
    public void tick() {
        if (this.world.isChunkLoaded(new BlockPos(this.x, 0.0, this.z))) {
            super.tick();
            if (this.isRiding()) {
                this.networkHandler.sendPacket(new PlayerMoveC2SPacket.Angles(this.yaw, this.pitch, this.onGround));
                this.networkHandler.sendPacket(new PlayerInputC2SPacket(this.sidewaysSpeed, this.forwardSpeed, this.input.jumping, this.input.sneaking));
            } else {
                this.sendMovementToServer();
            }
        }
    }

    public void sendMovementToServer() {
        boolean bl = this.isSprinting();
        if (bl != this.sentSprinting) {
            if (bl) {
                this.networkHandler.sendPacket(new PlayerMovementActionC2SPacket(this, PlayerMovementActionC2SPacket.Action.START_SPRINTING));
            } else {
                this.networkHandler.sendPacket(new PlayerMovementActionC2SPacket(this, PlayerMovementActionC2SPacket.Action.STOP_SPRINTING));
            }

            this.sentSprinting = bl;
        }

        boolean bl2 = this.isSneaking();
        if (bl2 != this.sentSneaking) {
            if (bl2) {
                this.networkHandler.sendPacket(new PlayerMovementActionC2SPacket(this, PlayerMovementActionC2SPacket.Action.START_SNEAKING));
            } else {
                this.networkHandler.sendPacket(new PlayerMovementActionC2SPacket(this, PlayerMovementActionC2SPacket.Action.STOP_SNEAKING));
            }

            this.sentSneaking = bl2;
        }

        if (this.isCamera()) {
            double d = this.x - this.sentX;
            double e = this.getShape().minY - this.sentY;
            double f = this.z - this.sentZ;
            double g = this.yaw - this.sentYaw;
            double h = this.pitch - this.sentPitch;
            boolean bl3 = d * d + e * e + f * f > 9.0E-4 || this.ticksSinceSentPosition >= 20;
            boolean bl4 = g != 0.0 || h != 0.0;
            if (this.vehicle == null) {
                if (bl3 && bl4) {
                    this.networkHandler
                        .sendPacket(new PlayerMoveC2SPacket.PositionAndAngles(this.x, this.getShape().minY, this.z, this.yaw, this.pitch, this.onGround));
                } else if (bl3) {
                    this.networkHandler.sendPacket(new PlayerMoveC2SPacket.Position(this.x, this.getShape().minY, this.z, this.onGround));
                } else if (bl4) {
                    this.networkHandler.sendPacket(new PlayerMoveC2SPacket.Angles(this.yaw, this.pitch, this.onGround));
                } else {
                    this.networkHandler.sendPacket(new PlayerMoveC2SPacket(this.onGround));
                }
            } else {
                this.networkHandler
                    .sendPacket(new PlayerMoveC2SPacket.PositionAndAngles(this.velocityX, -999.0, this.velocityZ, this.yaw, this.pitch, this.onGround));
                bl3 = false;
            }

            this.ticksSinceSentPosition++;
            if (bl3) {
                this.sentX = this.x;
                this.sentY = this.getShape().minY;
                this.sentZ = this.z;
                this.ticksSinceSentPosition = 0;
            }

            if (bl4) {
                this.sentYaw = this.yaw;
                this.sentPitch = this.pitch;
            }
        }
    }

    @Override
    public ItemEntity dropItem(boolean whole) {
        PlayerHandActionC2SPacket.Action action = whole ? PlayerHandActionC2SPacket.Action.DROP_ALL_ITEMS : PlayerHandActionC2SPacket.Action.DROP_ITEM;
        this.networkHandler.sendPacket(new PlayerHandActionC2SPacket(action, BlockPos.ORIGIN, Direction.DOWN));
        return null;
    }

    @Override
    protected void spawnItem(ItemEntity item) {
    }

    public void sendChat(String message) {
        this.networkHandler.sendPacket(new ChatMessageC2SPacket(message));
    }

    @Override
    public void swingArm() {
        super.swingArm();
        this.networkHandler.sendPacket(new ArmSwingC2SPacket());
    }

    @Override
    public void respawn() {
        this.networkHandler.sendPacket(new ClientStatusC2SPacket(ClientStatusC2SPacket.Status.PERFORM_RESPAWN));
    }

    @Override
    protected void applyDamage(DamageSource source, float damage) {
        if (!this.isInvulnerable(source)) {
            this.setHealth(this.getHealth() - damage);
        }
    }

    @Override
    public void closeMenu() {
        this.networkHandler.sendPacket(new CloseInventoryMenuC2SPacket(this.menu.networkId));
        this.doCloseMenu();
    }

    public void doCloseMenu() {
        this.inventory.setCursorItem(null);
        super.closeMenu();
        this.minecraft.openScreen(null);
    }

    public void damageTo(float health) {
        if (this.healthInitialized) {
            float f = this.getHealth() - health;
            if (f <= 0.0F) {
                this.setHealth(health);
                if (f < 0.0F) {
                    this.invulnerableTimer = this.invulnerableTicks / 2;
                }
            } else {
                this.lastDamageTaken = f;
                this.setHealth(this.getHealth());
                this.invulnerableTimer = this.invulnerableTicks;
                this.applyDamage(DamageSource.GENERIC, f);
                this.damagedTimer = this.damagedTime = 10;
            }
        } else {
            this.setHealth(health);
            this.healthInitialized = true;
        }
    }

    @Override
    public void incrementStat(Stat stat, int amount) {
        if (stat != null) {
            if (stat.local) {
                super.incrementStat(stat, amount);
            }
        }
    }

    @Override
    public void syncAbilities() {
        this.networkHandler.sendPacket(new PlayerAbilitiesC2SPacket(this.abilities));
    }

    @Override
    public boolean isLocal() {
        return true;
    }

    protected void startRidingJump() {
        this.networkHandler
            .sendPacket(new PlayerMovementActionC2SPacket(this, PlayerMovementActionC2SPacket.Action.RIDING_JUMP, (int)(this.getRidingJumpProgress() * 100.0F)));
    }

    public void openRidingInventory() {
        this.networkHandler.sendPacket(new PlayerMovementActionC2SPacket(this, PlayerMovementActionC2SPacket.Action.OPEN_HORSE_INVENTORY));
    }

    public void setServerBrand(String serverBrand) {
        this.serverBrand = serverBrand;
    }

    public String getServerBrand() {
        return this.serverBrand;
    }

    public PlayerStats getStats() {
        return this.stats;
    }

    @Override
    public void addMessage(Text message) {
        this.minecraft.gui.getChat().addMessage(message);
    }

    @Override
    protected boolean pushAwayFrom(double x, double y, double z) {
        if (this.noClip) {
            return false;
        }

        BlockPos blockPos = new BlockPos(x, y, z);
        double d = x - blockPos.getX();
        double e = z - blockPos.getZ();
        if (!this.canSurvive(blockPos)) {
            int i = -1;
            double f = 9999.0;
            if (this.canSurvive(blockPos.west()) && d < f) {
                f = d;
                i = 0;
            }

            if (this.canSurvive(blockPos.east()) && 1.0 - d < f) {
                f = 1.0 - d;
                i = 1;
            }

            if (this.canSurvive(blockPos.north()) && e < f) {
                f = e;
                i = 4;
            }

            if (this.canSurvive(blockPos.south()) && 1.0 - e < f) {
                f = 1.0 - e;
                i = 5;
            }

            float g = 0.1F;
            if (i == 0) {
                this.velocityX = -g;
            }

            if (i == 1) {
                this.velocityX = g;
            }

            if (i == 4) {
                this.velocityZ = -g;
            }

            if (i == 5) {
                this.velocityZ = g;
            }
        }

        return false;
    }

    private boolean canSurvive(BlockPos pos) {
        return !this.world.getBlockState(pos).getBlock().isSolid() && !this.world.getBlockState(pos.up()).getBlock().isSolid();
    }

    @Override
    public void setSprinting(boolean sprinting) {
        super.setSprinting(sprinting);
        this.sprintTimer = sprinting ? 600 : 0;
    }

    public void setXp(float xpProgress, int xp, int xpLevel) {
        this.xpProgress = xpProgress;
        this.xp = xp;
        this.xpLevel = xpLevel;
    }

    @Override
    public void sendMessage(Text message) {
        this.minecraft.gui.getChat().addMessage(message);
    }

    @Override
    public boolean canUseCommand(int permissionLevel, String command) {
        return permissionLevel <= 0;
    }

    @Override
    public BlockPos getCommandSourceBlockPos() {
        return new BlockPos(this.x + 0.5, this.y + 0.5, this.z + 0.5);
    }

    @Override
    public void playSound(String id, float volume, float pitch) {
        this.world.playSound(this.x, this.y, this.z, id, volume, pitch, false);
    }

    @Override
    public boolean isLocallyControlled() {
        return true;
    }

    public boolean isRidingRideableMob() {
        return this.vehicle != null && this.vehicle instanceof HorseBaseEntity && ((HorseBaseEntity)this.vehicle).isSaddled();
    }

    public float getRidingJumpProgress() {
        return this.horseJumpSize;
    }

    @Override
    public void openSignEditor(SignBlockEntity sign) {
        this.minecraft.openScreen(new SignEditScreen(sign));
    }

    @Override
    public void openCommandBlockMenu(CommandExecutor commandBlock) {
        this.minecraft.openScreen(new CommandBlockScreen(commandBlock));
    }

    @Override
    public void openEditBookScreen(ItemStack book) {
        Item item = book.getItem();
        if (item == Items.WRITABLE_BOOK) {
            this.minecraft.openScreen(new BookEditScreen(this, book, true));
        }
    }

    @Override
    public void openChestMenu(Inventory inventory) {
        String string = inventory instanceof MenuProvider ? ((MenuProvider)inventory).getMenuType() : "minecraft:container";
        if ("minecraft:chest".equals(string)) {
            this.minecraft.openScreen(new ChestScreen(this.inventory, inventory));
        } else if ("minecraft:hopper".equals(string)) {
            this.minecraft.openScreen(new HopperScreen(this.inventory, inventory));
        } else if ("minecraft:furnace".equals(string)) {
            this.minecraft.openScreen(new FurnaceScreen(this.inventory, inventory));
        } else if ("minecraft:brewing_stand".equals(string)) {
            this.minecraft.openScreen(new BrewingStandScreen(this.inventory, inventory));
        } else if ("minecraft:beacon".equals(string)) {
            this.minecraft.openScreen(new BeaconScreen(this.inventory, inventory));
        } else if (!"minecraft:dispenser".equals(string) && !"minecraft:dropper".equals(string)) {
            this.minecraft.openScreen(new ChestScreen(this.inventory, inventory));
        } else {
            this.minecraft.openScreen(new DispenserScreen(this.inventory, inventory));
        }
    }

    @Override
    public void openHorseMenu(HorseBaseEntity horse, Inventory inventory) {
        this.minecraft.openScreen(new HorseScreen(this.inventory, inventory, horse));
    }

    @Override
    public void openMenu(MenuProvider menuProvider) {
        String string = menuProvider.getMenuType();
        if ("minecraft:crafting_table".equals(string)) {
            this.minecraft.openScreen(new CraftingTableScreen(this.inventory, this.world));
        } else if ("minecraft:enchanting_table".equals(string)) {
            this.minecraft.openScreen(new EnchantingTableScreen(this.inventory, this.world, menuProvider));
        } else if ("minecraft:anvil".equals(string)) {
            this.minecraft.openScreen(new AnvilScreen(this.inventory, this.world));
        }
    }

    @Override
    public void openTraderMenu(Trader trader) {
        this.minecraft.openScreen(new VillagerScreen(this.inventory, trader, this.world));
    }

    @Override
    public void addCritParticles(Entity entity) {
        this.minecraft.particleManager.addEmitter(entity, ParticleType.CRIT);
    }

    @Override
    public void addEnchantedCritParticles(Entity entity) {
        this.minecraft.particleManager.addEmitter(entity, ParticleType.CRIT_MAGIC);
    }

    @Override
    public boolean isSneaking() {
        boolean bl = this.input != null ? this.input.sneaking : false;
        return bl && !this.sleeping;
    }

    @Override
    public void serverTickAi() {
        super.serverTickAi();
        if (this.isCamera()) {
            this.sidewaysSpeed = this.input.movementSideways;
            this.forwardSpeed = this.input.movementForward;
            this.jumping = this.input.jumping;
            this.lastEasedYaw = this.easedYaw;
            this.lastEasedPitch = this.easedPitch;
            this.easedPitch = (float)(this.easedPitch + (this.pitch - this.easedPitch) * 0.5);
            this.easedYaw = (float)(this.easedYaw + (this.yaw - this.easedYaw) * 0.5);
        }
    }

    protected boolean isCamera() {
        return this.minecraft.getCamera() == this;
    }

    @Override
    public void mobTick() {
        if (this.sprintTimer > 0) {
            this.sprintTimer--;
            if (this.sprintTimer == 0) {
                this.setSprinting(false);
            }
        }

        if (this.doubleTapSprintTime > 0) {
            this.doubleTapSprintTime--;
        }

        this.lastPortalTime = this.portalTime;
        if (this.inPortal) {
            if (this.minecraft.screen != null && !this.minecraft.screen.shouldPauseGame()) {
                this.minecraft.openScreen(null);
            }

            if (this.portalTime == 0.0F) {
                this.minecraft.getSoundManager().play(SimpleSoundInstance.of(new Identifier("portal.trigger"), this.random.nextFloat() * 0.4F + 0.8F));
            }

            this.portalTime += 0.0125F;
            if (this.portalTime >= 1.0F) {
                this.portalTime = 1.0F;
            }

            this.inPortal = false;
        } else if (this.hasStatusEffect(StatusEffect.NAUSEA) && this.getEffectInstance(StatusEffect.NAUSEA).getDuration() > 60) {
            this.portalTime += 0.006666667F;
            if (this.portalTime > 1.0F) {
                this.portalTime = 1.0F;
            }
        } else {
            if (this.portalTime > 0.0F) {
                this.portalTime -= 0.05F;
            }

            if (this.portalTime < 0.0F) {
                this.portalTime = 0.0F;
            }
        }

        if (this.portalCooldown > 0) {
            this.portalCooldown--;
        }

        boolean bl = this.input.jumping;
        boolean bl2 = this.input.sneaking;
        float f = 0.8F;
        boolean bl3 = this.input.movementForward >= f;
        this.input.tick();
        if (this.hasItemInUse() && !this.isRiding()) {
            this.input.movementSideways *= 0.2F;
            this.input.movementForward *= 0.2F;
            this.doubleTapSprintTime = 0;
        }

        this.pushAwayFrom(this.x - this.width * 0.35, this.getShape().minY + 0.5, this.z + this.width * 0.35);
        this.pushAwayFrom(this.x - this.width * 0.35, this.getShape().minY + 0.5, this.z - this.width * 0.35);
        this.pushAwayFrom(this.x + this.width * 0.35, this.getShape().minY + 0.5, this.z - this.width * 0.35);
        this.pushAwayFrom(this.x + this.width * 0.35, this.getShape().minY + 0.5, this.z + this.width * 0.35);
        boolean bl4 = this.getHungerManager().getFoodLevel() > 6.0F || this.abilities.canFly;
        if (this.onGround
            && !bl2
            && !bl3
            && this.input.movementForward >= f
            && !this.isSprinting()
            && bl4
            && !this.hasItemInUse()
            && !this.hasStatusEffect(StatusEffect.BLINDNESS)) {
            if (this.doubleTapSprintTime <= 0 && !this.minecraft.options.sprintKey.isPressed()) {
                this.doubleTapSprintTime = 7;
            } else {
                this.setSprinting(true);
            }
        }

        if (!this.isSprinting()
            && this.input.movementForward >= f
            && bl4
            && !this.hasItemInUse()
            && !this.hasStatusEffect(StatusEffect.BLINDNESS)
            && this.minecraft.options.sprintKey.isPressed()) {
            this.setSprinting(true);
        }

        if (this.isSprinting() && (this.input.movementForward < f || this.collidingHorizontally || !bl4)) {
            this.setSprinting(false);
        }

        if (this.abilities.canFly) {
            if (this.minecraft.interactionManager.isSpectator()) {
                if (!this.abilities.flying) {
                    this.abilities.flying = true;
                    this.syncAbilities();
                }
            } else if (!bl && this.input.jumping) {
                if (this.pressedJumpTwiceTimer == 0) {
                    this.pressedJumpTwiceTimer = 7;
                } else {
                    this.abilities.flying = !this.abilities.flying;
                    this.syncAbilities();
                    this.pressedJumpTwiceTimer = 0;
                }
            }
        }

        if (this.abilities.flying && this.isCamera()) {
            if (this.input.sneaking) {
                this.velocityY = this.velocityY - this.abilities.getFlySpeed() * 3.0F;
            }

            if (this.input.jumping) {
                this.velocityY = this.velocityY + this.abilities.getFlySpeed() * 3.0F;
            }
        }

        if (this.isRidingRideableMob()) {
            if (this.horseJumpTimer < 0) {
                this.horseJumpTimer++;
                if (this.horseJumpTimer == 0) {
                    this.horseJumpSize = 0.0F;
                }
            }

            if (bl && !this.input.jumping) {
                this.horseJumpTimer = -10;
                this.startRidingJump();
            } else if (!bl && this.input.jumping) {
                this.horseJumpTimer = 0;
                this.horseJumpSize = 0.0F;
            } else if (bl) {
                this.horseJumpTimer++;
                if (this.horseJumpTimer < 10) {
                    this.horseJumpSize = this.horseJumpTimer * 0.1F;
                } else {
                    this.horseJumpSize = 0.8F + 2.0F / (this.horseJumpTimer - 9) * 0.1F;
                }
            }
        } else {
            this.horseJumpSize = 0.0F;
        }

        super.mobTick();
        if (this.onGround && this.abilities.flying && !this.minecraft.interactionManager.isSpectator()) {
            this.abilities.flying = false;
            this.syncAbilities();
        }
    }
}
