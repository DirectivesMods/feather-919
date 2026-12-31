package net.minecraft.world.gen.feature;

import com.google.common.collect.Lists;
import java.util.List;
import java.util.Random;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.block.entity.MobSpawnerBlockEntity;
import net.minecraft.block.material.Material;
import net.minecraft.item.Items;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import net.minecraft.world.gen.structure.LootEntry;
import net.ornithemc.feather.constants.SetBlockFlags;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class DungeonFeature extends Feature {
    private static final Logger LOGGER = LogManager.getLogger();
    private static final String[] TYPES = new String[]{"Skeleton", "Zombie", "Zombie", "Spider"};
    private static final List<LootEntry> LOOT_ENTRIES = Lists.newArrayList(
        new LootEntry(Items.SADDLE, 0, 1, 1, 10),
        new LootEntry(Items.IRON_INGOT, 0, 1, 4, 10),
        new LootEntry(Items.BREAD, 0, 1, 1, 10),
        new LootEntry(Items.WHEAT, 0, 1, 4, 10),
        new LootEntry(Items.GUNPOWDER, 0, 1, 4, 10),
        new LootEntry(Items.STRING, 0, 1, 4, 10),
        new LootEntry(Items.BUCKET, 0, 1, 1, 10),
        new LootEntry(Items.GOLDEN_APPLE, 0, 1, 1, 1),
        new LootEntry(Items.REDSTONE, 0, 1, 4, 10),
        new LootEntry(Items.RECORD_13, 0, 1, 1, 4),
        new LootEntry(Items.RECORD_CAT, 0, 1, 1, 4),
        new LootEntry(Items.NAME_TAG, 0, 1, 1, 10),
        new LootEntry(Items.GOLDEN_HORSE_ARMOR, 0, 1, 1, 2),
        new LootEntry(Items.IRON_HORSE_ARMOR, 0, 1, 1, 5),
        new LootEntry(Items.DIAMOND_HORSE_ARMOR, 0, 1, 1, 1)
    );

    @Override
    public boolean place(World world, Random random, BlockPos pos) {
        int i = 3;
        int j = random.nextInt(2) + 2;
        int k = -j - 1;
        int l = j + 1;
        int m = -1;
        int n = 4;
        int o = random.nextInt(2) + 2;
        int p = -o - 1;
        int q = o + 1;
        int r = 0;

        for (int s = k; s <= l; s++) {
            for (int t = -1; t <= 4; t++) {
                for (int u = p; u <= q; u++) {
                    BlockPos blockPos = pos.add(s, t, u);
                    Material material = world.getBlockState(blockPos).getBlock().getMaterial();
                    boolean bl = material.isSolid();
                    if (t == -1 && !bl) {
                        return false;
                    }

                    if (t == 4 && !bl) {
                        return false;
                    }

                    if ((s == k || s == l || u == p || u == q) && t == 0 && world.isAir(blockPos) && world.isAir(blockPos.up())) {
                        r++;
                    }
                }
            }
        }

        if (r >= 1 && r <= 5) {
            for (int v = k; v <= l; v++) {
                for (int w = 3; w >= -1; w--) {
                    for (int x = p; x <= q; x++) {
                        BlockPos blockPos2 = pos.add(v, w, x);
                        if (v != k && w != -1 && x != p && v != l && w != 4 && x != q) {
                            if (world.getBlockState(blockPos2).getBlock() != Blocks.CHEST) {
                                world.removeBlock(blockPos2);
                            }
                        } else if (blockPos2.getY() >= 0 && !world.getBlockState(blockPos2.down()).getBlock().getMaterial().isSolid()) {
                            world.removeBlock(blockPos2);
                        } else if (world.getBlockState(blockPos2).getBlock().getMaterial().isSolid()
                            && world.getBlockState(blockPos2).getBlock() != Blocks.CHEST) {
                            if (w == -1 && random.nextInt(4) != 0) {
                                world.setBlockState(blockPos2, Blocks.MOSSY_COBBLESTONE.defaultState(), SetBlockFlags.NOTIFY_LISTENERS);
                            } else {
                                world.setBlockState(blockPos2, Blocks.COBBLESTONE.defaultState(), SetBlockFlags.NOTIFY_LISTENERS);
                            }
                        }
                    }
                }
            }

            for (int y = 0; y < 2; y++) {
                for (int z = 0; z < 3; z++) {
                    int aa = pos.getX() + random.nextInt(j * 2 + 1) - j;
                    int ab = pos.getY();
                    int ac = pos.getZ() + random.nextInt(o * 2 + 1) - o;
                    BlockPos blockPos3 = new BlockPos(aa, ab, ac);
                    if (world.isAir(blockPos3)) {
                        int ad = 0;

                        for (Direction direction : Direction.Plane.HORIZONTAL) {
                            if (world.getBlockState(blockPos3.offset(direction)).getBlock().getMaterial().isSolid()) {
                                ad++;
                            }
                        }

                        if (ad == 1) {
                            world.setBlockState(
                                blockPos3, Blocks.CHEST.updateFacing(world, blockPos3, Blocks.CHEST.defaultState()), SetBlockFlags.NOTIFY_LISTENERS
                            );
                            List<LootEntry> list = LootEntry.addAll(LOOT_ENTRIES, Items.ENCHANTED_BOOK.createLoot(random));
                            BlockEntity blockEntity = world.getBlockEntity(blockPos3);
                            if (blockEntity instanceof ChestBlockEntity) {
                                LootEntry.addLoot(random, list, (ChestBlockEntity)blockEntity, 8);
                            }
                            break;
                        }
                    }
                }
            }

            world.setBlockState(pos, Blocks.MOB_SPAWNER.defaultState(), SetBlockFlags.NOTIFY_LISTENERS);
            BlockEntity blockEntity2 = world.getBlockEntity(pos);
            if (blockEntity2 instanceof MobSpawnerBlockEntity) {
                ((MobSpawnerBlockEntity)blockEntity2).getSpawner().setType(this.pickDungeonType(random));
            } else {
                LOGGER.error("Failed to fetch mob spawner entity at (" + pos.getX() + ", " + pos.getY() + ", " + pos.getZ() + ")");
            }

            return true;
        } else {
            return false;
        }
    }

    private String pickDungeonType(Random random) {
        return TYPES[random.nextInt(TYPES.length)];
    }
}
