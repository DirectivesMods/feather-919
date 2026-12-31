package net.minecraft.world.gen.structure;

import java.util.List;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.block.entity.DispenserBlockEntity;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.BlockState;
import net.minecraft.item.DoorItem;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import net.ornithemc.feather.constants.SetBlockFlags;

public abstract class StructurePiece {
    protected StructureBox bounds;
    protected Direction facing;
    protected int generationDepth;

    public StructurePiece() {
    }

    protected StructurePiece(int generationDepth) {
        this.generationDepth = generationDepth;
    }

    public NbtCompound toNbt() {
        NbtCompound nbtCompound = new NbtCompound();
        nbtCompound.putString("id", StructureRegistry.getId(this));
        nbtCompound.put("BB", this.bounds.toNbt());
        nbtCompound.putInt("O", this.facing == null ? -1 : this.facing.getIdHorizontal());
        nbtCompound.putInt("GD", this.generationDepth);
        this.writeNbt(nbtCompound);
        return nbtCompound;
    }

    protected abstract void writeNbt(NbtCompound nbt);

    public void readNbt(World world, NbtCompound nbt) {
        if (nbt.contains("BB")) {
            this.bounds = new StructureBox(nbt.getIntArray("BB"));
        }

        int i = nbt.getInt("O");
        this.facing = i == -1 ? null : Direction.byIdHorizontal(i);
        this.generationDepth = nbt.getInt("GD");
        this.readNbt(nbt);
    }

    protected abstract void readNbt(NbtCompound nbt);

    public void addChildren(StructurePiece start, List<StructurePiece> pieces, Random random) {
    }

    public abstract boolean postProcess(World world, Random random, StructureBox bounds);

    public StructureBox getBounds() {
        return this.bounds;
    }

    public int getGenerationDepth() {
        return this.generationDepth;
    }

    public static StructurePiece getIntersectingPiece(List<StructurePiece> pieces, StructureBox bounds) {
        for (StructurePiece structurePiece : pieces) {
            if (structurePiece.getBounds() != null && structurePiece.getBounds().intersects(bounds)) {
                return structurePiece;
            }
        }

        return null;
    }

    public BlockPos getCenterPos() {
        return new BlockPos(this.bounds.getCenter());
    }

    protected boolean bordersOnLiquids(World world, StructureBox bounds) {
        int i = Math.max(this.bounds.minX - 1, bounds.minX);
        int j = Math.max(this.bounds.minY - 1, bounds.minY);
        int k = Math.max(this.bounds.minZ - 1, bounds.minZ);
        int l = Math.min(this.bounds.maxX + 1, bounds.maxX);
        int m = Math.min(this.bounds.maxY + 1, bounds.maxY);
        int n = Math.min(this.bounds.maxZ + 1, bounds.maxZ);
        BlockPos.Mutable mutable = new BlockPos.Mutable();

        for (int o = i; o <= l; o++) {
            for (int p = k; p <= n; p++) {
                if (world.getBlockState(mutable.set(o, j, p)).getBlock().getMaterial().isLiquid()) {
                    return true;
                }

                if (world.getBlockState(mutable.set(o, m, p)).getBlock().getMaterial().isLiquid()) {
                    return true;
                }
            }
        }

        for (int q = i; q <= l; q++) {
            for (int r = j; r <= m; r++) {
                if (world.getBlockState(mutable.set(q, r, k)).getBlock().getMaterial().isLiquid()) {
                    return true;
                }

                if (world.getBlockState(mutable.set(q, r, n)).getBlock().getMaterial().isLiquid()) {
                    return true;
                }
            }
        }

        for (int s = k; s <= n; s++) {
            for (int t = j; t <= m; t++) {
                if (world.getBlockState(mutable.set(i, t, s)).getBlock().getMaterial().isLiquid()) {
                    return true;
                }

                if (world.getBlockState(mutable.set(l, t, s)).getBlock().getMaterial().isLiquid()) {
                    return true;
                }
            }
        }

        return false;
    }

