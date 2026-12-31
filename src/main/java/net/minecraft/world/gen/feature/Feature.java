package net.minecraft.world.gen.feature;

import java.util.Random;
import net.minecraft.block.state.BlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.ornithemc.feather.constants.SetBlockFlags;

public abstract class Feature {
    private final boolean notifyNeighbors;

    public Feature() {
        this(false);
    }

    public Feature(boolean notifyNeighbors) {
        this.notifyNeighbors = notifyNeighbors;
    }

    public abstract boolean place(World world, Random random, BlockPos pos);

    public void prepare() {
    }

    protected void setBlockState(World world, BlockPos pos, BlockState state) {
        if (this.notifyNeighbors) {
            world.setBlockState(pos, state, SetBlockFlags.NOTIFY_NEIGHBORS | SetBlockFlags.NOTIFY_LISTENERS);
        } else {
            world.setBlockState(pos, state, SetBlockFlags.NOTIFY_LISTENERS);
        }
    }
}
