package net.minecraft.inventory;

import net.minecraft.nbt.NbtCompound;
import net.ornithemc.feather.constants.NbtTypes;

public class InventoryLock {
    public static final InventoryLock NONE = new InventoryLock("");
    private final String key;

    public InventoryLock(String key) {
        this.key = key;
    }

    public boolean isEmpty() {
        return this.key == null || this.key.isEmpty();
    }

    public String getKey() {
        return this.key;
    }

    public void writeNbt(NbtCompound nbt) {
        nbt.putString("Lock", this.key);
    }

    public static InventoryLock fromNbt(NbtCompound nbt) {
        if (nbt.contains("Lock", NbtTypes.STRING)) {
            String string = nbt.getString("Lock");
            return new InventoryLock(string);
        } else {
            return NONE;
        }
    }
}
