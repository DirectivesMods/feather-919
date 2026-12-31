package net.minecraft.world.village;

import com.google.common.collect.Lists;
import com.mojang.authlib.GameProfile;
import java.util.Iterator;
import java.util.List;
import java.util.TreeMap;
import java.util.UUID;
import net.minecraft.block.Block;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.material.Material;
import net.minecraft.entity.living.LivingEntity;
import net.minecraft.entity.living.mob.IronGolemEntity;
import net.minecraft.entity.living.mob.passive.VillagerEntity;
import net.minecraft.entity.living.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.server.GameProfileCache;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.ornithemc.feather.constants.NbtTypes;

public class Village {
    private World world;
    private final List<VillageDoor> doors = Lists.newArrayList();
    private BlockPos combinedDoorPositions = BlockPos.ORIGIN;
    private BlockPos center = BlockPos.ORIGIN;
    private int radius;
    private int lastUpdateTick;
    private int ticks;
    private int populationSize;
    private int lastMatingTicks;
    private TreeMap<String, Integer> playerReputations = new TreeMap<>();
    private List<Village.Attacker> attackers = Lists.newArrayList();
    private int golems;

    public Village() {
    }

    public Village(World world) {
        this.world = world;
    }

    public void setWorld(World world) {
        this.world = world;
    }

    public void tick(int ticks) {
        this.ticks = ticks;
        this.removeInvalidDoors();
        this.cleanUpAttackers();
        if (ticks % 20 == 0) {
            this.updatePopulationSize();
        }

        if (ticks % 30 == 0) {
            this.updateIronGolemCount();
        }

        int i = this.populationSize / 10;
        if (this.golems < i && this.doors.size() > 20 && this.world.random.nextInt(7000) == 0) {
            Vec3d vec3d = this.getSpawnPosForIronGolem(this.center, 2, 4, 2);
            if (vec3d != null) {
                IronGolemEntity ironGolemEntity = new IronGolemEntity(this.world);
                ironGolemEntity.setPosition(vec3d.x, vec3d.y, vec3d.z);
                this.world.addEntity(ironGolemEntity);
                this.golems++;
            }
        }
    }

    private Vec3d getSpawnPosForIronGolem(BlockPos center, int rangeX, int rangeY, int rangeZ) {
        for (int i = 0; i < 10; i++) {
            BlockPos blockPos = center.add(this.world.random.nextInt(16) - 8, this.world.random.nextInt(6) - 3, this.world.random.nextInt(16) - 8);
            if (this.contains(blockPos) && this.canIronGolemSpawn(new BlockPos(rangeX, rangeY, rangeZ), blockPos)) {
                return new Vec3d(blockPos.getX(), blockPos.getY(), blockPos.getZ());
            }
        }

        return null;
    }

    private boolean canIronGolemSpawn(BlockPos range, BlockPos pos) {
        if (!World.hasSolidTop(this.world, pos.down())) {
            return false;
        }

        int i = pos.getX() - range.getX() / 2;
        int j = pos.getZ() - range.getZ() / 2;

        for (int k = i; k < i + range.getX(); k++) {
            for (int l = pos.getY(); l < pos.getY() + range.getY(); l++) {
                for (int m = j; m < j + range.getZ(); m++) {
                    if (this.world.getBlockState(new BlockPos(k, l, m)).getBlock().isSolid()) {
                        return false;
                    }
                }
            }
        }

        return true;
    }

    private void updateIronGolemCount() {
        List<IronGolemEntity> list = this.world
            .getEntitiesOfType(
                IronGolemEntity.class,
                new Box(
                    this.center.getX() - this.radius,
                    this.center.getY() - 4,
                    this.center.getZ() - this.radius,
                    this.center.getX() + this.radius,
                    this.center.getY() + 4,
                    this.center.getZ() + this.radius
                )
            );
        this.golems = list.size();
    }

    private void updatePopulationSize() {
        List<VillagerEntity> list = this.world
            .getEntitiesOfType(
                VillagerEntity.class,
                new Box(
                    this.center.getX() - this.radius,
                    this.center.getY() - 4,
                    this.center.getZ() - this.radius,
                    this.center.getX() + this.radius,
                    this.center.getY() + 4,
                    this.center.getZ() + this.radius
                )
            );
        this.populationSize = list.size();
        if (this.populationSize == 0) {
            this.playerReputations.clear();
        }
    }

    public BlockPos getCenter() {
        return this.center;
    }

    public int getRadius() {
        return this.radius;
    }

    public int getDoorCount() {
        return this.doors.size();
    }

    public int getTicksSinceUpdate() {
        return this.ticks - this.lastUpdateTick;
    }

    public int getPopulationSize() {
        return this.populationSize;
    }

    public boolean contains(BlockPos pos) {
        return this.center.squaredDistanceTo(pos) < this.radius * this.radius;
    }

    public List<VillageDoor> getDoors() {
        return this.doors;
    }