    protected int transformX(int x, int z) {
        if (this.facing == null) {
            return x;
        }

        switch (this.facing) {
            case NORTH:
            case SOUTH:
                return this.bounds.minX + x;
            case WEST:
                return this.bounds.maxX - z;
            case EAST:
                return this.bounds.minX + z;
            default:
                return x;
        }
    }

    protected int transformY(int y) {
        return this.facing == null ? y : y + this.bounds.minY;
    }

    protected int transformZ(int x, int z) {
        if (this.facing == null) {
            return z;
        }

        switch (this.facing) {
            case NORTH:
                return this.bounds.maxZ - z;
            case SOUTH:
                return this.bounds.minZ + z;
            case WEST:
            case EAST:
                return this.bounds.minZ + x;
            default:
                return z;
        }
    }

    protected int postProcessBlockMetadata(Block block, int facing) {
        if (block == Blocks.RAIL) {
            if (this.facing == Direction.WEST || this.facing == Direction.EAST) {
                if (facing == 1) {
                    return 0;
                }

                return 1;
            }
        } else if (block instanceof DoorBlock) {
            if (this.facing == Direction.SOUTH) {
                if (facing == 0) {
                    return 2;
                }

                if (facing == 2) {
                    return 0;
                }
            } else {
                if (this.facing == Direction.WEST) {
                    return facing + 1 & 3;
                }

                if (this.facing == Direction.EAST) {
                    return facing + 3 & 3;
                }
            }
        } else if (block != Blocks.STONE_STAIRS
            && block != Blocks.OAK_STAIRS
            && block != Blocks.NETHER_BRICK_STAIRS
            && block != Blocks.STONE_BRICK_STAIRS
            && block != Blocks.SANDSTONE_STAIRS) {
            if (block == Blocks.LADDER) {
                if (this.facing == Direction.SOUTH) {
                    if (facing == Direction.NORTH.getId()) {
                        return Direction.SOUTH.getId();
                    }

                    if (facing == Direction.SOUTH.getId()) {
                        return Direction.NORTH.getId();
                    }
                } else if (this.facing == Direction.WEST) {
                    if (facing == Direction.NORTH.getId()) {
                        return Direction.WEST.getId();
                    }

                    if (facing == Direction.SOUTH.getId()) {
                        return Direction.EAST.getId();
                    }

                    if (facing == Direction.WEST.getId()) {
                        return Direction.NORTH.getId();
                    }

                    if (facing == Direction.EAST.getId()) {
                        return Direction.SOUTH.getId();
                    }
                } else if (this.facing == Direction.EAST) {
                    if (facing == Direction.NORTH.getId()) {
                        return Direction.EAST.getId();
                    }

                    if (facing == Direction.SOUTH.getId()) {
                        return Direction.WEST.getId();
                    }

                    if (facing == Direction.WEST.getId()) {
                        return Direction.NORTH.getId();
                    }

                    if (facing == Direction.EAST.getId()) {
                        return Direction.SOUTH.getId();
                    }
                }
            } else if (block == Blocks.STONE_BUTTON) {
                if (this.facing == Direction.SOUTH) {
                    if (facing == 3) {
                        return 4;
                    }

                    if (facing == 4) {
                        return 3;
                    }
                } else if (this.facing == Direction.WEST) {
                    if (facing == 3) {
                        return 1;
                    }

                    if (facing == 4) {
                        return 2;
                    }

                    if (facing == 2) {
                        return 3;
                    }

                    if (facing == 1) {
                        return 4;
                    }
                } else if (this.facing == Direction.EAST) {
                    if (facing == 3) {
                        return 2;
                    }

                    if (facing == 4) {
                        return 1;
                    }

                    if (facing == 2) {
                        return 3;
                    }

                    if (facing == 1) {
                        return 4;
                    }
                }
            } else if (block == Blocks.TRIPWIRE_HOOK || block instanceof HorizontalFacingBlock) {
                Direction direction = Direction.byIdHorizontal(facing);
                if (this.facing == Direction.SOUTH) {
                    if (direction == Direction.SOUTH || direction == Direction.NORTH) {
                        return direction.getOpposite().getIdHorizontal();
                    }
                } else if (this.facing == Direction.WEST) {
                    if (direction == Direction.NORTH) {
                        return Direction.WEST.getIdHorizontal();
                    }

                    if (direction == Direction.SOUTH) {
                        return Direction.EAST.getIdHorizontal();
                    }

                    if (direction == Direction.WEST) {
                        return Direction.NORTH.getIdHorizontal();
                    }

                    if (direction == Direction.EAST) {
                        return Direction.SOUTH.getIdHorizontal();
                    }
                } else if (this.facing == Direction.EAST) {
                    if (direction == Direction.NORTH) {
                        return Direction.EAST.getIdHorizontal();
                    }

                    if (direction == Direction.SOUTH) {
                        return Direction.WEST.getIdHorizontal();
                    }

                    if (direction == Direction.WEST) {
                        return Direction.NORTH.getIdHorizontal();
                    }

                    if (direction == Direction.EAST) {
                        return Direction.SOUTH.getIdHorizontal();
                    }
                }
            } else if (block == Blocks.PISTON || block == Blocks.STICKY_PISTON || block == Blocks.LEVER || block == Blocks.DISPENSER) {
                if (this.facing == Direction.SOUTH) {
                    if (facing == Direction.NORTH.getId() || facing == Direction.SOUTH.getId()) {
                        return Direction.byId(facing).getOpposite().getId();
                    }
                } else if (this.facing == Direction.WEST) {
                    if (facing == Direction.NORTH.getId()) {
                        return Direction.WEST.getId();
                    }

                    if (facing == Direction.SOUTH.getId()) {
                        return Direction.EAST.getId();
                    }

                    if (facing == Direction.WEST.getId()) {
                        return Direction.NORTH.getId();
                    }

                    if (facing == Direction.EAST.getId()) {
                        return Direction.SOUTH.getId();
                    }
                } else if (this.facing == Direction.EAST) {
                    if (facing == Direction.NORTH.getId()) {
                        return Direction.EAST.getId();
                    }

                    if (facing == Direction.SOUTH.getId()) {
                        return Direction.WEST.getId();
                    }

                    if (facing == Direction.WEST.getId()) {
                        return Direction.NORTH.getId();
                    }

                    if (facing == Direction.EAST.getId()) {
                        return Direction.SOUTH.getId();
                    }
                }
            }
        } else if (this.facing == Direction.SOUTH) {
            if (facing == 2) {
                return 3;
            }

            if (facing == 3) {
                return 2;
            }
        } else if (this.facing == Direction.WEST) {
            if (facing == 0) {
                return 2;
            }

            if (facing == 1) {
                return 3;
            }

            if (facing == 2) {
                return 0;
            }

            if (facing == 3) {
                return 1;
            }
        } else if (this.facing == Direction.EAST) {
            if (facing == 0) {
                return 2;
            }

            if (facing == 1) {
                return 3;
            }

            if (facing == 2) {
                return 1;
            }

            if (facing == 3) {
                return 0;
            }
        }

        return facing;
    }

