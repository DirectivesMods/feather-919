package net.minecraft.world;

import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.state.BlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.WorldGeneratorType;

public interface WorldView {
    BlockEntity getBlockEntity(BlockPos pos);

    int getLightColor(BlockPos pos, int blockLight);

    BlockState getBlockState(BlockPos pos);

    boolean isAir(BlockPos pos);

    Biome getBiome(BlockPos pos);

    boolean isEmpty();

    int getDirectSignal(BlockPos pos, Direction dir);

    WorldGeneratorType getGeneratorType();
}
