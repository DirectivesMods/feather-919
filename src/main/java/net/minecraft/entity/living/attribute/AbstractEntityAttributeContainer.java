package net.minecraft.entity.living.attribute;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Maps;
import com.google.common.collect.Multimap;
import java.util.Collection;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.util.LowercaseMap;

public abstract class AbstractEntityAttributeContainer {
    protected final Map<EntityAttribute, EntityAttributeInstance> byType = Maps.newHashMap();
    protected final Map<String, EntityAttributeInstance> byName = new LowercaseMap<>();
    protected final Multimap<EntityAttribute, EntityAttribute> byParent = HashMultimap.create();

    public EntityAttributeInstance get(EntityAttribute attribute) {
        return this.byType.get(attribute);
    }

    public EntityAttributeInstance get(String name) {
        return this.byName.get(name);
    }

    public EntityAttributeInstance register(EntityAttribute attribute) {
        if (this.byName.containsKey(attribute.getName())) {
            throw new IllegalArgumentException("Attribute is already registered!");
        }

        EntityAttributeInstance entityAttributeInstance = this.newInstance(attribute);
        this.byName.put(attribute.getName(), entityAttributeInstance);
        this.byType.put(attribute, entityAttributeInstance);

        for (EntityAttribute entityAttribute = attribute.getParent(); entityAttribute != null; entityAttribute = entityAttribute.getParent()) {
            this.byParent.put(entityAttribute, attribute);
        }

        return entityAttributeInstance;
    }

    protected abstract EntityAttributeInstance newInstance(EntityAttribute attribute);

    public Collection<EntityAttributeInstance> getAll() {
        return this.byName.values();
    }

    public void track(EntityAttributeInstance instance) {
    }

    public void removeModifiers(Multimap<String, AttributeModifier> modifiers) {
        for (Entry<String, AttributeModifier> entry : modifiers.entries()) {
            EntityAttributeInstance entityAttributeInstance = this.get(entry.getKey());
            if (entityAttributeInstance != null) {
                entityAttributeInstance.removeModifier(entry.getValue());
            }
        }
    }

    public void addModifiers(Multimap<String, AttributeModifier> modifiers) {
        for (Entry<String, AttributeModifier> entry : modifiers.entries()) {
            EntityAttributeInstance entityAttributeInstance = this.get(entry.getKey());
            if (entityAttributeInstance != null) {
                entityAttributeInstance.removeModifier(entry.getValue());
                entityAttributeInstance.addModifier(entry.getValue());
            }
        }
    }
}
