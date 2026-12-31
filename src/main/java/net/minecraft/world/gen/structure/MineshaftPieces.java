package net.minecraft.world.gen.structure;

import com.google.common.collect.Lists;
import java.util.List;
import java.util.Random;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.MobSpawnerBlockEntity;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.BlockState;
import net.minecraft.entity.vehicle.ChestMinecartEntity;
import net.minecraft.item.DyeColor;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import net.ornithemc.feather.constants.NbtTypes;
import net.ornithemc.feather.constants.SetBlockFlags;

public class MineshaftPieces {
    private static final List<LootEntry> LOOT_ENTRIES = Lists.newArrayList(
        new LootEntry(Items.IRON_INGOT, 0, 1, 5, 10),
        new LootEntry(Items.GOLD_INGOT, 0, 1, 3, 5),
        new LootEntry(Items.REDSTONE, 0, 4, 9, 5),
        new LootEntry(Items.DYE, DyeColor.BLUE.getMetadata(), 4, 9, 5),
        new LootEntry(Items.DIAMOND, 0, 1, 2, 3),
        new LootEntry(Items.COAL, 0, 3, 8, 10),
        new LootEntry(Items.BREAD, 0, 1, 3, 15),
        new LootEntry(Items.IRON_PICKAXE, 0, 1, 1, 1),
        new LootEntry(Item.byBlock(Blocks.RAIL), 0, 4, 8, 1),
        new LootEntry(Items.MELON_SEEDS, 0, 2, 4, 10),
        new LootEntry(Items.PUMPKIN_SEEDS, 0, 2, 4, 10),
        new LootEntry(Items.SADDLE, 0, 1, 1, 3),
        new LootEntry(Items.IRON_HORSE_ARMOR, 0, 1, 1, 1)
    );

    public static void register() {
        StructureRegistry.registerPiece(MineshaftPieces.Corridor.class, "MSCorridor");
        StructureRegistry.registerPiece(MineshaftPieces.Crossing.class, "MSCrossing");
        StructureRegistry.registerPiece(MineshaftPieces.Room.class, "MSRoom");
        StructureRegistry.registerPiece(MineshaftPieces.Stairs.class, "MSStairs");
    }

    private static StructurePiece createPiece(List<StructurePiece> pieces, Random random, int x, int y, int z, Direction facing, int generationDepth) {
        int i = random.nextInt(100);
        if (i >= 80) {
            StructureBox structureBox = MineshaftPieces.Crossing.findSize(pieces, random, x, y, z, facing);
            if (structureBox != null) {
                return new MineshaftPieces.Crossing(generationDepth, random, structureBox, facing);
            }
        } else if (i >= 70) {
            StructureBox structureBox2 = MineshaftPieces.Stairs.findSize(pieces, random, x, y, z, facing);
            if (structureBox2 != null) {
                return new MineshaftPieces.Stairs(generationDepth, random, structureBox2, facing);
            }
        } else {
            StructureBox structureBox3 = MineshaftPieces.Corridor.findSize(pieces, random, x, y, z, facing);
            if (structureBox3 != null) {
                return new MineshaftPieces.Corridor(generationDepth, random, structureBox3, facing);
            }
        }

        return null;
    }

    private static StructurePiece generateNextPiece(
        StructurePiece startPiece, List<StructurePiece> pieces, Random random, int x, int y, int z, Direction facing, int generationDepth
    ) {
        if (generationDepth > 8) {
            return null;
        }

        if (Math.abs(x - startPiece.getBounds().minX) <= 80 && Math.abs(z - startPiece.getBounds().minZ) <= 80) {
            StructurePiece structurePiece = createPiece(pieces, random, x, y, z, facing, generationDepth + 1);
            if (structurePiece != null) {
                pieces.add(structurePiece);
                structurePiece.addChildren(startPiece, pieces, random);
            }

            return structurePiece;
        } else {
            return null;
        }
    }

    public static class Corridor extends StructurePiece {
        private boolean hasRails;
        private boolean hasCobwebs;
        private boolean hasSpiderSpawner;
        private int sections;

        public Corridor() {
        }

        @Override
        protected void writeNbt(NbtCompound nbt) {
            nbt.putBoolean("hr", this.hasRails);
            nbt.putBoolean("sc", this.hasCobwebs);
            nbt.putBoolean("hps", this.hasSpiderSpawner);
            nbt.putInt("Num", this.sections);
        }

        @Override
        protected void readNbt(NbtCompound nbt) {
            this.hasRails = nbt.getBoolean("hr");
            this.hasCobwebs = nbt.getBoolean("sc");
            this.hasSpiderSpawner = nbt.getBoolean("hps");
            this.sections = nbt.getInt("Num");
        }

