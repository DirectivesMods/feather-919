package net.minecraft.client.resource.model;

import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import net.minecraft.block.Block;
import net.minecraft.block.state.BlockState;
import net.minecraft.block.state.property.Property;

public class VariantModelLocationProvider extends SimpleModelLocationProvider {
    private final Property<?> property;
    private final String suffix;
    private final List<Property<?>> unusedProperties;

    private VariantModelLocationProvider(Property<?> property, String suffix, List<Property<?>> unusedProperties) {
        this.property = property;
        this.suffix = suffix;
        this.unusedProperties = unusedProperties;
    }

    @Override
    protected ModelIdentifier getModelLocation(BlockState state) {
        Map<Property, Comparable> map = Maps.newLinkedHashMap(state.values());
        String string;
        if (this.property == null) {
            string = Block.REGISTRY.getKey(state.getBlock()).toString();
        } else {
            string = ((Property)this.property).getName(map.remove(this.property));
        }

        if (this.suffix != null) {
            string = string + this.suffix;
        }

        for (Property<?> property : this.unusedProperties) {
            map.remove(property);
        }

        return new ModelIdentifier(string, this.propertiesAsString(map));
    }

    public static class Builder {
        private Property<?> property;
        private String suffix;
        private final List<Property<?>> unusedProperties = Lists.newArrayList();

        public VariantModelLocationProvider.Builder setProperty(Property<?> property) {
            this.property = property;
            return this;
        }

        public VariantModelLocationProvider.Builder setSuffix(String suffix) {
            this.suffix = suffix;
            return this;
        }

        public VariantModelLocationProvider.Builder setUnusedProperties(Property<?>... properties) {
            Collections.addAll(this.unusedProperties, properties);
            return this;
        }

        public VariantModelLocationProvider build() {
            return new VariantModelLocationProvider(this.property, this.suffix, this.unusedProperties);
        }
    }
}
