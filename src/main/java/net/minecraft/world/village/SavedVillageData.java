package net.minecraft.world.village;

import com.google.common.collect.Lists;
import java.util.Iterator;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.material.Material;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import net.minecraft.world.dimension.Dimension;
import net.minecraft.world.saveddata.SavedData;
import net.ornithemc.feather.constants.NbtTypes;

public class SavedVillageData extends SavedData {
    private World world;
    private final List<BlockPos> pendingUpdates = Lists.newArrayList();
    private final List<VillageDoor> pendingDoors = Lists.newArrayList();
    private final List<Village> villages = Lists.newArrayList();
    private int ticks;

    public SavedVillageData(String string) {
        super(string);
    }

    public SavedVillageData(World world) {
        super(getId(world.dimension));
        this.world = world;
        this.markDirty();
    }

    public void setWorld(World world) {
        this.world = world;

        for (Village village : this.villages) {
            village.setWorld(world);
        }
    }

    public void markForUpdate(BlockPos pos) {
        if (this.pendingUpdates.size() <= 64) {
            if (!this.isMarkedForUpdate(pos)) {
                this.pendingUpdates.add(pos);
            }
        }
    }

    public void tick() {
        this.ticks++;

        for (Village village : this.villages) {
            village.tick(this.ticks);
        }

        this.removeEmptyVillages();
        this.runPendingUpdate();
        this.addPendingDoors();
        if (this.ticks % 400 == 0) {
            this.markDirty();
        }
    }

    private void removeEmptyVillages() {
        Iterator<Village> iterator = this.villages.iterator();

        while (iterator.hasNext()) {
            Village village = iterator.next();
            if (village.isEmpty()) {
                iterator.remove();
                this.markDirty();
            }
        }
    }

    public List<Village> getVillages() {
        return this.villages;
    }

    public Village getNearestVillage(BlockPos pos, int range) {
        Village village = null;
        double d = Float.MAX_VALUE;

        for (Village village2 : this.villages) {
            double e = village2.getCenter().squaredDistanceTo(pos);
            if (!(e >= d)) {
                float f = range + village2.getRadius();
                if (!(e > f * f)) {
                    village = village2;
                    d = e;
                }
            }
        }

        return village;
    }

    private void runPendingUpdate() {
        if (!this.pendingUpdates.isEmpty()) {
            this.addOrUpdateDoorsAround(this.pendingUpdates.remove(0));
        }
    }

    private void addPendingDoors() {
        for (int i = 0; i < this.pendingDoors.size(); i++) {
            VillageDoor villageDoor = this.pendingDoors.get(i);
            Village village = this.getNearestVillage(villageDoor.getPos(), 32);
            if (village == null) {
                village = new Village(this.world);
                this.villages.add(village);
                this.markDirty();
            }

            village.addDoor(villageDoor);
        }

        this.pendingDoors.clear();
    }

    private void addOrUpdateDoorsAround(BlockPos pos) {
        int i = 16;
        int j = 4;
        int k = 16;

        for (int l = -i; l < i; l++) {
            for (int m = -j; m < j; m++) {
                for (int n = -k; n < k; n++) {
                    BlockPos blockPos = pos.add(l, m, n);
                    if (this.isWoodenDoor(blockPos)) {
                        VillageDoor villageDoor = this.getDoor(blockPos);
                        if (villageDoor == null) {
                            this.addDoor(blockPos);
                        } else {
                            villageDoor.setLastUpdateTick(this.ticks);
                        }
                    }
                }
            }
        }
    }

    private VillageDoor getDoor(BlockPos pos) {
        for (VillageDoor villageDoor : this.pendingDoors) {
            if (villageDoor.getPos().getX() == pos.getX()
                && villageDoor.getPos().getZ() == pos.getZ()
                && Math.abs(villageDoor.getPos().getY() - pos.getY()) <= 1) {
                return villageDoor;
            }
        }

        for (Village village : this.villages) {
            VillageDoor villageDoor2 = village.getDoor(pos);
            if (villageDoor2 != null) {
                return villageDoor2;
            }
        }

        return null;
    }

    private void addDoor(BlockPos pos) {
        Direction direction = DoorBlock.getFacing(this.world, pos);
        Direction direction2 = direction.getOpposite();
        int i = this.getDistanceToSkyAccess(pos, direction, 5);
        int j = this.getDistanceToSkyAccess(pos, direction2, i + 1);
        if (i != j) {
            this.pendingDoors.add(new VillageDoor(pos, i < j ? direction : direction2, this.ticks));
        }
    }

    private int getDistanceToSkyAccess(BlockPos pos, Direction dir, int min) {
        int i = 0;

        for (int j = 1; j <= 5; j++) {
            if (this.world.hasSkyAccess(pos.offset(dir, j))) {
                if (++i >= min) {
                    return i;
                }
            }
        }

        return i;
    }

    private boolean isMarkedForUpdate(BlockPos pos) {
        for (BlockPos blockPos : this.pendingUpdates) {
            if (blockPos.equals(pos)) {
                return true;
            }
        }

        return false;
    }

    private boolean isWoodenDoor(BlockPos pos) {
        Block block = this.world.getBlockState(pos).getBlock();
        return block instanceof DoorBlock ? block.getMaterial() == Material.WOOD : false;
    }

    @Override
    public void readNbt(NbtCompound nbt) {
        this.ticks = nbt.getInt("Tick");
        NbtList nbtList = nbt.getList("Villages", NbtTypes.COMPOUND);

        for (int i = 0; i < nbtList.size(); i++) {
            NbtCompound nbtCompound = nbtList.getCompound(i);
            Village village = new Village();
            village.readNbt(nbtCompound);
            this.villages.add(village);
        }
    }

    @Override
    public void writeNbt(NbtCompound nbt) {
        nbt.putInt("Tick", this.ticks);
        NbtList nbtList = new NbtList();

        for (Village village : this.villages) {
            NbtCompound nbtCompound = new NbtCompound();
            village.writeNbt(nbtCompound);
            nbtList.addElement(nbtCompound);
        }

        nbt.put("Villages", nbtList);
    }

    public static String getId(Dimension dimension) {
        return "villages" + dimension.getDataSuffix();
    }
}