        public Corridor(int generationDepth, Random random, StructureBox bounds, Direction facing) {
            super(generationDepth);
            this.facing = facing;
            this.bounds = bounds;
            this.hasRails = random.nextInt(3) == 0;
            this.hasCobwebs = !this.hasRails && random.nextInt(23) == 0;
            if (this.facing != Direction.NORTH && this.facing != Direction.SOUTH) {
                this.sections = bounds.getSpanX() / 5;
            } else {
                this.sections = bounds.getSpanZ() / 5;
            }
        }

        public static StructureBox findSize(List<StructurePiece> pieces, Random random, int x, int y, int z, Direction facing) {
            StructureBox structureBox = new StructureBox(x, y, z, x, y + 2, z);

            int i;
            for (i = random.nextInt(3) + 2; i > 0; i--) {
                int j = i * 5;
                switch (facing) {
                    case NORTH:
                        structureBox.maxX = x + 2;
                        structureBox.minZ = z - (j - 1);
                        break;
                    case SOUTH:
                        structureBox.maxX = x + 2;
                        structureBox.maxZ = z + (j - 1);
                        break;
                    case WEST:
                        structureBox.minX = x - (j - 1);
                        structureBox.maxZ = z + 2;
                        break;
                    case EAST:
                        structureBox.maxX = x + (j - 1);
                        structureBox.maxZ = z + 2;
                }

                if (StructurePiece.getIntersectingPiece(pieces, structureBox) == null) {
                    break;
                }
            }

            return i > 0 ? structureBox : null;
        }

        @Override
        public void addChildren(StructurePiece start, List<StructurePiece> pieces, Random random) {
            int i = this.getGenerationDepth();
            int j = random.nextInt(4);
            if (this.facing != null) {
                switch (this.facing) {
                    case NORTH:
                        if (j <= 1) {
                            MineshaftPieces.generateNextPiece(
                                start, pieces, random, this.bounds.minX, this.bounds.minY - 1 + random.nextInt(3), this.bounds.minZ - 1, this.facing, i
                            );
                        } else if (j == 2) {
                            MineshaftPieces.generateNextPiece(
                                start, pieces, random, this.bounds.minX - 1, this.bounds.minY - 1 + random.nextInt(3), this.bounds.minZ, Direction.WEST, i
                            );
                        } else {
                            MineshaftPieces.generateNextPiece(
                                start, pieces, random, this.bounds.maxX + 1, this.bounds.minY - 1 + random.nextInt(3), this.bounds.minZ, Direction.EAST, i
                            );
                        }
                        break;
                    case SOUTH:
                        if (j <= 1) {
                            MineshaftPieces.generateNextPiece(
                                start, pieces, random, this.bounds.minX, this.bounds.minY - 1 + random.nextInt(3), this.bounds.maxZ + 1, this.facing, i
                            );
                        } else if (j == 2) {
                            MineshaftPieces.generateNextPiece(
                                start, pieces, random, this.bounds.minX - 1, this.bounds.minY - 1 + random.nextInt(3), this.bounds.maxZ - 3, Direction.WEST, i
                            );
                        } else {
                            MineshaftPieces.generateNextPiece(
                                start, pieces, random, this.bounds.maxX + 1, this.bounds.minY - 1 + random.nextInt(3), this.bounds.maxZ - 3, Direction.EAST, i
                            );
                        }
                        break;
                    case WEST:
                        if (j <= 1) {
                            MineshaftPieces.generateNextPiece(
                                start, pieces, random, this.bounds.minX - 1, this.bounds.minY - 1 + random.nextInt(3), this.bounds.minZ, this.facing, i
                            );
                        } else if (j == 2) {
                            MineshaftPieces.generateNextPiece(
                                start, pieces, random, this.bounds.minX, this.bounds.minY - 1 + random.nextInt(3), this.bounds.minZ - 1, Direction.NORTH, i
                            );
                        } else {
                            MineshaftPieces.generateNextPiece(
                                start, pieces, random, this.bounds.minX, this.bounds.minY - 1 + random.nextInt(3), this.bounds.maxZ + 1, Direction.SOUTH, i
                            );
                        }
                        break;
                    case EAST:
                        if (j <= 1) {
                            MineshaftPieces.generateNextPiece(
                                start, pieces, random, this.bounds.maxX + 1, this.bounds.minY - 1 + random.nextInt(3), this.bounds.minZ, this.facing, i
                            );
                        } else if (j == 2) {
                            MineshaftPieces.generateNextPiece(
                                start, pieces, random, this.bounds.maxX - 3, this.bounds.minY - 1 + random.nextInt(3), this.bounds.minZ - 1, Direction.NORTH, i
                            );
                        } else {
                            MineshaftPieces.generateNextPiece(
                                start, pieces, random, this.bounds.maxX - 3, this.bounds.minY - 1 + random.nextInt(3), this.bounds.maxZ + 1, Direction.SOUTH, i
                            );
                        }
                }
            }

            if (i < 8) {
                if (this.facing != Direction.NORTH && this.facing != Direction.SOUTH) {
                    for (int m = this.bounds.minX + 3; m + 3 <= this.bounds.maxX; m += 5) {
                        int n = random.nextInt(5);
                        if (n == 0) {
                            MineshaftPieces.generateNextPiece(start, pieces, random, m, this.bounds.minY, this.bounds.minZ - 1, Direction.NORTH, i + 1);
                        } else if (n == 1) {
                            MineshaftPieces.generateNextPiece(start, pieces, random, m, this.bounds.minY, this.bounds.maxZ + 1, Direction.SOUTH, i + 1);
                        }
                    }
                } else {
                    for (int k = this.bounds.minZ + 3; k + 3 <= this.bounds.maxZ; k += 5) {
                        int l = random.nextInt(5);
                        if (l == 0) {
                            MineshaftPieces.generateNextPiece(start, pieces, random, this.bounds.minX - 1, this.bounds.minY, k, Direction.WEST, i + 1);
                        } else if (l == 1) {
                            MineshaftPieces.generateNextPiece(start, pieces, random, this.bounds.maxX + 1, this.bounds.minY, k, Direction.EAST, i + 1);
                        }
                    }
                }
            }
        }

