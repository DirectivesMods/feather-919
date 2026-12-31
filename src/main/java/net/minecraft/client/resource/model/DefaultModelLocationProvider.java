package net.minecraft.client.resource.model;

import net.minecraft.block.Block;
import net.minecraft.block.state.BlockState;

public class DefaultModelLocationProvider extends SimpleModelLocationProvider {
    @Override
    protected ModelIdentifier getModelLocation(BlockState state) {
        return new ModelIdentifier(Block.REGISTRY.getKey(state.getBlock()), this.propertiesAsString(state.values()));
    }
}
