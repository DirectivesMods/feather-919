package net.minecraft.client.resource.model;

import com.google.common.collect.Maps;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.block.Block;
import net.minecraft.block.state.BlockState;
import net.minecraft.block.state.property.Property;

public abstract class SimpleModelLocationProvider implements BlockModelLocationProvider {
    protected Map<BlockState, ModelIdentifier> modelLocations = Maps.newLinkedHashMap();

    public String propertiesAsString(Map<Property, Comparable> properties) {
        StringBuilder stringBuilder = new StringBuilder();

        for (Entry<Property, Comparable> entry : properties.entrySet()) {
            if (stringBuilder.length() != 0) {
                stringBuilder.append(",");
            }

            Property property = entry.getKey();
            Comparable comparable = entry.getValue();
            stringBuilder.append(property.getName());
            stringBuilder.append("=");
            stringBuilder.append(property.getName(comparable));
        }

        if (stringBuilder.length() == 0) {
            stringBuilder.append("normal");
        }

        return stringBuilder.toString();
    }

    @Override
    public Map<BlockState, ModelIdentifier> getModelLocations(Block block) {
        for (BlockState blockState : block.stateDefinition().all()) {
            this.modelLocations.put(blockState, this.getModelLocation(blockState));
        }

        return this.modelLocations;
    }

    protected abstract ModelIdentifier getModelLocation(BlockState state);
}