        @Override
        protected boolean placeChestWithLoot(World world, StructureBox bounds, Random random, int x, int y, int z, List<LootEntry> entries, int amount) {
            BlockPos blockPos = new BlockPos(this.transformX(x, z), this.transformY(y), this.transformZ(x, z));
            if (bounds.contains(blockPos) && world.getBlockState(blockPos).getBlock().getMaterial() == Material.AIR) {
                int i = random.nextBoolean() ? 1 : 0;
                world.setBlockState(blockPos, Blocks.RAIL.getStateFromMetadata(this.postProcessBlockMetadata(Blocks.RAIL, i)), SetBlockFlags.NOTIFY_LISTENERS);
                ChestMinecartEntity chestMinecartEntity = new ChestMinecartEntity(world, blockPos.getX() + 0.5F, blockPos.getY() + 0.5F, blockPos.getZ() + 0.5F);
                LootEntry.addLoot(random, entries, chestMinecartEntity, amount);
                world.addEntity(chestMinecartEntity);
                return true;
            } else {
                return false;
            }
        }

        @Override
        public boolean postProcess(World world, Random random, StructureBox bounds) {
            if (this.bordersOnLiquids(world, bounds)) {
                return false;
            }

            int i = 0;
            int j = 2;
            int k = 0;
            int l = 2;
            int m = this.sections * 5 - 1;
            this.fillWithOutline(world, bounds, 0, 0, 0, 2, 1, m, Blocks.AIR.defaultState(), Blocks.AIR.defaultState(), false);
            this.fillRandomlyWithOutline(world, bounds, random, 0.8F, 0, 2, 0, 2, 2, m, Blocks.AIR.defaultState(), Blocks.AIR.defaultState(), false);
            if (this.hasCobwebs) {
                this.fillRandomlyWithOutline(world, bounds, random, 0.6F, 0, 0, 0, 2, 1, m, Blocks.WEB.defaultState(), Blocks.AIR.defaultState(), false);
            }

            for (int n = 0; n < this.sections; n++) {
                int o = 2 + n * 5;
                this.fillWithOutline(world, bounds, 0, 0, o, 0, 1, o, Blocks.FENCE.defaultState(), Blocks.AIR.defaultState(), false);
                this.fillWithOutline(world, bounds, 2, 0, o, 2, 1, o, Blocks.FENCE.defaultState(), Blocks.AIR.defaultState(), false);
                if (random.nextInt(4) == 0) {
                    this.fillWithOutline(world, bounds, 0, 2, o, 0, 2, o, Blocks.PLANKS.defaultState(), Blocks.AIR.defaultState(), false);
                    this.fillWithOutline(world, bounds, 2, 2, o, 2, 2, o, Blocks.PLANKS.defaultState(), Blocks.AIR.defaultState(), false);
                } else {
                    this.fillWithOutline(world, bounds, 0, 2, o, 2, 2, o, Blocks.PLANKS.defaultState(), Blocks.AIR.defaultState(), false);
                }

                this.setBlockStateWithThreshold(world, bounds, random, 0.1F, 0, 2, o - 1, Blocks.WEB.defaultState());
                this.setBlockStateWithThreshold(world, bounds, random, 0.1F, 2, 2, o - 1, Blocks.WEB.defaultState());
                this.setBlockStateWithThreshold(world, bounds, random, 0.1F, 0, 2, o + 1, Blocks.WEB.defaultState());
                this.setBlockStateWithThreshold(world, bounds, random, 0.1F, 2, 2, o + 1, Blocks.WEB.defaultState());
                this.setBlockStateWithThreshold(world, bounds, random, 0.05F, 0, 2, o - 2, Blocks.WEB.defaultState());
                this.setBlockStateWithThreshold(world, bounds, random, 0.05F, 2, 2, o - 2, Blocks.WEB.defaultState());
                this.setBlockStateWithThreshold(world, bounds, random, 0.05F, 0, 2, o + 2, Blocks.WEB.defaultState());
                this.setBlockStateWithThreshold(world, bounds, random, 0.05F, 2, 2, o + 2, Blocks.WEB.defaultState());
                this.setBlockStateWithThreshold(world, bounds, random, 0.05F, 1, 2, o - 1, Blocks.TORCH.getStateFromMetadata(Direction.UP.getId()));
                this.setBlockStateWithThreshold(world, bounds, random, 0.05F, 1, 2, o + 1, Blocks.TORCH.getStateFromMetadata(Direction.UP.getId()));
                if (random.nextInt(100) == 0) {
                    this.placeChestWithLoot(
                        world,
                        bounds,
                        random,
                        2,
                        0,
                        o - 1,
                        LootEntry.addAll(MineshaftPieces.LOOT_ENTRIES, Items.ENCHANTED_BOOK.createLoot(random)),
                        3 + random.nextInt(4)
                    );
                }

                if (random.nextInt(100) == 0) {
                    this.placeChestWithLoot(
                        world,
                        bounds,
                        random,
                        0,
                        0,
                        o + 1,
                        LootEntry.addAll(MineshaftPieces.LOOT_ENTRIES, Items.ENCHANTED_BOOK.createLoot(random)),
                        3 + random.nextInt(4)
                    );
                }

                if (this.hasCobwebs && !this.hasSpiderSpawner) {
                    int p = this.transformY(0);
                    int q = o - 1 + random.nextInt(3);
                    int r = this.transformX(1, q);
                    q = this.transformZ(1, q);
                    BlockPos blockPos = new BlockPos(r, p, q);
                    if (bounds.contains(blockPos)) {
                        this.hasSpiderSpawner = true;
                        world.setBlockState(blockPos, Blocks.MOB_SPAWNER.defaultState(), SetBlockFlags.NOTIFY_LISTENERS);
                        BlockEntity blockEntity = world.getBlockEntity(blockPos);
                        if (blockEntity instanceof MobSpawnerBlockEntity) {
                            ((MobSpawnerBlockEntity)blockEntity).getSpawner().setType("CaveSpider");
                        }
                    }
                }
            }

            for (int s = 0; s <= 2; s++) {
                for (int t = 0; t <= m; t++) {
                    int u = -1;
                    BlockState blockState = this.getBlockState(world, s, u, t, bounds);
                    if (blockState.getBlock().getMaterial() == Material.AIR) {
                        int v = -1;
                        this.setBlockState(world, Blocks.PLANKS.defaultState(), s, v, t, bounds);
                    }
                }
            }

            if (this.hasRails) {
                for (int w = 0; w <= m; w++) {
                    BlockState blockState2 = this.getBlockState(world, 1, -1, w, bounds);
                    if (blockState2.getBlock().getMaterial() != Material.AIR && blockState2.getBlock().isOpaque()) {
                        this.setBlockStateWithThreshold(
                            world, bounds, random, 0.7F, 1, 0, w, Blocks.RAIL.getStateFromMetadata(this.postProcessBlockMetadata(Blocks.RAIL, 0))
                        );
                    }
                }
            }

            return true;
        }
    }