    public VillageDoor getNearestDoor(BlockPos pos) {
        VillageDoor villageDoor = null;
        int i = Integer.MAX_VALUE;

        for (VillageDoor villageDoor2 : this.doors) {
            int j = villageDoor2.squaredDistanceTo(pos);
            if (j < i) {
                villageDoor = villageDoor2;
                i = j;
            }
        }

        return villageDoor;
    }

    public VillageDoor getNearestTickingDoor(BlockPos pos) {
        VillageDoor villageDoor = null;
        int i = Integer.MAX_VALUE;

        for (VillageDoor villageDoor2 : this.doors) {
            int j = villageDoor2.squaredDistanceTo(pos);
            if (j > 256) {
                j *= 1000;
            } else {
                j = villageDoor2.getRestrictedTicks();
            }

            if (j < i) {
                villageDoor = villageDoor2;
                i = j;
            }
        }

        return villageDoor;
    }

    public VillageDoor getDoor(BlockPos pos) {
        if (this.center.squaredDistanceTo(pos) > this.radius * this.radius) {
            return null;
        }

        for (VillageDoor villageDoor : this.doors) {
            if (villageDoor.getPos().getX() == pos.getX()
                && villageDoor.getPos().getZ() == pos.getZ()
                && Math.abs(villageDoor.getPos().getY() - pos.getY()) <= 1) {
                return villageDoor;
            }
        }

        return null;
    }

    public void addDoor(VillageDoor door) {
        this.doors.add(door);
        this.combinedDoorPositions = this.combinedDoorPositions.add(door.getPos());
        this.updateCenterAndRadius();
        this.lastUpdateTick = door.getLastUpdateTick();
    }

    public boolean isEmpty() {
        return this.doors.isEmpty();
    }

    public void addOrUpdateAttacker(LivingEntity attacker) {
        for (Village.Attacker attacker2 : this.attackers) {
            if (attacker2.attacker == attacker) {
                attacker2.lastUpdateTick = this.ticks;
                return;
            }
        }

        this.attackers.add(new Village.Attacker(attacker, this.ticks));
    }

    public LivingEntity getNearestAttacker(LivingEntity entity) {
        double d = Double.MAX_VALUE;
        Village.Attacker attacker = null;

        for (int i = 0; i < this.attackers.size(); i++) {
            Village.Attacker attacker2 = this.attackers.get(i);
            double e = attacker2.attacker.squaredDistanceTo(entity);
            if (!(e > d)) {
                attacker = attacker2;
                d = e;
            }
        }

        return attacker != null ? attacker.attacker : null;
    }

    public PlayerEntity getNearestPlayer(LivingEntity entity) {
        double d = Double.MAX_VALUE;
        PlayerEntity playerEntity = null;

        for (String string : this.playerReputations.keySet()) {
            if (this.hasBadReputation(string)) {
                PlayerEntity playerEntity2 = this.world.getPlayer(string);
                if (playerEntity2 != null) {
                    double e = playerEntity2.squaredDistanceTo(entity);
                    if (!(e > d)) {
                        playerEntity = playerEntity2;
                        d = e;
                    }
                }
            }
        }

        return playerEntity;
    }

    private void cleanUpAttackers() {
        Iterator<Village.Attacker> iterator = this.attackers.iterator();

        while (iterator.hasNext()) {
            Village.Attacker attacker = iterator.next();
            if (!attacker.attacker.isAlive() || Math.abs(this.ticks - attacker.lastUpdateTick) > 300) {
                iterator.remove();
            }
        }
    }

    private void removeInvalidDoors() {
        boolean bl = false;
        boolean bl2 = this.world.random.nextInt(50) == 0;
        Iterator<VillageDoor> iterator = this.doors.iterator();

        while (iterator.hasNext()) {
            VillageDoor villageDoor = iterator.next();
            if (bl2) {
                villageDoor.resetRestrictedTicks();
            }

            if (!this.isWoodenDoor(villageDoor.getPos()) || Math.abs(this.ticks - villageDoor.getLastUpdateTick()) > 1200) {
                this.combinedDoorPositions = this.combinedDoorPositions.subtract(villageDoor.getPos());
                bl = true;
                villageDoor.setOutSideVillage(true);
                iterator.remove();
            }
        }

        if (bl) {
            this.updateCenterAndRadius();
        }
    }

    private boolean isWoodenDoor(BlockPos pos) {
        Block block = this.world.getBlockState(pos).getBlock();
        return block instanceof DoorBlock ? block.getMaterial() == Material.WOOD : false;
    }

    private void updateCenterAndRadius() {
        int i = this.doors.size();
        if (i == 0) {
            this.center = new BlockPos(0, 0, 0);
            this.radius = 0;
        } else {
            this.center = new BlockPos(this.combinedDoorPositions.getX() / i, this.combinedDoorPositions.getY() / i, this.combinedDoorPositions.getZ() / i);
            int j = 0;

            for (VillageDoor villageDoor : this.doors) {
                j = Math.max(villageDoor.squaredDistanceTo(this.center), j);
            }

            this.radius = Math.max(32, (int)Math.sqrt(j) + 1);
        }
    }

    public int getReputation(String playerName) {
        Integer integer = this.playerReputations.get(playerName);
        return integer != null ? integer : 0;
    }