    protected void setBlockState(World world, BlockState state, int x, int y, int z, StructureBox bounds) {
        BlockPos blockPos = new BlockPos(this.transformX(x, z), this.transformY(y), this.transformZ(x, z));
        if (bounds.contains(blockPos)) {
            world.setBlockState(blockPos, state, SetBlockFlags.NOTIFY_LISTENERS);
        }
    }

    protected BlockState getBlockState(World world, int x, int y, int z, StructureBox bounds) {
        int i = this.transformX(x, z);
        int j = this.transformY(y);
        int k = this.transformZ(x, z);
        BlockPos blockPos = new BlockPos(i, j, k);
        return !bounds.contains(blockPos) ? Blocks.AIR.defaultState() : world.getBlockState(blockPos);
    }

    protected void fillAir(World world, StructureBox bounds, int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
        for (int i = minY; i <= maxY; i++) {
            for (int j = minX; j <= maxX; j++) {
                for (int k = minZ; k <= maxZ; k++) {
                    this.setBlockState(world, Blocks.AIR.defaultState(), j, i, k, bounds);
                }
            }
        }
    }

    protected void fillWithOutline(
        World world, StructureBox bounds, int minX, int minY, int minZ, int maxX, int maxY, int maxZ, BlockState edge, BlockState filler, boolean avoidAir
    ) {
        for (int i = minY; i <= maxY; i++) {
            for (int j = minX; j <= maxX; j++) {
                for (int k = minZ; k <= maxZ; k++) {
                    if (!avoidAir || this.getBlockState(world, j, i, k, bounds).getBlock().getMaterial() != Material.AIR) {
                        if (i != minY && i != maxY && j != minX && j != maxX && k != minZ && k != maxZ) {
                            this.setBlockState(world, filler, j, i, k, bounds);
                        } else {
                            this.setBlockState(world, edge, j, i, k, bounds);
                        }
                    }
                }
            }
        }
    }