    public static class Crossing extends StructurePiece {
        private Direction direction;
        private boolean hasTwoFloors;

        public Crossing() {
        }

        @Override
        protected void writeNbt(NbtCompound nbt) {
            nbt.putBoolean("tf", this.hasTwoFloors);
            nbt.putInt("D", this.direction.getIdHorizontal());
        }

        @Override
        protected void readNbt(NbtCompound nbt) {
            this.hasTwoFloors = nbt.getBoolean("tf");
            this.direction = Direction.byIdHorizontal(nbt.getInt("D"));
        }

        public Crossing(int generationDepth, Random random, StructureBox bounds, Direction direction) {
            super(generationDepth);
            this.direction = direction;
            this.bounds = bounds;
            this.hasTwoFloors = bounds.getSpanY() > 3;
        }

        public static StructureBox findSize(List<StructurePiece> pieces, Random random, int x, int y, int z, Direction facing) {
            StructureBox structureBox = new StructureBox(x, y, z, x, y + 2, z);
            if (random.nextInt(4) == 0) {
                structureBox.maxY += 4;
            }

            switch (facing) {
                case NORTH:
                    structureBox.minX = x - 1;
                    structureBox.maxX = x + 3;
                    structureBox.minZ = z - 4;
                    break;
                case SOUTH:
                    structureBox.minX = x - 1;
                    structureBox.maxX = x + 3;
                    structureBox.maxZ = z + 4;
                    break;
                case WEST:
                    structureBox.minX = x - 4;
                    structureBox.minZ = z - 1;
                    structureBox.maxZ = z + 3;
                    break;
                case EAST:
                    structureBox.maxX = x + 4;
                    structureBox.minZ = z - 1;
                    structureBox.maxZ = z + 3;
            }

            return StructurePiece.getIntersectingPiece(pieces, structureBox) != null ? null : structureBox;
        }

