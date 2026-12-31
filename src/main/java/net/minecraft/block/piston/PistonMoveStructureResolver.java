package net.minecraft.block.piston;

import com.google.common.collect.Lists;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.PistonBaseBlock;
import net.minecraft.block.material.Material;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

public class PistonMoveStructureResolver {
    private final World world;
    private final BlockPos pistonPos;
    private final BlockPos startPos;
    private final Direction moveDir;
    private final List<BlockPos> toMove = Lists.newArrayList();
    private final List<BlockPos> toBreak = Lists.newArrayList();

    public PistonMoveStructureResolver(World world, BlockPos pistonPos, Direction pistonDir, boolean extend) {
        this.world = world;
        this.pistonPos = pistonPos;
        if (extend) {
            this.moveDir = pistonDir;
            this.startPos = pistonPos.offset(pistonDir);
        } else {
            this.moveDir = pistonDir.getOpposite();
            this.startPos = pistonPos.offset(pistonDir, 2);
        }
    }

    public boolean resolve() {
        this.toMove.clear();
        this.toBreak.clear();
        Block block = this.world.getBlockState(this.startPos).getBlock();
        if (!PistonBaseBlock.canMoveBlock(block, this.world, this.startPos, this.moveDir, false)) {
            if (block.getPistonMoveBehavior() != 1) {
                return false;
            }

            this.toBreak.add(this.startPos);
            return true;
        } else {
            if (!this.addColumn(this.startPos)) {
                return false;
            }

            for (int i = 0; i < this.toMove.size(); i++) {
                BlockPos blockPos = this.toMove.get(i);
                if (this.world.getBlockState(blockPos).getBlock() == Blocks.SLIME && !this.addNeighborColumns(blockPos)) {
                    return false;
                }
            }

            return true;
        }
    }

    private boolean addColumn(BlockPos pos) {
        Block block = this.world.getBlockState(pos).getBlock();
        if (block.getMaterial() == Material.AIR) {
            return true;
        }

        if (!PistonBaseBlock.canMoveBlock(block, this.world, pos, this.moveDir, false)) {
            return true;
        }

        if (pos.equals(this.pistonPos)) {
            return true;
        }

        if (this.toMove.contains(pos)) {
            return true;
        }

        int i = 1;
        if (i + this.toMove.size() > 12) {
            return false;
        }

        while (block == Blocks.SLIME) {
            BlockPos blockPos = pos.offset(this.moveDir.getOpposite(), i);
            block = this.world.getBlockState(blockPos).getBlock();
            if (block.getMaterial() == Material.AIR
                || !PistonBaseBlock.canMoveBlock(block, this.world, blockPos, this.moveDir, false)
                || blockPos.equals(this.pistonPos)) {
                break;
            }

            if (++i + this.toMove.size() > 12) {
                return false;
            }
        }

        int j = 0;

        for (int k = i - 1; k >= 0; k--) {
            this.toMove.add(pos.offset(this.moveDir.getOpposite(), k));
            j++;
        }

        int l = 1;

        while (true) {
            BlockPos blockPos2 = pos.offset(this.moveDir, l);
            int m = this.toMove.indexOf(blockPos2);
            if (m > -1) {
                this.insertColumn(j, m);

                for (int n = 0; n <= m + j; n++) {
                    BlockPos blockPos3 = this.toMove.get(n);
                    if (this.world.getBlockState(blockPos3).getBlock() == Blocks.SLIME && !this.addNeighborColumns(blockPos3)) {
                        return false;
                    }
                }

                return true;
            }

            block = this.world.getBlockState(blockPos2).getBlock();
            if (block.getMaterial() == Material.AIR) {
                return true;
            }

            if (!PistonBaseBlock.canMoveBlock(block, this.world, blockPos2, this.moveDir, true) || blockPos2.equals(this.pistonPos)) {
                return false;
            }

            if (block.getPistonMoveBehavior() == 1) {
                this.toBreak.add(blockPos2);
                return true;
            }

            if (this.toMove.size() >= 12) {
                return false;
            }

            this.toMove.add(blockPos2);
            j++;
            l++;
        }
    }

    private void insertColumn(int length, int index) {
        List<BlockPos> list = Lists.newArrayList();
        List<BlockPos> list2 = Lists.newArrayList();
        List<BlockPos> list3 = Lists.newArrayList();
        list.addAll(this.toMove.subList(0, index));
        list2.addAll(this.toMove.subList(this.toMove.size() - length, this.toMove.size()));
        list3.addAll(this.toMove.subList(index, this.toMove.size() - length));
        this.toMove.clear();
        this.toMove.addAll(list);
        this.toMove.addAll(list2);
        this.toMove.addAll(list3);
    }

    private boolean addNeighborColumns(BlockPos pos) {
        for (Direction direction : Direction.values()) {
            if (direction.getAxis() != this.moveDir.getAxis() && !this.addColumn(pos.offset(direction))) {
                return false;
            }
        }

        return true;
    }

    public List<BlockPos> getToMove() {
        return this.toMove;
    }

    public List<BlockPos> getToBreak() {
        return this.toBreak;
    }
}
