package net.minecraft.world.gen.chunk;

import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.state.BlockState;

public class ProtoChunk {
    private final short[] blockStates = new short[65536];
    private final BlockState defaultBlockState = Blocks.AIR.defaultState();

    public BlockState getBlockState(int x, int y, int z) {
        int i = x << 12 | z << 8 | y;
        return this.getBlockState(i);
    }

    public BlockState getBlockState(int index) {
        if (index >= 0 && index < this.blockStates.length) {
            BlockState blockState = Block.STATE_REGISTRY.get(this.blockStates[index]);
            return blockState != null ? blockState : this.defaultBlockState;
        } else {
            throw new IndexOutOfBoundsException("The coordinate is out of range");
        }
    }

    public void setBlockState(int x, int y, int z, BlockState state) {
        int i = x << 12 | z << 8 | y;
        this.setBlockState(i, state);
    }

    public void setBlockState(int index, BlockState state) {
        if (index >= 0 && index < this.blockStates.length) {
            this.blockStates[index] = (short)Block.STATE_REGISTRY.getId(state);
        } else {
            throw new IndexOutOfBoundsException("The coordinate is out of range");
        }
    }
}