        @Override
        public void addChildren(StructurePiece start, List<StructurePiece> pieces, Random random) {
            int i = this.getGenerationDepth();
            switch (this.direction) {
                case NORTH:
                    MineshaftPieces.generateNextPiece(start, pieces, random, this.bounds.minX + 1, this.bounds.minY, this.bounds.minZ - 1, Direction.NORTH, i);
                    MineshaftPieces.generateNextPiece(start, pieces, random, this.bounds.minX - 1, this.bounds.minY, this.bounds.minZ + 1, Direction.WEST, i);
                    MineshaftPieces.generateNextPiece(start, pieces, random, this.bounds.maxX + 1, this.bounds.minY, this.bounds.minZ + 1, Direction.EAST, i);
                    break;
                case SOUTH:
                    MineshaftPieces.generateNextPiece(start, pieces, random, this.bounds.minX + 1, this.bounds.minY, this.bounds.maxZ + 1, Direction.SOUTH, i);
                    MineshaftPieces.generateNextPiece(start, pieces, random, this.bounds.minX - 1, this.bounds.minY, this.bounds.minZ + 1, Direction.WEST, i);
                    MineshaftPieces.generateNextPiece(start, pieces, random, this.bounds.maxX + 1, this.bounds.minY, this.bounds.minZ + 1, Direction.EAST, i);
                    break;
                case WEST:
                    MineshaftPieces.generateNextPiece(start, pieces, random, this.bounds.minX + 1, this.bounds.minY, this.bounds.minZ - 1, Direction.NORTH, i);
                    MineshaftPieces.generateNextPiece(start, pieces, random, this.bounds.minX + 1, this.bounds.minY, this.bounds.maxZ + 1, Direction.SOUTH, i);
                    MineshaftPieces.generateNextPiece(start, pieces, random, this.bounds.minX - 1, this.bounds.minY, this.bounds.minZ + 1, Direction.WEST, i);
                    break;
                case EAST:
                    MineshaftPieces.generateNextPiece(start, pieces, random, this.bounds.minX + 1, this.bounds.minY, this.bounds.minZ - 1, Direction.NORTH, i);
                    MineshaftPieces.generateNextPiece(start, pieces, random, this.bounds.minX + 1, this.bounds.minY, this.bounds.maxZ + 1, Direction.SOUTH, i);
                    MineshaftPieces.generateNextPiece(start, pieces, random, this.bounds.maxX + 1, this.bounds.minY, this.bounds.minZ + 1, Direction.EAST, i);
            }

            if (this.hasTwoFloors) {
                if (random.nextBoolean()) {
                    MineshaftPieces.generateNextPiece(
                        start, pieces, random, this.bounds.minX + 1, this.bounds.minY + 3 + 1, this.bounds.minZ - 1, Direction.NORTH, i
                    );
                }

                if (random.nextBoolean()) {
                    MineshaftPieces.generateNextPiece(
                        start, pieces, random, this.bounds.minX - 1, this.bounds.minY + 3 + 1, this.bounds.minZ + 1, Direction.WEST, i
                    );
                }

                if (random.nextBoolean()) {
                    MineshaftPieces.generateNextPiece(
                        start, pieces, random, this.bounds.maxX + 1, this.bounds.minY + 3 + 1, this.bounds.minZ + 1, Direction.EAST, i
                    );
                }

                if (random.nextBoolean()) {
                    MineshaftPieces.generateNextPiece(
                        start, pieces, random, this.bounds.minX + 1, this.bounds.minY + 3 + 1, this.bounds.maxZ + 1, Direction.SOUTH, i
                    );
                }
            }
        }