    public int updateReputation(String playerName, int reputation) {
        int i = this.getReputation(playerName);
        int j = MathHelper.clamp(i + reputation, -30, 10);
        this.playerReputations.put(playerName, j);
        return j;
    }

    public boolean hasBadReputation(String playerName) {
        return this.getReputation(playerName) <= -15;
    }

    public void readNbt(NbtCompound nbt) {
        this.populationSize = nbt.getInt("PopSize");
        this.radius = nbt.getInt("Radius");
        this.golems = nbt.getInt("Golems");
        this.lastUpdateTick = nbt.getInt("Stable");
        this.ticks = nbt.getInt("Tick");
        this.lastMatingTicks = nbt.getInt("MTick");
        this.center = new BlockPos(nbt.getInt("CX"), nbt.getInt("CY"), nbt.getInt("CZ"));
        this.combinedDoorPositions = new BlockPos(nbt.getInt("ACX"), nbt.getInt("ACY"), nbt.getInt("ACZ"));
        NbtList nbtList = nbt.getList("Doors", NbtTypes.COMPOUND);

        for (int i = 0; i < nbtList.size(); i++) {
            NbtCompound nbtCompound = nbtList.getCompound(i);
            VillageDoor villageDoor = new VillageDoor(
                new BlockPos(nbtCompound.getInt("X"), nbtCompound.getInt("Y"), nbtCompound.getInt("Z")),
                nbtCompound.getInt("IDX"),
                nbtCompound.getInt("IDZ"),
                nbtCompound.getInt("TS")
            );
            this.doors.add(villageDoor);
        }

        NbtList nbtList2 = nbt.getList("Players", NbtTypes.COMPOUND);

        for (int j = 0; j < nbtList2.size(); j++) {
            NbtCompound nbtCompound2 = nbtList2.getCompound(j);
            if (nbtCompound2.contains("UUID")) {
                GameProfileCache gameProfileCache = MinecraftServer.getInstance().getGameProfileCache();
                GameProfile gameProfile = gameProfileCache.get(UUID.fromString(nbtCompound2.getString("UUID")));
                if (gameProfile != null) {
                    this.playerReputations.put(gameProfile.getName(), nbtCompound2.getInt("S"));
                }
            } else {
                this.playerReputations.put(nbtCompound2.getString("Name"), nbtCompound2.getInt("S"));
            }
        }
    }

    public void writeNbt(NbtCompound nbt) {
        nbt.putInt("PopSize", this.populationSize);
        nbt.putInt("Radius", this.radius);
        nbt.putInt("Golems", this.golems);
        nbt.putInt("Stable", this.lastUpdateTick);
        nbt.putInt("Tick", this.ticks);
        nbt.putInt("MTick", this.lastMatingTicks);
        nbt.putInt("CX", this.center.getX());
        nbt.putInt("CY", this.center.getY());
        nbt.putInt("CZ", this.center.getZ());
        nbt.putInt("ACX", this.combinedDoorPositions.getX());
        nbt.putInt("ACY", this.combinedDoorPositions.getY());
        nbt.putInt("ACZ", this.combinedDoorPositions.getZ());
        NbtList nbtList = new NbtList();

        for (VillageDoor villageDoor : this.doors) {
            NbtCompound nbtCompound = new NbtCompound();
            nbtCompound.putInt("X", villageDoor.getPos().getX());
            nbtCompound.putInt("Y", villageDoor.getPos().getY());
            nbtCompound.putInt("Z", villageDoor.getPos().getZ());
            nbtCompound.putInt("IDX", villageDoor.getIndoorsOffsetX());
            nbtCompound.putInt("IDZ", villageDoor.getIndoorsOffsetZ());
            nbtCompound.putInt("TS", villageDoor.getLastUpdateTick());
            nbtList.addElement(nbtCompound);
        }

        nbt.put("Doors", nbtList);
        NbtList nbtList2 = new NbtList();

        for (String string : this.playerReputations.keySet()) {
            NbtCompound nbtCompound2 = new NbtCompound();
            GameProfileCache gameProfileCache = MinecraftServer.getInstance().getGameProfileCache();
            GameProfile gameProfile = gameProfileCache.get(string);
            if (gameProfile != null) {
                nbtCompound2.putString("UUID", gameProfile.getId().toString());
                nbtCompound2.putInt("S", this.playerReputations.get(string));
                nbtList2.addElement(nbtCompound2);
            }
        }

        nbt.put("Players", nbtList2);
    }

    public void stopMating() {
        this.lastMatingTicks = this.ticks;
    }

    public boolean canMate() {
        return this.lastMatingTicks == 0 || this.ticks - this.lastMatingTicks >= 3600;
    }

    public void updateAllReputations(int reputation) {
        for (String string : this.playerReputations.keySet()) {
            this.updateReputation(string, reputation);
        }
    }

    class Attacker {
        public LivingEntity attacker;
        public int lastUpdateTick;

        Attacker(LivingEntity attacker, int ticks) {
            this.attacker = attacker;
            this.lastUpdateTick = ticks;
        }
    }
}
