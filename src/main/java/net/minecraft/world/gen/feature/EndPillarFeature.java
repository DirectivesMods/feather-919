package net.minecraft.world.gen.feature;

import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EnderCrystalEntity;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.ornithemc.feather.constants.SetBlockFlags;

public class EndPillarFeature extends Feature {
    private Block block;

    public EndPillarFeature(Block block) {
        this.block = block;
    }

    @Override
    public boolean place(World world, Random random, BlockPos pos) {
        if (world.isAir(pos) && world.getBlockState(pos.down()).getBlock() == this.block) {
            int i = random.nextInt(32) + 6;
            int j = random.nextInt(4) + 1;
            BlockPos.Mutable mutable = new BlockPos.Mutable();

            for (int k = pos.getX() - j; k <= pos.getX() + j; k++) {
                for (int l = pos.getZ() - j; l <= pos.getZ() + j; l++) {
                    int m = k - pos.getX();
                    int n = l - pos.getZ();
                    if (m * m + n * n <= j * j + 1 && world.getBlockState(mutable.set(k, pos.getY() - 1, l)).getBlock() != this.block) {
                        return false;
                    }
                }
            }

            for (int o = pos.getY(); o < pos.getY() + i && o < 256; o++) {
                for (int p = pos.getX() - j; p <= pos.getX() + j; p++) {
                    for (int q = pos.getZ() - j; q <= pos.getZ() + j; q++) {
                        int r = p - pos.getX();
                        int s = q - pos.getZ();
                        if (r * r + s * s <= j * j + 1) {
                            world.setBlockState(new BlockPos(p, o, q), Blocks.OBSIDIAN.defaultState(), SetBlockFlags.NOTIFY_LISTENERS);
                        }
                    }
                }
            }

            Entity entity = new EnderCrystalEntity(world);
            entity.setPositionAndAngles(pos.getX() + 0.5F, pos.getY() + i, pos.getZ() + 0.5F, random.nextFloat() * 360.0F, 0.0F);
            world.addEntity(entity);
            world.setBlockState(pos.up(i), Blocks.BEDROCK.defaultState(), SetBlockFlags.NOTIFY_LISTENERS);
            return true;
        } else {
            return false;
        }
    }
}