        @Override
        public boolean postProcess(World world, Random random, StructureBox bounds) {
            if (this.bordersOnLiquids(world, bounds)) {
                return false;
            }

            if (this.hasTwoFloors) {
                this.fillWithOutline(
                    world,
                    bounds,
                    this.bounds.minX + 1,
                    this.bounds.minY,
                    this.bounds.minZ,
                    this.bounds.maxX - 1,
                    this.bounds.minY + 3 - 1,
                    this.bounds.maxZ,
                    Blocks.AIR.defaultState(),
                    Blocks.AIR.defaultState(),
                    false
                );
                this.fillWithOutline(
                    world,
                    bounds,
                    this.bounds.minX,
                    this.bounds.minY,
                    this.bounds.minZ + 1,
                    this.bounds.maxX,
                    this.bounds.minY + 3 - 1,
                    this.bounds.maxZ - 1,
                    Blocks.AIR.defaultState(),
                    Blocks.AIR.defaultState(),
                    false
                );
                this.fillWithOutline(
                    world,
                    bounds,
                    this.bounds.minX + 1,
                    this.bounds.maxY - 2,
                    this.bounds.minZ,
                    this.bounds.maxX - 1,
                    this.bounds.maxY,
                    this.bounds.maxZ,
                    Blocks.AIR.defaultState(),
                    Blocks.AIR.defaultState(),
                    false
                );
                this.fillWithOutline(
                    world,
                    bounds,
                    this.bounds.minX,
                    this.bounds.maxY - 2,
                    this.bounds.minZ + 1,
                    this.bounds.maxX,
                    this.bounds.maxY,
                    this.bounds.maxZ - 1,
                    Blocks.AIR.defaultState(),
                    Blocks.AIR.defaultState(),
                    false
                );
                this.fillWithOutline(
                    world,
                    bounds,
                    this.bounds.minX + 1,
                    this.bounds.minY + 3,
                    this.bounds.minZ + 1,
                    this.bounds.maxX - 1,
                    this.bounds.minY + 3,
                    this.bounds.maxZ - 1,
                    Blocks.AIR.defaultState(),
                    Blocks.AIR.defaultState(),
                    false
                );
            } else {
                this.fillWithOutline(
                    world,
                    bounds,
                    this.bounds.minX + 1,
                    this.bounds.minY,
                    this.bounds.minZ,
                    this.bounds.maxX - 1,
                    this.bounds.maxY,
                    this.bounds.maxZ,
                    Blocks.AIR.defaultState(),
                    Blocks.AIR.defaultState(),
                    false
                );
                this.fillWithOutline(
                    world,
                    bounds,
                    this.bounds.minX,
                    this.bounds.minY,
                    this.bounds.minZ + 1,
                    this.bounds.maxX,
                    this.bounds.maxY,
                    this.bounds.maxZ - 1,
                    Blocks.AIR.defaultState(),
                    Blocks.AIR.defaultState(),
                    false
                );
            }

            this.fillWithOutline(
                world,
                bounds,
                this.bounds.minX + 1,
                this.bounds.minY,
                this.bounds.minZ + 1,
                this.bounds.minX + 1,
                this.bounds.maxY,
                this.bounds.minZ + 1,
                Blocks.PLANKS.defaultState(),
                Blocks.AIR.defaultState(),
                false
            );
            this.fillWithOutline(
                world,
                bounds,
                this.bounds.minX + 1,
                this.bounds.minY,
                this.bounds.maxZ - 1,
                this.bounds.minX + 1,
                this.bounds.maxY,
                this.bounds.maxZ - 1,
                Blocks.PLANKS.defaultState(),
                Blocks.AIR.defaultState(),
                false
            );
            this.fillWithOutline(
                world,
                bounds,
                this.bounds.maxX - 1,
                this.bounds.minY,
                this.bounds.minZ + 1,
                this.bounds.maxX - 1,
                this.bounds.maxY,
                this.bounds.minZ + 1,
                Blocks.PLANKS.defaultState(),
                Blocks.AIR.defaultState(),
                false
            );
            this.fillWithOutline(
                world,
                bounds,
                this.bounds.maxX - 1,
                this.bounds.minY,
                this.bounds.maxZ - 1,
                this.bounds.maxX - 1,
                this.bounds.maxY,
                this.bounds.maxZ - 1,
                Blocks.PLANKS.defaultState(),
                Blocks.AIR.defaultState(),
                false
            );

            for (int i = this.bounds.minX; i <= this.bounds.maxX; i++) {
                for (int j = this.bounds.minZ; j <= this.bounds.maxZ; j++) {
                    if (this.getBlockState(world, i, this.bounds.minY - 1, j, bounds).getBlock().getMaterial() == Material.AIR) {
                        this.setBlockState(world, Blocks.PLANKS.defaultState(), i, this.bounds.minY - 1, j, bounds);
                    }
                }
            }

            return true;
        }
    }

    public static class Room extends StructurePiece {
        private List<StructureBox> entrances = Lists.newLinkedList();

