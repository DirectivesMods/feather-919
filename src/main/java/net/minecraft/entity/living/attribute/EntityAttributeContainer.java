package net.minecraft.entity.living.attribute;

import com.google.common.collect.Sets;
import java.util.Collection;
import java.util.Map;
import java.util.Set;
import net.minecraft.util.LowercaseMap;

public class EntityAttributeContainer extends AbstractEntityAttributeContainer {
    private final Set<EntityAttributeInstance> tracked = Sets.newHashSet();
    protected final Map<String, EntityAttributeInstance> byDisplayName = new LowercaseMap<>();

    public ModifiableEntityAttributeInstance get(EntityAttribute attribute) {
        return (ModifiableEntityAttributeInstance)super.get(attribute);
    }

    public ModifiableEntityAttributeInstance get(String name) {
        EntityAttributeInstance entityAttributeInstance = super.get(name);
        if (entityAttributeInstance == null) {
            entityAttributeInstance = this.byDisplayName.get(name);
        }

        return (ModifiableEntityAttributeInstance)entityAttributeInstance;
    }

    @Override
    public EntityAttributeInstance register(EntityAttribute attribute) {
        EntityAttributeInstance entityAttributeInstance = super.register(attribute);
        if (attribute instanceof RangedEntityAttribute && ((RangedEntityAttribute)attribute).getDisplayName() != null) {
            this.byDisplayName.put(((RangedEntityAttribute)attribute).getDisplayName(), entityAttributeInstance);
        }

        return entityAttributeInstance;
    }

    @Override
    protected EntityAttributeInstance newInstance(EntityAttribute attribute) {
        return new ModifiableEntityAttributeInstance(this, attribute);
    }

    @Override
    public void track(EntityAttributeInstance instance) {
        if (instance.getAttribute().isTrackable()) {
            this.tracked.add(instance);
        }

        for (EntityAttribute entityAttribute : this.byParent.get(instance.getAttribute())) {
            ModifiableEntityAttributeInstance modifiableEntityAttributeInstance = this.get(entityAttribute);
            if (modifiableEntityAttributeInstance != null) {
                modifiableEntityAttributeInstance.markDirty();
            }
        }
    }

    public Set<EntityAttributeInstance> getTracked() {
        return this.tracked;
    }

    public Collection<EntityAttributeInstance> getTrackable() {
        Set<EntityAttributeInstance> set = Sets.newHashSet();

        for (EntityAttributeInstance entityAttributeInstance : this.getAll()) {
            if (entityAttributeInstance.getAttribute().isTrackable()) {
                set.add(entityAttributeInstance);
            }
        }

        return set;
    }
}
