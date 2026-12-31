package net.minecraft.inventory;

import com.google.common.collect.Lists;
import java.util.List;
import net.minecraft.entity.living.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.text.LiteralText;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableText;

public class SimpleInventory implements Inventory {
    private String name;
    private int size;
    private ItemStack[] items;
    private List<InventoryListener> listeners;
    private boolean hasCustomName;

    public SimpleInventory(String name, boolean hasCustomName, int size) {
        this.name = name;
        this.hasCustomName = hasCustomName;
        this.size = size;
        this.items = new ItemStack[size];
    }

    public SimpleInventory(Text name, int size) {
        this(name.buildString(), true, size);
    }

    public void addListener(InventoryListener listener) {
        if (this.listeners == null) {
            this.listeners = Lists.newArrayList();
        }

        this.listeners.add(listener);
    }

    public void removeListener(InventoryListener listener) {
        this.listeners.remove(listener);
    }

    @Override
    public ItemStack getItem(int slot) {
        return slot >= 0 && slot < this.items.length ? this.items[slot] : null;
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        if (this.items[slot] != null) {
            if (this.items[slot].size <= amount) {
                ItemStack itemStack = this.items[slot];
                this.items[slot] = null;
                this.markDirty();
                return itemStack;
            }

            ItemStack itemStack2 = this.items[slot].split(amount);
            if (this.items[slot].size == 0) {
                this.items[slot] = null;
            }

            this.markDirty();
            return itemStack2;
        } else {
            return null;
        }
    }

    public ItemStack addItem(ItemStack item) {
        ItemStack itemStack = item.copy();

        for (int i = 0; i < this.size; i++) {
            ItemStack itemStack2 = this.getItem(i);
            if (itemStack2 == null) {
                this.setItem(i, itemStack);
                this.markDirty();
                return null;
            }

            if (ItemStack.matchesItem(itemStack2, itemStack)) {
                int j = Math.min(this.getMaxStackSize(), itemStack2.getMaxSize());
                int k = Math.min(itemStack.size, j - itemStack2.size);
                if (k > 0) {
                    itemStack2.size += k;
                    itemStack.size -= k;
                    if (itemStack.size <= 0) {
                        this.markDirty();
                        return null;
                    }
                }
            }
        }

        if (itemStack.size != item.size) {
            this.markDirty();
        }

        return itemStack;
    }

    @Override
    public ItemStack removeItemQuietly(int slot) {
        if (this.items[slot] != null) {
            ItemStack itemStack = this.items[slot];
            this.items[slot] = null;
            return itemStack;
        } else {
            return null;
        }
    }

    @Override
    public void setItem(int slot, ItemStack item) {
        this.items[slot] = item;
        if (item != null && item.size > this.getMaxStackSize()) {
            item.size = this.getMaxStackSize();
        }

        this.markDirty();
    }

    @Override
    public int getSize() {
        return this.size;
    }

    @Override
    public String getName() {
        return this.name;
    }

    @Override
    public boolean hasCustomName() {
        return this.hasCustomName;
    }

    public void setCustomName(String name) {
        this.hasCustomName = true;
        this.name = name;
    }

    @Override
    public Text getDisplayName() {
        return this.hasCustomName() ? new LiteralText(this.getName()) : new TranslatableText(this.getName());
    }

    @Override
    public int getMaxStackSize() {
        return 64;
    }

    @Override
    public void markDirty() {
        if (this.listeners != null) {
            for (int i = 0; i < this.listeners.size(); i++) {
                this.listeners.get(i).onInventoryChanged(this);
            }
        }
    }

    @Override
    public boolean isValid(PlayerEntity player) {
        return true;
    }

    @Override
    public void onOpen(PlayerEntity player) {
    }

    @Override
    public void onClose(PlayerEntity player) {
    }

    @Override
    public boolean isItemAllowed(int slot, ItemStack item) {
        return true;
    }

    @Override
    public int getData(int id) {
        return 0;
    }

    @Override
    public void setData(int id, int value) {
    }

    @Override
    public int getDataSize() {
        return 0;
    }

    @Override
    public void clear() {
        for (int i = 0; i < this.items.length; i++) {
            this.items[i] = null;
        }
    }
}