        public Room() {
        }

        public Room(int generationDepth, Random random, int x, int z) {
            super(generationDepth);
            this.bounds = new StructureBox(x, 50, z, x + 7 + random.nextInt(6), 54 + random.nextInt(6), z + 7 + random.nextInt(6));
        }

        @Override
        public void addChildren(StructurePiece start, List<StructurePiece> pieces, Random random) {
            int i = this.getGenerationDepth();
            int j = this.bounds.getSpanY() - 3 - 1;
            if (j <= 0) {
                j = 1;
            }

            int k = 0;

            while (k < this.bounds.getSpanX()) {
                k += random.nextInt(this.bounds.getSpanX());
                if (k + 3 > this.bounds.getSpanX()) {
                    break;
                }

                StructurePiece structurePiece = MineshaftPieces.generateNextPiece(
                    start, pieces, random, this.bounds.minX + k, this.bounds.minY + random.nextInt(j) + 1, this.bounds.minZ - 1, Direction.NORTH, i
                );
                if (structurePiece != null) {
                    StructureBox structureBox = structurePiece.getBounds();
                    this.entrances
                        .add(
                            new StructureBox(structureBox.minX, structureBox.minY, this.bounds.minZ, structureBox.maxX, structureBox.maxY, this.bounds.minZ + 1)
                        );
                }

                k += 4;
            }

            k = 0;

            while (k < this.bounds.getSpanX()) {
                k += random.nextInt(this.bounds.getSpanX());
                if (k + 3 > this.bounds.getSpanX()) {
                    break;
                }

                StructurePiece structurePiece2 = MineshaftPieces.generateNextPiece(
                    start, pieces, random, this.bounds.minX + k, this.bounds.minY + random.nextInt(j) + 1, this.bounds.maxZ + 1, Direction.SOUTH, i
                );
                if (structurePiece2 != null) {
                    StructureBox structureBox2 = structurePiece2.getBounds();
                    this.entrances
                        .add(
                            new StructureBox(
                                structureBox2.minX, structureBox2.minY, this.bounds.maxZ - 1, structureBox2.maxX, structureBox2.maxY, this.bounds.maxZ
                            )
                        );
                }

                k += 4;
            }

            k = 0;

            while (k < this.bounds.getSpanZ()) {
                k += random.nextInt(this.bounds.getSpanZ());
                if (k + 3 > this.bounds.getSpanZ()) {
                    break;
                }

                StructurePiece structurePiece3 = MineshaftPieces.generateNextPiece(
                    start, pieces, random, this.bounds.minX - 1, this.bounds.minY + random.nextInt(j) + 1, this.bounds.minZ + k, Direction.WEST, i
                );
                if (structurePiece3 != null) {
                    StructureBox structureBox3 = structurePiece3.getBounds();
                    this.entrances
                        .add(
                            new StructureBox(
                                this.bounds.minX, structureBox3.minY, structureBox3.minZ, this.bounds.minX + 1, structureBox3.maxY, structureBox3.maxZ
                            )
                        );
                }

                k += 4;
            }

            k = 0;

            while (k < this.bounds.getSpanZ()) {
                k += random.nextInt(this.bounds.getSpanZ());
                if (k + 3 > this.bounds.getSpanZ()) {
                    break;
                }

                StructurePiece structurePiece4 = MineshaftPieces.generateNextPiece(
                    start, pieces, random, this.bounds.maxX + 1, this.bounds.minY + random.nextInt(j) + 1, this.bounds.minZ + k, Direction.EAST, i
                );
                if (structurePiece4 != null) {
                    StructureBox structureBox4 = structurePiece4.getBounds();
                    this.entrances
                        .add(
                            new StructureBox(
                                this.bounds.maxX - 1, structureBox4.minY, structureBox4.minZ, this.bounds.maxX, structureBox4.maxY, structureBox4.maxZ
                            )
                        );
                }

                k += 4;
            }
        }

