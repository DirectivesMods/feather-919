package net.minecraft.entity.living.attribute;

import java.util.Collection;
import java.util.UUID;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.ornithemc.feather.constants.NbtTypes;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class EntityAttributes {
    private static final Logger LOGGER = LogManager.getLogger();
    public static final EntityAttribute MAX_HEALTH = new RangedEntityAttribute(null, "generic.maxHealth", 20.0, 0.0, 1024.0)
        .setDisplayName("Max Health")
        .setTrackable(true);
    public static final EntityAttribute FOLLOW_RANGE = new RangedEntityAttribute(null, "generic.followRange", 32.0, 0.0, 2048.0).setDisplayName("Follow Range");
    public static final EntityAttribute KNOCKBACK_RESISTANCE = new RangedEntityAttribute(null, "generic.knockbackResistance", 0.0, 0.0, 1.0)
        .setDisplayName("Knockback Resistance");
    public static final EntityAttribute MOVEMENT_SPEED = new RangedEntityAttribute(null, "generic.movementSpeed", 0.7F, 0.0, 1024.0)
        .setDisplayName("Movement Speed")
        .setTrackable(true);
    public static final EntityAttribute ATTACK_DAMAGE = new RangedEntityAttribute(null, "generic.attackDamage", 2.0, 0.0, 2048.0);

    public static NbtList toNbt(AbstractEntityAttributeContainer container) {
        NbtList nbtList = new NbtList();

        for (EntityAttributeInstance entityAttributeInstance : container.getAll()) {
            nbtList.addElement(toNbt(entityAttributeInstance));
        }

        return nbtList;
    }

    private static NbtCompound toNbt(EntityAttributeInstance instance) {
        NbtCompound nbtCompound = new NbtCompound();
        EntityAttribute entityAttribute = instance.getAttribute();
        nbtCompound.putString("Name", entityAttribute.getName());
        nbtCompound.putDouble("Base", instance.getBase());
        Collection<AttributeModifier> collection = instance.getModifiers();
        if (collection != null && !collection.isEmpty()) {
            NbtList nbtList = new NbtList();

            for (AttributeModifier attributeModifier : collection) {
                if (attributeModifier.isSerialized()) {
                    nbtList.addElement(toNbt(attributeModifier));
                }
            }

            nbtCompound.put("Modifiers", nbtList);
        }

        return nbtCompound;
    }

    private static NbtCompound toNbt(AttributeModifier modifier) {
        NbtCompound nbtCompound = new NbtCompound();
        nbtCompound.putString("Name", modifier.getName());
        nbtCompound.putDouble("Amount", modifier.get());
        nbtCompound.putInt("Operation", modifier.getOperation());
        nbtCompound.putLong("UUIDMost", modifier.getId().getMostSignificantBits());
        nbtCompound.putLong("UUIDLeast", modifier.getId().getLeastSignificantBits());
        return nbtCompound;
    }

    public static void readNbt(AbstractEntityAttributeContainer container, NbtList nbt) {
        for (int i = 0; i < nbt.size(); i++) {
            NbtCompound nbtCompound = nbt.getCompound(i);
            EntityAttributeInstance entityAttributeInstance = container.get(nbtCompound.getString("Name"));
            if (entityAttributeInstance != null) {
                readNbt(entityAttributeInstance, nbtCompound);
            } else {
                LOGGER.warn("Ignoring unknown attribute '" + nbtCompound.getString("Name") + "'");
            }
        }
    }

    private static void readNbt(EntityAttributeInstance instance, NbtCompound nbt) {
        instance.setBase(nbt.getDouble("Base"));
        if (nbt.contains("Modifiers", NbtTypes.LIST)) {
            NbtList nbtList = nbt.getList("Modifiers", NbtTypes.COMPOUND);

            for (int i = 0; i < nbtList.size(); i++) {
                AttributeModifier attributeModifier = fromNbt(nbtList.getCompound(i));
                if (attributeModifier != null) {
                    AttributeModifier attributeModifier2 = instance.getModifier(attributeModifier.getId());
                    if (attributeModifier2 != null) {
                        instance.removeModifier(attributeModifier2);
                    }

                    instance.addModifier(attributeModifier);
                }
            }
        }
    }

    public static AttributeModifier fromNbt(NbtCompound nbt) {
        UUID uUID = new UUID(nbt.getLong("UUIDMost"), nbt.getLong("UUIDLeast"));

        try {
            return new AttributeModifier(uUID, nbt.getString("Name"), nbt.getDouble("Amount"), nbt.getInt("Operation"));
        } catch (Exception exception) {
            LOGGER.warn("Unable to create attribute: " + exception.getMessage());
            return null;
        }
    }
}