    protected void fill(
        World world,
        StructureBox bounds,
        int minX,
        int minY,
        int minZ,
        int maxX,
        int maxY,
        int maxZ,
        boolean avoidAir,
        Random random,
        StructurePiece.BlockPicker blocks
    ) {
        for (int i = minY; i <= maxY; i++) {
            for (int j = minX; j <= maxX; j++) {
                for (int k = minZ; k <= maxZ; k++) {
                    if (!avoidAir || this.getBlockState(world, j, i, k, bounds).getBlock().getMaterial() != Material.AIR) {
                        blocks.pick(random, j, i, k, i == minY || i == maxY || j == minX || j == maxX || k == minZ || k == maxZ);
                        this.setBlockState(world, blocks.getBlockState(), j, i, k, bounds);
                    }
                }
            }
        }
    }

    protected void fillRandomlyWithOutline(
        World world,
        StructureBox bounds,
        Random random,
        float threshold,
        int minX,
        int minY,
        int minZ,
        int maxX,
        int maxY,
        int maxZ,
        BlockState edge,
        BlockState filler,
        boolean avoidAir
    ) {
        for (int i = minY; i <= maxY; i++) {
            for (int j = minX; j <= maxX; j++) {
                for (int k = minZ; k <= maxZ; k++) {
                    if (!(random.nextFloat() > threshold) && (!avoidAir || this.getBlockState(world, j, i, k, bounds).getBlock().getMaterial() != Material.AIR)
                        )
                     {
                        if (i != minY && i != maxY && j != minX && j != maxX && k != minZ && k != maxZ) {
                            this.setBlockState(world, filler, j, i, k, bounds);
                        } else {
                            this.setBlockState(world, edge, j, i, k, bounds);
                        }
                    }
                }
            }
        }
    }

    protected void setBlockStateWithThreshold(World world, StructureBox bounds, Random random, float threshold, int x, int y, int z, BlockState state) {
        if (random.nextFloat() < threshold) {
            this.setBlockState(world, state, x, y, z, bounds);
        }
    }

    protected void placeUpperHemisphere(
        World world, StructureBox bounds, int minX, int minY, int minZ, int maxX, int maxY, int maxZ, BlockState state, boolean avoidAir
    ) {
        float f = maxX - minX + 1;
        float g = maxY - minY + 1;
        float h = maxZ - minZ + 1;
        float i = minX + f / 2.0F;
        float j = minZ + h / 2.0F;

        for (int k = minY; k <= maxY; k++) {
            float l = (k - minY) / g;

            for (int m = minX; m <= maxX; m++) {
                float n = (m - i) / (f * 0.5F);

                for (int o = minZ; o <= maxZ; o++) {
                    float p = (o - j) / (h * 0.5F);
                    if (!avoidAir || this.getBlockState(world, m, k, o, bounds).getBlock().getMaterial() != Material.AIR) {
                        float q = n * n + l * l + p * p;
                        if (q <= 1.05F) {
                            this.setBlockState(world, state, m, k, o, bounds);
                        }
                    }
                }
            }
        }
    }