        @Override
        public boolean postProcess(World world, Random random, StructureBox bounds) {
            if (this.bordersOnLiquids(world, bounds)) {
                return false;
            }

            this.fillWithOutline(
                world,
                bounds,
                this.bounds.minX,
                this.bounds.minY,
                this.bounds.minZ,
                this.bounds.maxX,
                this.bounds.minY,
                this.bounds.maxZ,
                Blocks.DIRT.defaultState(),
                Blocks.AIR.defaultState(),
                true
            );
            this.fillWithOutline(
                world,
                bounds,
                this.bounds.minX,
                this.bounds.minY + 1,
                this.bounds.minZ,
                this.bounds.maxX,
                Math.min(this.bounds.minY + 3, this.bounds.maxY),
                this.bounds.maxZ,
                Blocks.AIR.defaultState(),
                Blocks.AIR.defaultState(),
                false
            );

            for (StructureBox structureBox : this.entrances) {
                this.fillWithOutline(
                    world,
                    bounds,
                    structureBox.minX,
                    structureBox.maxY - 2,
                    structureBox.minZ,
                    structureBox.maxX,
                    structureBox.maxY,
                    structureBox.maxZ,
                    Blocks.AIR.defaultState(),
                    Blocks.AIR.defaultState(),
                    false
                );
            }

            this.placeUpperHemisphere(
                world,
                bounds,
                this.bounds.minX,
                this.bounds.minY + 4,
                this.bounds.minZ,
                this.bounds.maxX,
                this.bounds.maxY,
                this.bounds.maxZ,
                Blocks.AIR.defaultState(),
                false
            );
            return true;
        }

        @Override
        public void move(int dx, int dy, int dz) {
            super.move(dx, dy, dz);

            for (StructureBox structureBox : this.entrances) {
                structureBox.move(dx, dy, dz);
            }
        }

        @Override
        protected void writeNbt(NbtCompound nbt) {
            NbtList nbtList = new NbtList();

            for (StructureBox structureBox : this.entrances) {
                nbtList.addElement(structureBox.toNbt());
            }

            nbt.put("Entrances", nbtList);
        }

        @Override
        protected void readNbt(NbtCompound nbt) {
            NbtList nbtList = nbt.getList("Entrances", NbtTypes.INT_ARRAY);

            for (int i = 0; i < nbtList.size(); i++) {
                this.entrances.add(new StructureBox(nbtList.getIntArray(i)));
            }
        }
    }

    public static class Stairs extends StructurePiece {
        public Stairs() {
        }

        public Stairs(int generationDepth, Random random, StructureBox bounds, Direction facing) {
            super(generationDepth);
            this.facing = facing;
            this.bounds = bounds;
        }

        @Override
        protected void writeNbt(NbtCompound nbt) {
        }

        @Override
        protected void readNbt(NbtCompound nbt) {
        }

        public static StructureBox findSize(List<StructurePiece> pieces, Random random, int x, int y, int z, Direction facing) {
            StructureBox structureBox = new StructureBox(x, y - 5, z, x, y + 2, z);
            switch (facing) {
                case NORTH:
                    structureBox.maxX = x + 2;
                    structureBox.minZ = z - 8;
                    break;
                case SOUTH:
                    structureBox.maxX = x + 2;
                    structureBox.maxZ = z + 8;
                    break;
                case WEST:
                    structureBox.minX = x - 8;
                    structureBox.maxZ = z + 2;
                    break;
                case EAST:
                    structureBox.maxX = x + 8;
                    structureBox.maxZ = z + 2;
            }

            return StructurePiece.getIntersectingPiece(pieces, structureBox) != null ? null : structureBox;
        }

        @Override
        public void addChildren(StructurePiece start, List<StructurePiece> pieces, Random random) {
            int i = this.getGenerationDepth();
            if (this.facing != null) {
                switch (this.facing) {
                    case NORTH:
                        MineshaftPieces.generateNextPiece(start, pieces, random, this.bounds.minX, this.bounds.minY, this.bounds.minZ - 1, Direction.NORTH, i);
                        break;
                    case SOUTH:
                        MineshaftPieces.generateNextPiece(start, pieces, random, this.bounds.minX, this.bounds.minY, this.bounds.maxZ + 1, Direction.SOUTH, i);
                        break;
                    case WEST:
                        MineshaftPieces.generateNextPiece(start, pieces, random, this.bounds.minX - 1, this.bounds.minY, this.bounds.minZ, Direction.WEST, i);
                        break;
                    case EAST:
                        MineshaftPieces.generateNextPiece(start, pieces, random, this.bounds.maxX + 1, this.bounds.minY, this.bounds.minZ, Direction.EAST, i);
                }
            }
        }

        @Override
        public boolean postProcess(World world, Random random, StructureBox bounds) {
            if (this.bordersOnLiquids(world, bounds)) {
                return false;
            }

            this.fillWithOutline(world, bounds, 0, 5, 0, 2, 7, 1, Blocks.AIR.defaultState(), Blocks.AIR.defaultState(), false);
            this.fillWithOutline(world, bounds, 0, 0, 7, 2, 2, 8, Blocks.AIR.defaultState(), Blocks.AIR.defaultState(), false);

            for (int i = 0; i < 5; i++) {
                this.fillWithOutline(
                    world, bounds, 0, 5 - i - (i < 4 ? 1 : 0), 2 + i, 2, 7 - i, 2 + i, Blocks.AIR.defaultState(), Blocks.AIR.defaultState(), false
                );
            }

            return true;
        }
    }
}
