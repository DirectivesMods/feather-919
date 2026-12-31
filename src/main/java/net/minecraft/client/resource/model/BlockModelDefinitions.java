package net.minecraft.client.resource.model;

import com.google.common.base.Objects;
import com.google.common.collect.Maps;
import com.google.common.collect.Sets;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import net.minecraft.block.Block;
import net.minecraft.block.state.BlockState;

public class BlockModelDefinitions {
    private Map<Block, BlockModelLocationProvider> modelProviders = Maps.newIdentityHashMap();
    private Set<Block> invisibleBlocks = Sets.newIdentityHashSet();

    public void registerModelProvider(Block block, BlockModelLocationProvider modelProvider) {
        this.modelProviders.put(block, modelProvider);
    }

    public void registerInvisible(Block... blocks) {
        Collections.addAll(this.invisibleBlocks, blocks);
    }

    public Map<BlockState, ModelIdentifier> getModelLocations() {
        Map<BlockState, ModelIdentifier> map = Maps.newIdentityHashMap();

        for (Block block : Block.REGISTRY) {
            if (!this.invisibleBlocks.contains(block)) {
                map.putAll(Objects.firstNonNull(this.modelProviders.get(block), new DefaultModelLocationProvider()).getModelLocations(block));
            }
        }

        return map;
    }
}
