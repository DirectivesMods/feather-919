package net.minecraft.world.gen.feature;

import java.util.List;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.block.material.Material;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.gen.structure.LootEntry;
import net.ornithemc.feather.constants.SetBlockFlags;

public class BonusChestFeature extends Feature {
    private final List<LootEntry> lootEntries;
    private final int amountOfLoot;

    public BonusChestFeature(List<LootEntry> lootEntries, int amountOfLoot) {
        this.lootEntries = lootEntries;
        this.amountOfLoot = amountOfLoot;
    }

    @Override
    public boolean place(World world, Random random, BlockPos pos) {
        Block block;
        while (((block = world.getBlockState(pos).getBlock()).getMaterial() == Material.AIR || block.getMaterial() == Material.LEAVES) && pos.getY() > 1) {
            pos = pos.down();
        }

        if (pos.getY() < 1) {
            return false;
        }

        pos = pos.up();

        for (int i = 0; i < 4; i++) {
            BlockPos blockPos = pos.add(random.nextInt(4) - random.nextInt(4), random.nextInt(3) - random.nextInt(3), random.nextInt(4) - random.nextInt(4));
            if (world.isAir(blockPos) && World.hasSolidTop(world, blockPos.down())) {
                world.setBlockState(blockPos, Blocks.CHEST.defaultState(), SetBlockFlags.NOTIFY_LISTENERS);
                BlockEntity blockEntity = world.getBlockEntity(blockPos);
                if (blockEntity instanceof ChestBlockEntity) {
                    LootEntry.addLoot(random, this.lootEntries, (ChestBlockEntity)blockEntity, this.amountOfLoot);
                }

                BlockPos blockPos2 = blockPos.east();
                BlockPos blockPos3 = blockPos.west();
                BlockPos blockPos4 = blockPos.north();
                BlockPos blockPos5 = blockPos.south();
                if (world.isAir(blockPos3) && World.hasSolidTop(world, blockPos3.down())) {
                    world.setBlockState(blockPos3, Blocks.TORCH.defaultState(), SetBlockFlags.NOTIFY_LISTENERS);
                }

                if (world.isAir(blockPos2) && World.hasSolidTop(world, blockPos2.down())) {
                    world.setBlockState(blockPos2, Blocks.TORCH.defaultState(), SetBlockFlags.NOTIFY_LISTENERS);
                }

                if (world.isAir(blockPos4) && World.hasSolidTop(world, blockPos4.down())) {
                    world.setBlockState(blockPos4, Blocks.TORCH.defaultState(), SetBlockFlags.NOTIFY_LISTENERS);
                }

                if (world.isAir(blockPos5) && World.hasSolidTop(world, blockPos5.down())) {
                    world.setBlockState(blockPos5, Blocks.TORCH.defaultState(), SetBlockFlags.NOTIFY_LISTENERS);
                }

                return true;
            }
        }

        return false;
    }
}