    protected void fillAirColumnUp(World world, int x, int y, int z, StructureBox bounds) {
        BlockPos blockPos = new BlockPos(this.transformX(x, z), this.transformY(y), this.transformZ(x, z));
        if (bounds.contains(blockPos)) {
            while (!world.isAir(blockPos) && blockPos.getY() < 255) {
                world.setBlockState(blockPos, Blocks.AIR.defaultState(), SetBlockFlags.NOTIFY_LISTENERS);
                blockPos = blockPos.up();
            }
        }
    }

    protected void fillColumnDown(World world, BlockState state, int x, int y, int z, StructureBox bounds) {
        int i = this.transformX(x, z);
        int j = this.transformY(y);
        int k = this.transformZ(x, z);
        if (bounds.contains(new BlockPos(i, j, k))) {
            while ((world.isAir(new BlockPos(i, j, k)) || world.getBlockState(new BlockPos(i, j, k)).getBlock().getMaterial().isLiquid()) && j > 1) {
                world.setBlockState(new BlockPos(i, j, k), state, SetBlockFlags.NOTIFY_LISTENERS);
                j--;
            }
        }
    }

    protected boolean placeChestWithLoot(World world, StructureBox bounds, Random random, int x, int y, int z, List<LootEntry> entries, int amount) {
        BlockPos blockPos = new BlockPos(this.transformX(x, z), this.transformY(y), this.transformZ(x, z));
        if (bounds.contains(blockPos) && world.getBlockState(blockPos).getBlock() != Blocks.CHEST) {
            BlockState blockState = Blocks.CHEST.defaultState();
            world.setBlockState(blockPos, Blocks.CHEST.updateFacing(world, blockPos, blockState), SetBlockFlags.NOTIFY_LISTENERS);
            BlockEntity blockEntity = world.getBlockEntity(blockPos);
            if (blockEntity instanceof ChestBlockEntity) {
                LootEntry.addLoot(random, entries, (ChestBlockEntity)blockEntity, amount);
            }

            return true;
        } else {
            return false;
        }
    }

    protected boolean placeDispenserWithLoot(
        World world, StructureBox bounds, Random random, int x, int y, int z, int facing, List<LootEntry> entries, int amount
    ) {
        BlockPos blockPos = new BlockPos(this.transformX(x, z), this.transformY(y), this.transformZ(x, z));
        if (bounds.contains(blockPos) && world.getBlockState(blockPos).getBlock() != Blocks.DISPENSER) {
            world.setBlockState(
                blockPos, Blocks.DISPENSER.getStateFromMetadata(this.postProcessBlockMetadata(Blocks.DISPENSER, facing)), SetBlockFlags.NOTIFY_LISTENERS
            );
            BlockEntity blockEntity = world.getBlockEntity(blockPos);
            if (blockEntity instanceof DispenserBlockEntity) {
                LootEntry.addLoot(random, entries, (DispenserBlockEntity)blockEntity, amount);
            }

            return true;
        } else {
            return false;
        }
    }

    protected void placeWoodenDoor(World world, StructureBox bounds, Random random, int x, int y, int z, Direction facing) {
        BlockPos blockPos = new BlockPos(this.transformX(x, z), this.transformY(y), this.transformZ(x, z));
        if (bounds.contains(blockPos)) {
            DoorItem.place(world, blockPos, facing.counterClockwiseY(), Blocks.WOODEN_DOOR);
        }
    }

    public void move(int dx, int dy, int dz) {
        this.bounds.move(dx, dy, dz);
    }

    public abstract static class BlockPicker {
        protected BlockState state = Blocks.AIR.defaultState();

        protected BlockPicker() {
        }

        public abstract void pick(Random randomm, int x, int y, int z, boolean isNonAir);

        public BlockState getBlockState() {
            return this.state;
        }
    }
}
