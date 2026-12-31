package net.minecraft.client.resource.model;

import java.util.Map;
import net.minecraft.block.Block;
import net.minecraft.block.state.BlockState;

public interface BlockModelLocationProvider {
    Map<BlockState, ModelIdentifier> getModelLocations(Block block);
}
